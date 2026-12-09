package dev.kbzhu.domain.model

import dev.kbzhu.domain.policy.WeightGoalPolicy
import kotlinx.serialization.Serializable

@Serializable
enum class WeightGoal(val multiplier: Double) {
    Lose(WeightGoalPolicy.LOSS_MULTIPLIER),
    Maintain(WeightGoalPolicy.MAINTENANCE_MULTIPLIER),
    Gain(WeightGoalPolicy.GAIN_MULTIPLIER),
}
