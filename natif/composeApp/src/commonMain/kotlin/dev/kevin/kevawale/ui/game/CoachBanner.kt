package dev.kevin.kevawale.ui.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevawale.presentation.game.CoachLine
import dev.kevin.kevawale.presentation.game.CoachUiState
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.coach_capture
import dev.kevin.kevawale.resources.coach_goal
import dev.kevin.kevawale.resources.coach_label
import dev.kevin.kevawale.resources.coach_progress
import dev.kevin.kevawale.resources.coach_sow
import dev.kevin.kevawale.resources.coach_watch
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Bandeau de la première partie : une règle à la fois, dite au moment où elle sert. Il garde la même
 * hauteur d'un bout à l'autre de la partie, pour que le plateau ne bouge jamais.
 */
@Composable
fun CoachBanner(
    coach: CoachUiState,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    // Petit écran ou téléphone couché : le plateau garde la place, le bandeau se fait plus court.
    val compact =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        } < Dimens.roomyScreen
    Column(
        modifier
            .background(KevColors.Indigo.copy(alpha = BACKGROUND_ALPHA), shape)
            .border(Dimens.border, KevColors.Gold.copy(alpha = BORDER_ALPHA), shape)
            .heightIn(min = if (compact) Dimens.coachBannerCompact else Dimens.coachBanner)
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
            .testTag("coach")
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs, Alignment.CenterVertically),
    ) {
        if (!compact) Text(stringResource(Res.string.coach_label), style = KevTheme.type.label)
        AnimatedContent(coach.line to coach.gain, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "coach") { (line, gain) ->
            Text(
                when (line) {
                    CoachLine.SOW -> stringResource(Res.string.coach_sow)
                    CoachLine.CAPTURE -> stringResource(Res.string.coach_capture, gain)
                    CoachLine.GOAL -> stringResource(Res.string.coach_goal)
                    CoachLine.WATCH -> stringResource(Res.string.coach_watch)
                    CoachLine.PROGRESS -> stringResource(Res.string.coach_progress, coach.score)
                },
                style = (if (compact) KevTheme.type.bodySmall else KevTheme.type.body).copy(color = KevColors.Ivory),
                modifier = Modifier.fillMaxWidth().testTag("coach-${line.name.lowercase()}"),
            )
        }
    }
}

private const val BACKGROUND_ALPHA = 0.9f
private const val BORDER_ALPHA = 0.5f
