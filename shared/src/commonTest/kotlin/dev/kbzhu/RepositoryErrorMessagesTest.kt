package dev.kbzhu

import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.presentation.error.messageResource
import dev.kbzhu.resources.*
import kotlin.test.Test
import kotlin.test.assertEquals

class RepositoryErrorMessagesTest {
    @Test fun failuresSelectUserResourcesRatherThanTechnicalMessages() {
        val technicalCause = IllegalArgumentException("Private technical diagnostic")
        assertEquals(Res.string.load_error_hint, DiaryRepositoryException.ReadFailure(technicalCause).messageResource())
        assertEquals(Res.string.storage_corrupt_error, DiaryRepositoryException.CorruptStorage(technicalCause).messageResource())
        assertEquals(Res.string.storage_version_error, DiaryRepositoryException.UnsupportedVersion(99).messageResource())
        assertEquals(Res.string.save_error, DiaryRepositoryException.WriteFailure(technicalCause).messageResource())
        assertEquals(Res.string.repository_input_error, DiaryRepositoryException.InvalidInput(technicalCause).messageResource())
        assertEquals(Res.string.repository_missing_error, DiaryRepositoryException.NotFound().messageResource())
    }
}
