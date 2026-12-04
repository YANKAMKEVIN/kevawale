package dev.kevin.kevawale.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing

/**
 * Petit bouton d'un choix secondaire (modes de jeu, règles, réglages) : discret pour laisser toute la place
 * au bouton principal, mais toujours une cible d'au moins 48 dp de haut.
 */
@Composable
fun ModeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ghost: Boolean = false,
) {
    val feedback = LocalUiFeedback.current
    val fill =
        if (ghost) {
            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        } else {
            Brush.verticalGradient(listOf(Color(0xEB3C2010), Color(0xF2180D07)))
        }
    Box(
        modifier =
            modifier
                .clip(CircleShape)
                .background(fill)
                .border(Dimens.border, KevColors.Gold.copy(alpha = if (ghost) GHOST_BORDER else BORDER), CircleShape)
                .clickable(role = Role.Button) {
                    feedback()
                    onClick()
                }.defaultMinSize(minHeight = Dimens.touchTarget)
                .padding(horizontal = Spacing.s, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = KevTheme.type.label.copy(color = if (ghost) KevColors.IvoryDim else KevColors.Ivory),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val BORDER = 0.55f
private const val GHOST_BORDER = 0.3f
