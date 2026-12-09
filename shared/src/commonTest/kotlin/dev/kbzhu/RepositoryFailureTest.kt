package dev.kbzhu

import dev.kbzhu.data.local.JsonDiaryCodec
import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.data.repository.LocalDiaryRepositoryLoader
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.fixtures.Version1DiaryFixtures
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.*

private class ControlledStorage : LocalStorage {
    var content: String? = null
    var reads = 0
    var writes = 0
    var readFailure: Exception? = null
    var writeFailure: Exception? = null
    var readGate: CompletableDeferred<Unit>? = null
    var writeGate: CompletableDeferred<Unit>? = null
    override suspend fun read(): String? {
        reads++
        readFailure?.let { throw it }
        readGate?.await()
        return content
    }
    override suspend fun write(value: String) {
        writes++
        writeGate?.await()
        writeFailure?.let { throw it }
        content = value
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RepositoryFailureTest {
    // Coroutine stack-trace recovery may copy exceptions, retaining the original at the root.
    private fun Throwable.rootCause(): Throwable = generateSequence(this) { it.cause }.last()

    private val label = Nutrition(200.0, 10.0, 5.0, 20.0)

    @Test fun constructionDoesNoIoAndFailedReadCanBeRetried() = runTest {
        val storage = ControlledStorage()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val loader = LocalDiaryRepositoryLoader(storage, dispatcher)
        assertEquals(0, storage.reads)
        assertEquals(0, storage.writes)
        val failure = IllegalStateException("Unavailable")
        storage.readFailure = failure
        val error = assertFailsWith<DiaryRepositoryException.ReadFailure> { loader.load() }
        assertSame(failure, error.rootCause())
        storage.readFailure = null
        storage.content = Version1DiaryFixtures.CompleteDiary
        val repo = loader.load()
        assertEquals("fixture-food", repo.data.value.foods.single().id)
        assertEquals(2, storage.reads)
        assertEquals(0, storage.writes)
    }

    @Test fun corruptAndUnsupportedDocumentsHaveDistinctFailuresAndAreNeverWritten() = runTest {
        val storage = ControlledStorage()
        val loader = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler))
        for (document in listOf("broken json", "[]", """{"schemaVersion":null}""",
            Version1DiaryFixtures.CompleteDiary.replace("2026-12-05", "2026-02-30"),
            Version1DiaryFixtures.CompleteDiary.replace("Male", "Unknown"),
            Version1DiaryFixtures.CompleteDiary.replace("fixture-entry", "fixture-deleted-food-entry"))) {
            storage.content = document
            assertFailsWith<DiaryRepositoryException.CorruptStorage> { loader.load() }
            assertEquals(document, storage.content)
            assertEquals(0, storage.writes)
        }
        // A future body need not conform to today's DTOs to be recognized as unsupported.
        for (version in listOf(0, 2, 99)) {
            val document = """{"schemaVersion":$version,"profile":"unknown-future-format","entries":{}}"""
            storage.content = document
            assertEquals(version, assertFailsWith<DiaryRepositoryException.UnsupportedVersion> { loader.load() }.version)
            assertEquals(document, storage.content)
            assertEquals(0, storage.writes)
        }
    }

    @Test fun failedCommitPublishesNothingAndRetryCreatesExactlyOneFood() = runTest {
        val storage = ControlledStorage()
        val repo = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler)).load()
        val observed = mutableListOf<DiarySnapshot>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repo.data.collect { observed += it } }
        val first = repo.saveFood(name = "First", nutrition = label)
        val before = repo.data.value
        val persisted = storage.content
        val emissionCount = observed.size
        val failure = IllegalStateException("Full")
        storage.writeFailure = failure
        assertSame(failure, assertFailsWith<DiaryRepositoryException.WriteFailure> {
            repo.saveFood(name = "Second", nutrition = label)
        }.rootCause())
        assertEquals(before, repo.data.value)
        assertEquals(persisted, storage.content)
        assertEquals(emissionCount, observed.size)
        storage.writeFailure = null
        val second = repo.saveFood(name = "Second", nutrition = label)
        assertEquals(listOf(first, second), repo.data.value.foods)
        assertEquals(repo.data.value, JsonDiaryCodec.decode(assertNotNull(storage.content)))
    }

    @Test fun invalidInputAndMissingEntitiesDoNotStartWrites() = runTest {
        val storage = ControlledStorage()
        val repo = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler)).load()
        assertFailsWith<DiaryRepositoryException.InvalidInput> { repo.saveFood(name = " ", nutrition = label) }
        assertFailsWith<DiaryRepositoryException.NotFound> { repo.saveFood("missing", "Name", label) }
        assertFailsWith<DiaryRepositoryException.NotFound> { repo.deleteFood("missing") }
        assertFailsWith<DiaryRepositoryException.NotFound> {
            repo.addEntry("missing", kotlinx.datetime.LocalDate(2026, 12, 5), 10.0)
        }
        assertFailsWith<DiaryRepositoryException.NotFound> { repo.updatePortion("missing", 10.0) }
        assertFailsWith<DiaryRepositoryException.NotFound> { repo.deleteEntry("missing") }
        assertEquals(0, storage.writes)
        assertEquals(DiarySnapshot(), repo.data.value)
    }

    @Test fun cancellingInitialLoadDoesNotBecomeAReadErrorOrWriteDefaults() = runTest {
        val storage = ControlledStorage().apply { readGate = CompletableDeferred() }
        val loader = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler))
        val loading = async { loader.load() }
        runCurrent()
        assertEquals(1, storage.reads)
        loading.cancelAndJoin()
        assertFailsWith<CancellationException> { loading.await() }
        assertEquals(0, storage.writes)
        storage.readGate = null
        assertEquals(DiarySnapshot(), loader.load().data.value)
    }

    @Test fun cancellationBeforeWorkOrWhileWaitingForMutexDoesNotWrite() = runTest {
        val storage = ControlledStorage()
        val repo = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler)).load()
        val beforeStart = async { repo.saveFood(name = "Not started", nutrition = label) }
        beforeStart.cancelAndJoin()
        assertEquals(0, storage.writes)
        storage.writeGate = CompletableDeferred()
        val committing = async { repo.saveFood(name = "First", nutrition = label) }
        runCurrent()
        assertEquals(1, storage.writes)
        val waiting = async { repo.saveFood(name = "Cancelled waiter", nutrition = label) }
        runCurrent()
        waiting.cancelAndJoin()
        assertFailsWith<CancellationException> { waiting.await() }
        assertEquals(1, storage.writes)
        storage.writeGate!!.complete(Unit)
        val first = committing.await()
        assertEquals(listOf(first), repo.data.value.foods)
        assertEquals(repo.data.value, JsonDiaryCodec.decode(assertNotNull(storage.content)))
    }

    @Test fun cancellationDuringCommitFinishesPersistenceAndPublicationTogether() = runTest {
        val storage = ControlledStorage().apply { writeGate = CompletableDeferred() }
        val repo = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler)).load()
        val committing = async { repo.saveFood(name = "Committed despite cancellation", nutrition = label) }
        runCurrent()
        committing.cancel()
        runCurrent()
        assertFalse(committing.isCompleted)
        assertEquals(DiarySnapshot(), repo.data.value)
        assertNull(storage.content)
        storage.writeGate!!.complete(Unit)
        committing.join()
        assertFailsWith<CancellationException> { committing.await() }
        assertEquals("Committed despite cancellation", repo.data.value.foods.single().name)
        assertEquals(repo.data.value, JsonDiaryCodec.decode(assertNotNull(storage.content)))
        // The mutex was released and later changes still include the committed change.
        repo.saveFood(name = "Next", nutrition = label)
        assertEquals(2, repo.data.value.foods.size)
    }

    @Test fun adapterCancellationIsRethrownWithoutPublishingOrWrapping() = runTest {
        val storage = ControlledStorage()
        val loader = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler))
        val cancellation = CancellationException("Adapter cancelled")
        storage.readFailure = cancellation
        assertSame(cancellation, assertFailsWith<CancellationException> { loader.load() }.rootCause())
        storage.readFailure = null
        val repo = loader.load()
        storage.writeFailure = cancellation
        assertSame(cancellation, assertFailsWith<CancellationException> { repo.saveFood(name = "Food", nutrition = label) }.rootCause())
        assertEquals(DiarySnapshot(), repo.data.value)
        assertNull(storage.content)
    }

    @Test fun queuedChangesUseTheLatestCommittedSnapshot() = runTest {
        val storage = ControlledStorage().apply { writeGate = CompletableDeferred() }
        val loader = LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler))
        val repo = loader.load()
        val first = async { repo.saveFood(name = "First", nutrition = label) }
        runCurrent()
        val second = async { repo.saveFood(name = "Second", nutrition = label) }
        runCurrent()
        assertEquals(1, storage.writes)
        assertEquals(DiarySnapshot(), repo.data.value)
        storage.writeGate!!.complete(Unit)
        assertEquals(listOf(first.await(), second.await()), repo.data.value.foods)
        assertEquals(2, storage.writes)
        assertEquals(repo.data.value, loader.load().data.value)
    }
}
