package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.presentation.app.AppViewModel
import dev.kbzhu.presentation.food.FoodViewModel
import dev.kbzhu.presentation.navigation.AddFoodSession
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.core.scope.Scope
import org.jetbrains.compose.resources.StringResource

@Composable
internal fun FoodRoute(diaryScope: Scope, visit: AddFoodSession, appViewModel: AppViewModel, close: () -> Unit, added: () -> Unit, showMessage: (StringResource) -> Unit) {
    val owner = remember(appViewModel, visit.id) { appViewModel.addFoodOwner(visit.id) }
    val persistence = remember(appViewModel, visit.id) { appViewModel.foodDraftPersistence(visit.id) }
    val viewModel = koinViewModel<FoodViewModel>(scope = diaryScope, viewModelStoreOwner = owner, parameters = { parametersOf(visit, persistence) })
    LaunchedEffect(visit.date) { viewModel.setDate(visit.date) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val effect by viewModel.effect.collectAsStateWithLifecycle()
    FeatureEffects(effect, viewModel::consumeEffect, showMessage, added)
    FoodScreen(state, viewModel::onEvent, close)
}
