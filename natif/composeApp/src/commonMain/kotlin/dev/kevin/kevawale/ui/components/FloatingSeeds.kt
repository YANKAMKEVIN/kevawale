package dev.kevin.kevawale.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import dev.kevin.kevawale.ui.theme.KevColors
import kotlin.math.sin
import kotlin.random.Random

private class Mote(
    val x: Float,
    val y: Float,
    val r: Float,
    val speed: Float,
    val phase: Float,
)

/** Poussière d'or qui monte doucement devant la toile du titre. */
@Composable
fun FloatingSeeds(modifier: Modifier = Modifier) {
    val motes =
        remember {
            val rnd = Random(MOTES_SEED)
            List(MOTES) {
                Mote(
                    rnd.nextFloat(),
                    rnd.nextFloat(),
                    0.002f + rnd.nextFloat() * 0.004f,
                    0.01f + rnd.nextFloat() * 0.02f,
                    rnd.nextFloat() * 6.28f,
                )
            }
        }
    val now = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) withInfiniteAnimationFrameMillis { now.longValue = it }
    }
    Canvas(modifier) {
        val t = now.longValue / 1000f
        for (m in motes) {
            val y = ((m.y - t * m.speed) % 1f + 1f) % 1f
            val x = m.x + sin(t * 0.6f + m.phase) * 0.015f
            val r = size.minDimension * m.r
            val glow = 0.35f + 0.35f * sin(t * 1.3f + m.phase)
            val c = Offset(x * size.width, y * size.height)
            drawCircle(
                Brush.radialGradient(listOf(KevColors.GoldLight.copy(alpha = glow), Color.Transparent), center = c, radius = r * 3),
                r * 3,
                c,
            )
        }
    }
}

private const val MOTES = 26
private const val MOTES_SEED = 11
