package dev.kbzhu.presentation.operation

import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.presentation.error.messageResource
import dev.kbzhu.resources.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** Runs only in the owning ViewModel scope. No automatic retries or detached jobs. */
internal class FeatureMutations(
    private val scope: CoroutineScope,
    private val operations: OperationStatus,
    private val onBusy: (Boolean) -> Unit,
) {
    private val mutableEffect = MutableStateFlow<FeatureEffect?>(null)
    val effect = mutableEffect.asStateFlow()
    private var nextEffectId = 0L
    var busy = false
        private set

    fun consume(id: Long) { if (mutableEffect.value?.id == id) mutableEffect.value = null }
    fun success(action: FeatureEffectAction = FeatureEffectAction.Saved, message: StringResource? = null) {
        mutableEffect.value = FeatureEffect(++nextEffectId, action, message)
    }

    fun run(block: suspend () -> Unit) {
        if (!scope.isActive || !operations.tryStart()) return
        busy = true; onBusy(true)
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: DiaryRepositoryException) { success(FeatureEffectAction.ShowMessage, e.messageResource()) }
            catch (_: Exception) { success(FeatureEffectAction.ShowMessage, Res.string.save_error) }
            finally { busy = false; onBusy(false); operations.finish() }
        }
    }
}
