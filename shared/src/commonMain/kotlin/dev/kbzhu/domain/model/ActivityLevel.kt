package dev.kbzhu.domain.model

import dev.kbzhu.domain.policy.ActivityPolicy
import kotlinx.serialization.Serializable

@Serializable
enum class ActivityLevel(val multiplier: Double) {
    Sedentary(ActivityPolicy.SEDENTARY_MULTIPLIER),
    Light(ActivityPolicy.LIGHT_MULTIPLIER),
    Moderate(ActivityPolicy.MODERATE_MULTIPLIER),
    High(ActivityPolicy.HIGH_MULTIPLIER),
    VeryHigh(ActivityPolicy.VERY_HIGH_MULTIPLIER),
}
