package dev.kevin.kevawale.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kevawale.presentation.daily.DailyEvent
import dev.kevin.kevawale.presentation.daily.DailyPhase
import dev.kevin.kevawale.presentation.daily.DailyUiState
import dev.kevin.kevawale.presentation.daily.DailyViewModel
import dev.kevin.kevawale.presentation.game.BoardUiState
import dev.kevin.kevawale.presentation.game.PlayerLabel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.daily_already
import dev.kevin.kevawale.resources.daily_blocked
import dev.kevin.kevawale.resources.daily_done
import dev.kevin.kevawale.resources.daily_goal
import dev.kevin.kevawale.resources.daily_solved
import dev.kevin.kevawale.resources.daily_subtitle
import dev.kevin.kevawale.resources.daily_title
import dev.kevin.kevawale.resources.daily_tomorrow
import dev.kevin.kevawale.resources.daily_tries
import dev.kevin.kevawale.resources.daily_wrong
import dev.kevin.kevawale.resources.daily_wrong_none
import dev.kevin.kevawale.ui.board.BoardView
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.ScreenBackground
import dev.kevin.kevawale.ui.components.ScreenHeader
import dev.kevin.kevawale.ui.text.streakLine
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DailyScreen(viewModel: DailyViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DailyScreenContent(state, viewModel::onEvent)
}

/**
 * Le coup du jour : en-tête, consigne (toujours à la même place), plateau, puis la série.
 * Une fois le coup trouvé, le bouton de retour apparaît sous le plateau, à portée de pouce.
 */
@Composable
fun DailyScreenContent(
    state: DailyUiState,
    onEvent: (DailyEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-coup-du-jour")) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                stringResource(Res.string.daily_title, state.number),
                { onEvent(DailyEvent.BackClicked) },
                subtitle = stringResource(Res.string.daily_subtitle),
            )
            Instruction(state)
            BoardView(
                board = state.board,
                animation = state.animation,
                fast = state.fast,
                storeOwners = listOf(PlayerLabel.Me, PlayerLabel.DuoNorth),
                onPitTapped = { onEvent(DailyEvent.PitTapped(it)) },
                onAnimationFinished = { onEvent(DailyEvent.AnimationFinished(it)) },
                onSeedEvent = { onEvent(DailyEvent.BoardEffect(it)) },
                onBlockedTap = { onEvent(DailyEvent.PitTapped(it)) },
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("plateau"),
            )
            Footer(state, onEvent)
        }
    }
}

/** La consigne, puis la réponse du jeu à chaque essai : jamais un toucher sans effet. */
@Composable
private fun Instruction(state: DailyUiState) {
    val solved = state.phase == DailyPhase.SOLVED
    val text =
        when (state.phase) {
            DailyPhase.SEARCHING -> stringResource(Res.string.daily_goal)
            DailyPhase.BLOCKED -> stringResource(Res.string.daily_blocked)
            DailyPhase.WRONG ->
                if (state.lastGain == 0) {
                    stringResource(Res.string.daily_wrong_none)
                } else {
                    pluralStringResource(Res.plurals.daily_wrong, state.lastGain, state.lastGain)
                }
            DailyPhase.SOLVED -> stringResource(if (state.alreadyDone) Res.string.daily_already else Res.string.daily_solved, state.best)
        }
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Box(
        Modifier
            .widthIn(max = Dimens.contentMaxWidth)
            .fillMaxWidth()
            .background(KevColors.Indigo.copy(alpha = BANNER_ALPHA), shape)
            .border(Dimens.border, (if (solved) KevColors.GoldLight else KevColors.Gold).copy(alpha = BORDER_ALPHA), shape)
            .heightIn(min = Dimens.coachBannerCompact + Spacing.l)
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
            .testTag("coup-consigne")
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = KevTheme.type.body.copy(color = if (solved) KevColors.GoldLight else KevColors.Ivory),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("coup-${state.phase.name.lowercase()}"),
        )
    }
}

@Composable
private fun Footer(
    state: DailyUiState,
    onEvent: (DailyEvent) -> Unit,
) {
    val solved = state.phase == DailyPhase.SOLVED
    Column(
        Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().heightIn(min = Dimens.dailyFooter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically),
    ) {
        Text(streakLine(state.streak, state.nextMilestone), style = KevTheme.type.label, modifier = Modifier.testTag("serie"))
        if (solved) {
            val tries = pluralStringResource(Res.plurals.daily_tries, state.tries.coerceAtLeast(1), state.tries.coerceAtLeast(1))
            Text(
                tries + " · " + stringResource(Res.string.daily_tomorrow),
                style = KevTheme.type.bodySmall,
                textAlign = TextAlign.Center,
            )
            AppButton(
                stringResource(Res.string.daily_done),
                { onEvent(DailyEvent.BackClicked) },
                Modifier.fillMaxWidth().testTag("coup-termine"),
                ButtonStyle.PRIMARY,
            )
        }
    }
}

private const val BANNER_ALPHA = 0.9f
private const val BORDER_ALPHA = 0.6f

@Preview
@Composable
private fun DailyScreenPreview() {
    KevAwaleTheme {
        Box(Modifier.fillMaxSize()) {
            DailyScreenContent(
                DailyUiState(
                    number = 12,
                    board = BoardUiState(Awale.initialState(), legal = setOf(0, 1, 2, 3, 4, 5), previewEnabled = false),
                    streak = 3,
                    nextMilestone = 7,
                ),
                onEvent = {},
            )
        }
    }
}
