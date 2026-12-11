package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import dev.kbzhu.presentation.operation.FeatureEffectAction
import dev.kbzhu.presentation.operation.FeatureEffect
import org.jetbrains.compose.resources.StringResource

/** Acknowledge before UI handling: recreation cannot repeat a persistence or navigation action. */
@Composable
internal fun FeatureEffects(effect: FeatureEffect?, consume: (Long) -> Unit, showMessage: (StringResource) -> Unit, added: () -> Unit = {}) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val onMessage by rememberUpdatedState(showMessage)
    val onAdded by rememberUpdatedState(added)
    LaunchedEffect(effect?.id) {
        val current = effect ?: return@LaunchedEffect
        consume(current.id)
        if (current.action != FeatureEffectAction.ShowMessage) { focus.clearFocus(); keyboard?.hide() }
        current.message?.let(onMessage)
        if (current.action == FeatureEffectAction.DiaryEntryAdded) onAdded()
    }
}
