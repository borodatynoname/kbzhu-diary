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
internal fun FoodRoute(scope: Scope, visit: AddFoodSession, app: AppViewModel, close: () -> Unit, added: () -> Unit, showMessage: (StringResource) -> Unit) {
    val owner = remember(app, visit.id) { app.addFoodOwner(visit.id) }
    val persistence = remember(app, visit.id) { app.foodDraftPersistence(visit.id) }
    val vm = koinViewModel<FoodViewModel>(scope = scope, viewModelStoreOwner = owner, parameters = { parametersOf(visit, persistence) })
    LaunchedEffect(visit.date) { vm.setDate(visit.date) }
    val state by vm.state.collectAsStateWithLifecycle()
    val effect by vm.effect.collectAsStateWithLifecycle()
    FeatureEffects(effect, vm::consumeEffect, showMessage, added)
    FoodScreen(state, vm::onEvent, close)
}
