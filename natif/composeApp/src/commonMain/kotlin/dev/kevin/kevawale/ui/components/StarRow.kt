package dev.kevin.kevawale.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.Spacing
import kotlinx.coroutines.delay

/**
 * Rangée d'étoiles. Avec `animateFrom`, les étoiles gagnées éclosent l'une après l'autre (ressort),
 * au rythme des sons d'étoile de l'écran de résultat.
 */
@Composable
fun StarRow(
    stars: List<Boolean>,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.star,
    animate: Boolean = false,
) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        stars.forEachIndexed { i, on ->
            val scale = remember { Animatable(if (animate && on) 0f else 1f) }
            if (animate && on) {
                LaunchedEffect(Unit) {
                    delay(STAR_START_MS + i * STAR_STEP_MS)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow))
                }
            }
            Icon(
                KevIcons.Star,
                contentDescription = null,
                tint = if (on) KevColors.GoldLight else KevColors.IvoryFaint.copy(alpha = 0.18f),
                modifier =
                    Modifier.size(size).graphicsLayer {
                        scaleX = if (on) scale.value else 1f
                        scaleY = if (on) scale.value else 1f
                    },
            )
        }
    }
}

private const val STAR_START_MS = 260L
private const val STAR_STEP_MS = 260L
