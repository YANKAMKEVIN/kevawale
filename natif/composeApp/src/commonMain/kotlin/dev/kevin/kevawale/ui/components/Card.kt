package dev.kevin.kevawale.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.Spacing

/** Carte en pièce de pagne cousue, sélectionnable (Maîtres, niveaux) : liseré plein de la couleur d'accent quand elle est choisie. */
@Composable
fun GameCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = KevColors.Seed,
    selected: Boolean = false,
    enabled: Boolean = true,
    role: Role = Role.Button,
    content: @Composable BoxScope.() -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) PRESSED_SCALE else 1f)
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else LOCKED_ALPHA
                }.ndopPiece(accent = if (selected) accent else null)
                .clickable(interactionSource = interaction, indication = null, role = role) {
                    if (enabled) {
                        feedback()
                        onClick()
                    }
                }.padding(start = Spacing.m, end = Spacing.m, top = Spacing.m, bottom = Spacing.m + Dimens.clothDrop),
        content = content,
    )
}

private const val PRESSED_SCALE = 0.97f
private const val LOCKED_ALPHA = 0.55f
