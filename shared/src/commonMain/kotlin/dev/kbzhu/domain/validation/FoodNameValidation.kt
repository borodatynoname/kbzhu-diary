package dev.kbzhu.domain.validation

internal fun validateFoodName(name: String) {
    require(name.isNotBlank() && name.length <= FoodLimits.MAX_NAME_LENGTH && name == name.trim())
}
