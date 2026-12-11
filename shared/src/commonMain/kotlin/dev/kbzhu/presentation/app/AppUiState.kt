package dev.kbzhu.presentation.app

import dev.kbzhu.presentation.navigation.AppNavigationState
import dev.kbzhu.domain.repository.DiaryRepository
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

internal sealed interface AppLoadState {
    data object Loading : AppLoadState
    data class Failed(val message: StringResource) : AppLoadState
    // Kept at the root composition boundary until feature Routes/ViewModels replace the old screens.
    data class Ready(val repository: DiaryRepository) : AppLoadState
}

internal data class AppUiState(
    val load: AppLoadState,
    val today: LocalDate,
    val navigation: AppNavigationState,
)
