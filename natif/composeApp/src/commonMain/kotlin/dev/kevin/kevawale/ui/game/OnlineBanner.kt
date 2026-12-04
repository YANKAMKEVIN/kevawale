package dev.kevin.kevawale.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevawale.presentation.game.OnlineUiState
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.online_friend_away
import dev.kevin.kevawale.resources.online_friend_left
import dev.kevin.kevawale.resources.online_offline
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Partie en ligne : un bandeau n'apparaît que si l'ami ne peut pas jouer (réseau coupé, départ).
 * Tant que tout va bien, rien ne s'affiche et le plateau garde toute la place.
 */
@Composable
fun OnlineBanner(
    online: OnlineUiState,
    friend: String,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = online.isInterrupted,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        val shape = RoundedCornerShape(Dimens.cardRadius)
        Text(
            when {
                !online.connected -> stringResource(Res.string.online_offline)
                online.opponentLeft -> stringResource(Res.string.online_friend_left, friend)
                else -> stringResource(Res.string.online_friend_away, friend)
            },
            style = KevTheme.type.bodySmall.copy(color = KevColors.Ivory),
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .background(KevColors.Indigo.copy(alpha = BACKGROUND_ALPHA), shape)
                    .border(Dimens.border, KevColors.Gold.copy(alpha = BORDER_ALPHA), shape)
                    .padding(horizontal = Spacing.l, vertical = Spacing.s)
                    .testTag("bandeau-en-ligne")
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private const val BACKGROUND_ALPHA = 0.9f
private const val BORDER_ALPHA = 0.5f
