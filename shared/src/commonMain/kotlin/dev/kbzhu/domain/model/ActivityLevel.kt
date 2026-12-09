package dev.kbzhu.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ActivityLevel(val multiplier: Double) {
    Sedentary(1.2), Light(1.375), Moderate(1.55), High(1.725), VeryHigh(1.9),
}
