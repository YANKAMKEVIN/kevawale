package dev.kevin.kevawale.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.titre
import dev.kevin.kevawale.ui.theme.KevColors
import org.jetbrains.compose.resources.painterResource

/**
 * La toile du titre, en lent travelling (effet Ken Burns). [veil] : fondue dans l'ébène vers le bas ;
 * sans voile, le tableau reste entier et lumineux (l'accueil, où le pagne cousu fait le bas de l'écran).
 */
@Composable
fun PaintedBackdrop(
    modifier: Modifier = Modifier,
    veil: Boolean = true,
) {
    val t = rememberInfiniteTransition(label = "ken-burns")
    val k by t.animateFloat(0f, 1f, infiniteRepeatable(tween(DRIFT_MS, easing = LinearEasing), RepeatMode.Reverse), label = "derive")
    Box(modifier.fillMaxSize()) {
        Image(
            painterResource(Res.drawable.titre),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1.08f + 0.08f * k
                        scaleX = s
                        scaleY = s
                        translationX = size.width * (0.03f - 0.06f * k)
                        translationY = size.height * (0.02f * k)
                        alpha = if (veil) VEILED else 1f
                    }.drawWithContent {
                        drawContent()
                        if (veil) {
                            drawRect(
                                Brush.verticalGradient(
                                    0f to Color(0x66120A06),
                                    0.45f to Color.Transparent,
                                    0.75f to Color(0xCC120A06),
                                    1f to KevColors.Ebony,
                                ),
                            )
                        }
                    },
        )
    }
}

private const val DRIFT_MS = 24000
private const val VEILED = 0.85f
