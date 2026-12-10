package dev.kbzhu.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp

/** Shared screen rhythm; feature-specific geometry stays with its screen. */
internal object ScreenLayoutTokens {
    val ContentPadding = 20.dp
    val SectionSpacing = 16.dp
    val FormSectionSpacing = 18.dp
    val RowSpacing = 12.dp
    val SupportingTextSpacing = 4.dp
    val ActionIconSpacing = 6.dp
    val MinimumPrimaryButtonHeight = 52.dp
    private val FloatingActionClearance = 100.dp
    val FloatingActionContentPadding = PaddingValues(
        start = ContentPadding, end = ContentPadding, top = ContentPadding, bottom = FloatingActionClearance,
    )
}

internal object ProgressIndicatorTokens {
    // These are continuous bars, with no gaps or stop marker.
    val Gap = 0.dp
    const val TrackAlpha = 0.12f
}
