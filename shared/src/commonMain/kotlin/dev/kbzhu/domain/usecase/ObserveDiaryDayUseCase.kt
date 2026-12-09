package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.model.DiaryDay
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.repository.DiaryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.LocalDate

/** Selected dates are supplied by the consumer; no platform clock, scope or sharing policy is hidden here. */
class ObserveDiaryDayUseCase(private val repository: DiaryRepository) {
    operator fun invoke(dates: Flow<LocalDate>): Flow<DiaryDay> = combine(repository.data, dates) { diary, date ->
        val entries = diary.entriesOn(date)
        DiaryDay(date, entries, entries.fold(Nutrition.Zero) { sum, entry -> sum + entry.nutrition }, diary.target)
    }.distinctUntilChanged()
}
