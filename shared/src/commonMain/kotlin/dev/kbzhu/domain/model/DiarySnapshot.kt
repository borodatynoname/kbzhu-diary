package dev.kbzhu.domain.model

import dev.kbzhu.domain.calculation.estimateTarget
import dev.kbzhu.domain.validation.validateFoodName
import kotlinx.datetime.LocalDate

data class DiarySnapshot(
    val profile: UserProfile? = null,
    val manualTarget: Nutrition? = null,
    val foods: List<Food> = emptyList(),
    val entries: List<DiaryEntry> = emptyList(),
) {
    val target: Nutrition? get() = manualTarget ?: profile?.let(::estimateTarget)
    fun entriesOn(date: LocalDate): List<DiaryEntry> = entries.filter { it.date == date }
    fun totalsOn(date: LocalDate): Nutrition = entriesOn(date).fold(Nutrition.Zero) { sum, entry ->
        sum + entry.nutrition
    }

    fun validated(): DiarySnapshot = apply {
        manualTarget?.validateTarget()
        if (manualTarget == null) profile?.let(::estimateTarget)
        require(foods.map { it.id }.distinct().size == foods.size)
        require(entries.map { it.id }.distinct().size == entries.size)
        foods.forEach { require(it.id.isNotBlank()); validateFoodName(it.name); it.per100g.validateFood() }
        entries.forEach {
            require(it.id.isNotBlank())
            validateFoodName(it.foodName)
            it.per100g.validateFood().portion(it.grams)
        }
    }
}
