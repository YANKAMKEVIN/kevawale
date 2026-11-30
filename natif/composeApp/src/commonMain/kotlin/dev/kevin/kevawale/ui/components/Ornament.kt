package dev.kevin.kevawale.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import dev.kevin.kevawale.ui.theme.KevColors

/** Filet d'or orné d'un losange, sous les titres. */
@Composable
fun Ornament(modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 180.dp, height = 14.dp)) {
        val cy = size.height / 2
        val cx = size.width / 2
        val d = size.height / 2
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, KevColors.Gold, Color.Transparent)),
            Offset(0f, cy),
            Offset(size.width, cy),
            strokeWidth = 1.dp.toPx(),
        )
        val diamond =
            Path().apply {
                moveTo(cx, cy - d)
                lineTo(cx + d, cy)
                lineTo(cx, cy + d)
                lineTo(cx - d, cy)
                close()
            }
        drawPath(diamond, KevColors.GoldLight)
    }
}
