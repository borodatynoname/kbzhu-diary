package dev.kbzhu.domain.validation

internal fun validatePortionMass(grams: Double) {
    require(grams.isFinite() && grams > 0 && grams <= PortionLimits.MAX_MASS_GRAMS)
}
