package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.presentation.profile.ProfileViewModel
import org.jetbrains.compose.resources.StringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.scope.Scope

@Composable
internal fun ProfileRoute(scope: Scope, showMessage: (StringResource) -> Unit) {
    val vm = koinViewModel<ProfileViewModel>(scope = scope)
    val state by vm.state.collectAsStateWithLifecycle()
    val effect by vm.effect.collectAsStateWithLifecycle()
    FeatureEffects(effect, vm::consumeEffect, showMessage)
    ProfileScreen(state, vm::onEvent)
}
