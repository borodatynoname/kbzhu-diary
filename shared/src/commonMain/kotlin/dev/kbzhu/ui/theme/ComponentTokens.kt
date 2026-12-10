package dev.kbzhu.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Values preserve the approved design; component roles, rather than raw numbers, are the API. */
internal object AppCardTokens {
    val Shape = AppShapes.large
    val ContentPadding = 20.dp
    val ContentSpacing = 14.dp
    val BorderWidth = 1.dp
    val Elevation = 1.dp
}

internal object InputFieldTokens {
    val Shape = RoundedCornerShape(14.dp)
}

internal object ScreenHeadingTokens {
    val SubtitleSpacing = 5.dp
}

internal object SegmentedChoiceTokens {
    val ContainerShape = RoundedCornerShape(16.dp)
    val ContainerPadding = 4.dp
    val OptionSpacing = 3.dp
    val OptionShape = AppShapes.small
    val MinimumOptionHeight = 44.dp
    val OptionPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
}

internal object DropdownChoiceTokens {
    val LabelSpacing = 7.dp
    val Shape = InputFieldTokens.Shape
    val ContentPadding = PaddingValues(14.dp)
}

internal object AppIconTokens {
    val DefaultSize = 24.dp
}

internal object FoodPlaceholderIconTokens {
    val Size = 44.dp
}

internal object NutritionPreviewCardTokens {
    val ContentPadding = 16.dp
    val ContentSpacing = 10.dp
}
