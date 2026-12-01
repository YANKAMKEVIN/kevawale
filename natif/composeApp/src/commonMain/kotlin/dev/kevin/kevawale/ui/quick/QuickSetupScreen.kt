package dev.kevin.kevawale.ui.quick

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.presentation.quick.LevelCardUiState
import dev.kevin.kevawale.presentation.quick.QuickSetupEvent
import dev.kevin.kevawale.presentation.quick.QuickSetupUiState
import dev.kevin.kevawale.presentation.quick.QuickSetupViewModel
import dev.kevin.kevawale.presentation.quick.StarterChoice
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.quick_draws
import dev.kevin.kevawale.resources.quick_losses
import dev.kevin.kevawale.resources.quick_play
import dev.kevin.kevawale.resources.quick_starter
import dev.kevin.kevawale.resources.quick_starter_me
import dev.kevin.kevawale.resources.quick_starter_random
import dev.kevin.kevawale.resources.quick_starter_them
import dev.kevin.kevawale.resources.quick_subtitle
import dev.kevin.kevawale.resources.quick_title
import dev.kevin.kevawale.resources.quick_wins
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.GameCard
import dev.kevin.kevawale.ui.components.MenuScaffold
import dev.kevin.kevawale.ui.components.ReplaceGameDialog
import dev.kevin.kevawale.ui.components.Segmented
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
fun QuickSetupScreen(viewModel: QuickSetupViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    QuickSetupScreenContent(state, viewModel::onEvent)
}

@Composable
fun QuickSetupScreenContent(
    state: QuickSetupUiState,
    onEvent: (QuickSetupEvent) -> Unit,
) {
    MenuScaffold(
        title = stringResource(Res.string.quick_title),
        subtitle = stringResource(Res.string.quick_subtitle),
        onBack = { onEvent(QuickSetupEvent.BackClicked) },
        tag = "ecran-rapide",
    ) {
        state.levels.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                row.forEach { l ->
                    LevelCard(l, state.levels.size, selected = l.id == state.selectedLevel, Modifier.weight(1f)) {
                        onEvent(QuickSetupEvent.LevelSelected(l.id))
                    }
                }
            }
        }
        Text(stringResource(Res.string.quick_starter), style = KevTheme.type.label)
        Segmented(
            options =
                listOf(
                    stringResource(Res.string.quick_starter_me) to StarterChoice.ME,
                    stringResource(Res.string.quick_starter_them) to StarterChoice.OPPONENT,
                    stringResource(Res.string.quick_starter_random) to StarterChoice.RANDOM,
                ),
            selected = state.starter,
            onSelect = { onEvent(QuickSetupEvent.StarterSelected(it)) },
            tagPrefix = "commence",
        )
        AppButton(
            stringResource(Res.string.quick_play),
            { onEvent(QuickSetupEvent.PlayClicked) },
            Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("jouer"),
            ButtonStyle.PRIMARY,
        )
        if (state.isReplaceConfirmVisible) {
            ReplaceGameDialog(
                onConfirm = { onEvent(QuickSetupEvent.ReplaceConfirmed) },
                onDismiss = { onEvent(QuickSetupEvent.ReplaceDismissed) },
            )
        }
    }
}

@Composable
private fun LevelCard(
    l: LevelCardUiState,
    count: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    GameCard(
        onClick = onClick,
        selected = selected,
        accent = KevColors.GoldLight,
        role = Role.RadioButton,
        modifier = modifier.testTag("niveau-${l.id}").semantics { this.selected = selected },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(l.name, style = KevTheme.type.heading)
            Text(l.blurb, style = KevTheme.type.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                for (i in 1..count) {
                    Box(
                        Modifier.size(Dimens.pip).background(
                            if (i <=
                                l.id
                            ) {
                                KevColors.Gold
                            } else {
                                KevColors.IvoryFaint.copy(alpha = 0.2f)
                            },
                            CircleShape,
                        ),
                    )
                }
            }
            if (l.hasRecord) {
                val parts =
                    listOfNotNull(
                        pluralStringResource(Res.plurals.quick_wins, l.wins, l.wins),
                        pluralStringResource(Res.plurals.quick_losses, l.losses, l.losses),
                        if (l.draws > 0) pluralStringResource(Res.plurals.quick_draws, l.draws, l.draws) else null,
                    )
                Text(parts.joinToString(" · "), style = KevTheme.type.caption.copy(color = KevColors.Gold))
            }
        }
    }
}

@Preview
@Composable
private fun QuickSetupScreenPreview() {
    KevAwaleTheme {
        QuickSetupScreenContent(
            QuickSetupUiState(
                levels =
                    AiLevels.ALL.map {
                        LevelCardUiState(
                            it.id,
                            it.name,
                            it.blurb,
                            if (it.id ==
                                3
                            ) {
                                2
                            } else {
                                0
                            },
                            if (it.id == 3) 1 else 0,
                            0,
                        )
                    },
            ),
            onEvent = {},
        )
    }
}
