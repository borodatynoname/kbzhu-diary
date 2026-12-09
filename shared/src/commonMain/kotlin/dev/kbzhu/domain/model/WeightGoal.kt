package dev.kbzhu.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class WeightGoal(val multiplier: Double) { Lose(0.85), Maintain(1.0), Gain(1.1) }
