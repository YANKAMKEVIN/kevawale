package dev.kevin.kevawale.ui.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevawale.presentation.game.PlayerStatus
import dev.kevin.kevawale.presentation.game.PlayerUiState
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.status_thinking
import dev.kevin.kevawale.resources.status_your_turn
import dev.kevin.kevawale.ui.components.Portrait
import dev.kevin.kevawale.ui.components.ndopPiece
import dev.kevin.kevawale.ui.text.playerName
import dev.kevin.kevawale.ui.text.playerSubtitle
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Carte d'un joueur : médaillon, nom, état du tour. Le joueur actif s'éclaire d'un filet d'or. */
@Composable
fun PlayerCard(
    player: PlayerUiState,
    side: Int,
    modifier: Modifier = Modifier,
    boardPortrait: Boolean = false,
) {
    val name = playerName(player.label)
    val accent = Color(player.accent.toInt())
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        modifier =
            modifier
                .clip(shape)
                .ndopPiece(
                    fill = KevColors.Ndop.copy(alpha = CARD_ALPHA),
                    raised = false,
                    accent = if (player.isActive) KevColors.Seed else null,
                ).padding(horizontal = Spacing.m, vertical = Spacing.s)
                .testTag("joueur-$side"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Portrait(player.portrait, name, accent, Dimens.avatar, glow = player.isActive)
        Column(Modifier.weight(1f)) {
            Text(name, style = KevTheme.type.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
            AnimatedContent(player.status, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "statut") { status ->
                when (status) {
                    PlayerStatus.YOUR_TURN ->
                        Text(
                            stringResource(Res.string.status_your_turn),
                            style = KevTheme.type.label,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    PlayerStatus.THINKING -> Thinking()
                    PlayerStatus.WAITING ->
                        Text(
                            playerSubtitle(player.label, boardPortrait),
                            style = KevTheme.type.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                }
            }
        }
    }
}

/** « réfléchit » suivi de trois points qui s'allument tour à tour. */
@Composable
private fun Thinking() {
    val t = rememberInfiniteTransition(label = "reflexion")
    val phase by t.animateFloat(0f, DOTS.toFloat(), infiniteRepeatable(tween(DOTS_MS), RepeatMode.Restart), label = "points")
    Row {
        Text(stringResource(Res.string.status_thinking), style = KevTheme.type.label.copy(color = KevColors.TerracottaLight))
        for (i in 0 until DOTS) {
            Text(
                ".",
                style = KevTheme.type.label.copy(color = KevColors.TerracottaLight),
                modifier =
                    Modifier.alpha(
                        if (phase >=
                            i
                        ) {
                            1f
                        } else {
                            DIM
                        },
                    ),
            )
        }
    }
}

private const val DOTS = 3
private const val DOTS_MS = 1200
private const val DIM = 0.2f

private const val CARD_ALPHA = 0.92f
