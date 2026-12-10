package dev.kbzhu.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kbzhu.ui.theme.AppIconTokens

internal enum class AppIcon { Home, Journal, Profile, Plus, Back, Next, Calendar, Food, More, Search, Check }

@Composable
internal fun LineIcon(icon: AppIcon, description: String? = null, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(AppIconTokens.DefaultSize).semantics { if (description != null) contentDescription = description }) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(1.7f, cap = StrokeCap.Round)
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, Offset(x1,y1), Offset(x2,y2), 1.7f, StrokeCap.Round)
            when (icon) {
                AppIcon.Home -> {
                    drawPath(Path().apply { moveTo(3f,11f); lineTo(12f,3f); lineTo(21f,11f); moveTo(5f,10f); lineTo(5f,21f); lineTo(10f,21f); lineTo(10f,15f); lineTo(14f,15f); lineTo(14f,21f); lineTo(19f,21f); lineTo(19f,10f) }, tint, style = stroke)
                }
                AppIcon.Journal -> {
                    drawRoundRect(tint, Offset(5f,3f), Size(15f,18f), CornerRadius(2f), style = stroke)
                    line(8f,3f,8f,21f); line(11f,8f,17f,8f); line(11f,12f,17f,12f)
                }
                AppIcon.Profile -> {
                    drawCircle(tint, 3.5f, Offset(12f,7f), style = stroke)
                    drawPath(Path().apply { moveTo(4f,21f); cubicTo(4f,12f,20f,12f,20f,21f) }, tint, style = stroke)
                }
                AppIcon.Plus -> { line(12f,4f,12f,20f); line(4f,12f,20f,12f) }
                AppIcon.Back -> { line(15f,5f,8f,12f); line(8f,12f,15f,19f) }
                AppIcon.Next -> { line(9f,5f,16f,12f); line(16f,12f,9f,19f) }
                AppIcon.Calendar -> {
                    drawRoundRect(tint, Offset(3f,5f), Size(18f,16f), CornerRadius(2f), style = stroke)
                    line(3f,10f,21f,10f); line(8f,3f,8f,7f); line(16f,3f,16f,7f)
                    for (x in listOf(8f,12f,16f)) drawCircle(tint, 0.8f, Offset(x,15f))
                }
                AppIcon.Food -> {
                    drawCircle(tint, 7f, Offset(12f,12f), style = stroke)
                    drawCircle(tint, 4f, Offset(12f,12f), style = stroke)
                    line(2f,4f,2f,20f); line(22f,4f,22f,20f)
                }
                AppIcon.More -> for (y in listOf(5f,12f,19f)) drawCircle(tint, 1.3f, Offset(12f,y))
                AppIcon.Search -> { drawCircle(tint, 6.5f, Offset(10f,10f), style = stroke); line(15f,15f,21f,21f) }
                AppIcon.Check -> { line(4f,12f,9f,17f); line(9f,17f,20f,6f) }
            }
        }
    }
}
