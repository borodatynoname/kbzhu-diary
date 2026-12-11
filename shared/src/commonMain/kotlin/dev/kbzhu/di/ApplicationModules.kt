package dev.kbzhu.di

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.data.repository.LocalDiaryRepositoryLoader
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.repository.DiaryRepositoryLoader
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.*
import kotlinx.coroutines.CoroutineDispatcher
import org.koin.dsl.module
import org.koin.core.module.dsl.viewModel
import dev.kbzhu.presentation.app.AppViewModel
import dev.kbzhu.presentation.home.HomeViewModel
import dev.kbzhu.presentation.diary.DiaryViewModel
import dev.kbzhu.presentation.operation.OperationStatus
import dev.kbzhu.presentation.food.FoodViewModel
import dev.kbzhu.presentation.profile.ProfileViewModel

internal const val DIARY_SCOPE_ID = "loaded-diary"
internal class LoadedDiaryScope

internal fun applicationModule(storage: LocalStorage, dateSource: DateSource, worker: CoroutineDispatcher) = module {
    single<LocalStorage> { storage }
    single<DateSource> { dateSource }
    single { LocalDiaryRepositoryLoader(get(), worker) }
    single<DiaryRepositoryLoader> { DiarySessionLoader(get<LocalDiaryRepositoryLoader>(), getKoin()) }
    single { LoadDiaryUseCase(get()) }
    viewModel { AppViewModel(get(), get(), get()) }
}

internal fun diaryModule() = module {
    scope<LoadedDiaryScope> {
        viewModel { ProfileViewModel(get(), get(), get(), get()) }
        viewModel { parameters -> FoodViewModel(get(), get(), get(), get(), get(), get(), parameters.get(), parameters.get()) }
        scoped { OperationStatus() }
        viewModel { DiaryViewModel(get(), get(), get(), get(), get(), get()) }
        viewModel { HomeViewModel(get(), get()) }
        scoped<DiaryRepository> { requireNotNull(getSource<DiaryRepository>()) }
        scoped { ObserveDiaryUseCase(get()) }
        scoped { ObserveFoodsUseCase(get()) }
        scoped { ObserveDiaryDayUseCase(get()) }
        scoped { SaveFoodUseCase(get()) }
        scoped { DeleteFoodUseCase(get()) }
        scoped { AddDiaryEntryUseCase(get()) }
        scoped { UpdateDiaryPortionUseCase(get()) }
        scoped { DeleteDiaryEntryUseCase(get()) }
        scoped { CalculateDailyNutritionUseCase() }
        scoped { CalculatePortionNutritionUseCase() }
        scoped { SaveNutritionGoalsUseCase(get()) }
    }
}
