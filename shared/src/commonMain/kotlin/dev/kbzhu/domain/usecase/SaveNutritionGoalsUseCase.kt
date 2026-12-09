package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.calculation.estimateTarget
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.repository.DiaryRepository

class SaveNutritionGoalsUseCase(private val repository: DiaryRepository) {
    /**
     * Null manualTarget selects calculated goals and requires a profile.
     * For manual goals, pass the saved profile to retain it for switching back later.
     * Manual energy is independent of 4/9/4; an out-of-range estimate does not reject a valid manual target.
     */
    suspend operator fun invoke(profile: UserProfile?, manualTarget: Nutrition?) {
        validatedInput {
            require(profile != null || manualTarget != null)
            if (manualTarget != null) manualTarget.validateTarget() else estimateTarget(requireNotNull(profile))
        }
        repository.saveGoals(profile, manualTarget)
    }
}
