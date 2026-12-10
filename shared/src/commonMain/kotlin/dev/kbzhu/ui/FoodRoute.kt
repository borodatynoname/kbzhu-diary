package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.presentation.app.AppViewModel
import dev.kbzhu.presentation.food.FoodViewModel
import dev.kbzhu.presentation.navigation.AddFoodSession
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.core.scope.Scope

@Composable
internal fun FoodRoute(scope: Scope, visit: AddFoodSession, app: AppViewModel, busy: Boolean, save: SaveAction, close: () -> Unit, added: () -> Unit) {
    val owner = remember(app, visit.id) { app.addFoodOwner(visit.id) }
    val persistence = remember(app, visit.id) { app.foodDraftPersistence(visit.id) }
    val vm = koinViewModel<FoodViewModel>(scope = scope, viewModelStoreOwner = owner, parameters = { parametersOf(visit, persistence) })
    LaunchedEffect(visit.date) { vm.setDate(visit.date) }
    val state by vm.state.collectAsStateWithLifecycle()
    // Temporary R21 adapter; R22 moves all form interactions to this ViewModel.
    AddFoodScreen(DiarySnapshot(foods = state.foods), scope, state.date, busy, save, close, added)
}
