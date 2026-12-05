package dev.kbzhu.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val ProteinColor = Color(0xFF9953B0)
internal val FatColor = Color(0xFF197B9F)
internal val CarbsColor = Color(0xFF9A6400)
internal val CarbsBarColor = Color(0xFFF2AA2C)

@Composable
internal fun DiaryTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) darkColorScheme(
        primary = Color(0xFF68DDB6), onPrimary = Color(0xFF00382A),
        primaryContainer = Color(0xFF173E32), onPrimaryContainer = Color(0xFF9CEACB),
        background = Color(0xFF101419), onBackground = Color(0xFFF0F3F7),
        surface = Color(0xFF1A2028), onSurface = Color(0xFFF0F3F7),
        surfaceContainer = Color(0xFF212934), surfaceContainerHighest = Color(0xFF252F3B),
        surfaceVariant = Color(0xFF27313D), onSurfaceVariant = Color(0xFFB3BECC),
        outlineVariant = Color(0xFF303A47), secondaryContainer = Color(0xFF173E32),
        onSecondaryContainer = Color(0xFF9CEACB),
    ) else lightColorScheme(
        primary = Color(0xFF008566), onPrimary = Color.White,
        primaryContainer = Color(0xFFE2F6EE), onPrimaryContainer = Color(0xFF006C50),
        background = Color(0xFFF6F8FA), onBackground = Color(0xFF111827),
        surface = Color.White, onSurface = Color(0xFF111827),
        surfaceContainer = Color.White, surfaceContainerHighest = Color(0xFFF1F4F7),
        surfaceVariant = Color(0xFFF1F4F7), onSurfaceVariant = Color(0xFF647084),
        outlineVariant = Color(0xFFE6EBF0), secondaryContainer = Color(0xFFE2F6EE),
        onSecondaryContainer = Color(0xFF006C50),
    )
    val base = Typography()
    MaterialTheme(
        colorScheme = colors,
        typography = base.copy(
            headlineLarge = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
            headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
            titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
            titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
        ),
        shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp)),
        content = content,
    )
}

@Composable
internal fun macroColor(color: Color): Color = if (isSystemInDarkTheme()) when (color) {
    ProteinColor -> Color(0xFFD1A2E3)
    FatColor -> Color(0xFF7AC9E6)
    CarbsColor -> Color(0xFFF5C361)
    else -> color
} else color
