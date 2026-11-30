package dev.kevin.kevawale.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import dev.kevin.kevawale.ui.theme.KevColors

/** Fond commun : ébène, halo chaud et motif discret de triangles (étoffes ndop), calculé une fois par taille. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(KevColors.Ebony)
                .drawWithCache {
                    val glow =
                        Brush.radialGradient(
                            listOf(Color(0x598C4619), Color.Transparent),
                            center = Offset(size.width / 2, size.height * GLOW_Y),
                            radius = size.maxDimension * GLOW_RADIUS,
                        )
                    val step = 48.dp.toPx()
                    val tri = Path()
                    var y = 0f
                    while (y < size.height) {
                        var x = 0f
                        while (x < size.width) {
                            tri.moveTo(x, y)
                            tri.lineTo(x + step / 4, y + step / 4)
                            tri.lineTo(x + step / 2, y)
                            tri.close()
                            x += step / 2
                        }
                        y += step / 2
                    }
                    onDrawBehind {
                        drawRect(glow)
                        drawPath(tri, KevColors.Gold.copy(alpha = PATTERN_ALPHA))
                    }
                },
        content = content,
    )
}

private const val GLOW_Y = 0.35f
private const val GLOW_RADIUS = 0.65f
private const val PATTERN_ALPHA = 0.05f
