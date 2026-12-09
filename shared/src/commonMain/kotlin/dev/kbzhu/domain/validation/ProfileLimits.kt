package dev.kbzhu.domain.validation

/** Adult profile input limits; these are product guardrails rather than clinical advice. */
object ProfileLimits {
    const val MIN_AGE_YEARS = 18
    const val MAX_AGE_YEARS = 100
    const val MIN_HEIGHT_CM = 100.0
    const val MAX_HEIGHT_CM = 250.0
    const val MIN_WEIGHT_KG = 30.0
    const val MAX_WEIGHT_KG = 350.0
}
