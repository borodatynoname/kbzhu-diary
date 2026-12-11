package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.presentation.profile.ProfileViewModel
import org.jetbrains.compose.resources.StringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.scope.Scope

@Composable
internal fun ProfileRoute(diaryScope: Scope, showMessage: (StringResource) -> Unit) {
    val viewModel = koinViewModel<ProfileViewModel>(scope = diaryScope)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val effect by viewModel.effect.collectAsStateWithLifecycle()
    FeatureEffects(effect, viewModel::consumeEffect, showMessage)
    ProfileScreen(state, viewModel::onEvent)
}
