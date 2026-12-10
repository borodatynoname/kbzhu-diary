package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.presentation.profile.ProfileViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.scope.Scope

@Composable
internal fun ProfileRoute(scope: Scope, busy: Boolean, save: SaveAction) {
    val vm = koinViewModel<ProfileViewModel>(scope = scope)
    val state by vm.state.collectAsStateWithLifecycle()
    // Temporary R23 screen adapter; removed by R24.
    ProfileScreen(DiarySnapshot(profile = state.sourceProfile, manualTarget = state.sourceManualTarget), scope, busy, save)
}
