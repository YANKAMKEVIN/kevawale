package dev.kevin.kevawale.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing

/** Les trois rangs de bouton du jeu. */
enum class ButtonStyle { PRIMARY, NORMAL, GHOST }

/**
 * Bouton en pilule laquée, filet d'or. S'enfonce sous le doigt (ressort), joue le son d'interface
 * et un effleurement haptique.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.NORMAL,
    enabled: Boolean = true,
    small: Boolean = false,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    val (fill, border, textColor) =
        when (style) {
            ButtonStyle.PRIMARY ->
                Triple(
                    Brush.verticalGradient(listOf(KevColors.GoldLight, KevColors.Gold, KevColors.GoldDeep)),
                    KevColors.GoldLight,
                    // Ébène : lisible jusqu'au bas du dégradé d'or (contraste ≥ 4,5 partout).
                    KevColors.Ebony,
                )
            ButtonStyle.NORMAL ->
                Triple(
                    Brush.verticalGradient(listOf(Color(0xEB3C2010), Color(0xF2180D07))),
                    KevColors.Gold.copy(alpha = 0.55f),
                    KevColors.Ivory,
                )
            ButtonStyle.GHOST ->
                Triple(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                    KevColors.Gold.copy(alpha = 0.3f),
                    KevColors.IvoryDim,
                )
        }
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .shadow(if (style == ButtonStyle.GHOST) 0.dp else Spacing.s, CircleShape, clip = false)
                .clip(CircleShape)
                .background(fill)
                .border(Dimens.border, border, CircleShape)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.defaultMinSize(minHeight = if (small) Dimens.buttonHeightSmall else Dimens.buttonHeight)
                .padding(horizontal = Spacing.xl, vertical = Spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = KevTheme.type.button.copy(color = textColor), textAlign = TextAlign.Center)
    }
}

private const val PRESSED_SCALE = 0.96f
private const val DISABLED_ALPHA = 0.4f
