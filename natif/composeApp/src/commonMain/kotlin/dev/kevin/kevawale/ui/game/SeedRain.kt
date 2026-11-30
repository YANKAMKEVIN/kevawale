package dev.kevin.kevawale.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevawale.ui.theme.KevColors
import kotlin.math.sin
import kotlin.random.Random

private class FallingSeed(
    val x: Float,
    val delay: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val sway: Float,
    val gold: Boolean,
)

/** Pluie de graines d'or (victoire), en proportions de l'écran : identique sur tous les formats. */
@Composable
fun SeedRain(modifier: Modifier = Modifier) {
    val seeds =
        remember {
            val r = Random(SEED)
            List(COUNT) {
                FallingSeed(
                    r.nextFloat(),
                    r.nextFloat() * 1.2f,
                    0.18f + r.nextFloat() * 0.22f,
                    0.010f + r.nextFloat() * 0.008f,
                    r.nextFloat() * 6f,
                    r.nextFloat(),
                    r.nextFloat() < 0.7f,
                )
            }
        }
    val start = remember { mutableLongStateOf(-1L) }
    val now = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis { t ->
                if (start.longValue < 0) start.longValue = t
                now.longValue = t
            }
            if (now.longValue - start.longValue > DURATION_MS) break
        }
    }
    Canvas(modifier) {
        val t = (now.longValue - start.longValue.coerceAtLeast(0)) / 1000f
        val body =
            Brush.radialGradient(
                listOf(KevColors.GoldLight, KevColors.Gold, KevColors.GoldDeep),
                center = Offset(-2f, -2f),
                radius = 12f,
            )
        val clay =
            Brush.radialGradient(
                listOf(Color(0xFFF2B98A), Color(0xFF8A4B24), Color(0xFF3A1A08)),
                center = Offset(-2f, -2f),
                radius = 12f,
            )
        for (s in seeds) {
            val k = t - s.delay
            if (k < 0) continue
            val y = -0.05f + k * s.speed
            if (y > 1.1f) continue
            val x = s.x + sin(k * 2f + s.sway * 6f) * 0.02f
            val unit = size.minDimension * s.size / UNIT
            translate(x * size.width, y * size.height) {
                rotateRad(k * s.spin, Offset.Zero) {
                    scale(unit, Offset.Zero) {
                        drawOval(if (s.gold) body else clay, topLeft = Offset(-UNIT, -UNIT * 0.8f), size = Size(UNIT * 2, UNIT * 1.6f))
                    }
                }
            }
        }
    }
}

private const val SEED = 25
private const val COUNT = 70
private const val DURATION_MS = 8000L
private const val UNIT = 10f
