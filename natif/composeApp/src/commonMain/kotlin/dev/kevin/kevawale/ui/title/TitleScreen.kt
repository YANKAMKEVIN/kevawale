package dev.kevin.kevawale.ui.title

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.model.Rank
import dev.kevin.kevawale.presentation.title.DailyUiSummary
import dev.kevin.kevawale.presentation.title.PrimaryAction
import dev.kevin.kevawale.presentation.title.TitleEvent
import dev.kevin.kevawale.presentation.title.TitleUiState
import dev.kevin.kevawale.presentation.title.TitleViewModel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.rank_line
import dev.kevin.kevawale.resources.title_campaign_short
import dev.kevin.kevawale.resources.title_campaign_short_stars
import dev.kevin.kevawale.resources.title_duo_short
import dev.kevin.kevawale.resources.title_footnote
import dev.kevin.kevawale.resources.title_name
import dev.kevin.kevawale.resources.title_play_campaign
import dev.kevin.kevawale.resources.title_play_challenge
import dev.kevin.kevawale.resources.title_play_first
import dev.kevin.kevawale.resources.title_quick_short
import dev.kevin.kevawale.resources.title_resume
import dev.kevin.kevawale.resources.title_rules
import dev.kevin.kevawale.resources.title_settings
import dev.kevin.kevawale.resources.title_tagline
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.FloatingSeeds
import dev.kevin.kevawale.ui.components.ModeButton
import dev.kevin.kevawale.ui.components.Ornament
import dev.kevin.kevawale.ui.components.PaintedBackdrop
import dev.kevin.kevawale.ui.components.ReplaceGameDialog
import dev.kevin.kevawale.ui.components.ScreenBackground
import dev.kevin.kevawale.ui.text.rankName
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TitleScreen(viewModel: TitleViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TitleScreenContent(state, viewModel::onEvent)
}

/**
 * Accueil : un seul gros bouton, à portée de pouce (aux trois quarts de la hauteur), qui lance toujours
 * la suite la plus naturelle. Le coup du jour au-dessus, les autres façons de jouer en dessous, en petit.
 */
@Composable
fun TitleScreenContent(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(RISE_MS)) }
    ScreenBackground(Modifier.testTag("ecran-titre")) {
        PaintedBackdrop()
        FloatingSeeds(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val fade = Modifier.graphicsLayer { alpha = rise.value }
            if (maxHeight >= Dimens.tallScreen) {
                val lower = maxHeight * LOWER_SHARE
                Column(
                    Modifier.fillMaxSize().padding(horizontal = Spacing.l, vertical = Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.weight(TITLE_AIR))
                        Heading(state, rise.value)
                        Spacer(Modifier.weight(1f))
                        DailyCard(state.daily, { onEvent(TitleEvent.DailyClicked) }, fade)
                        Spacer(Modifier.height(Spacing.l))
                    }
                    PlayButton(state.primary, onEvent, fade)
                    // Le bas de l'écran garde une part fixe de la hauteur : le gros bouton reste à portée de pouce.
                    Column(
                        Modifier.heightIn(min = lower).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        Spacer(Modifier.height(Spacing.s))
                        Secondary(state, onEvent, fade)
                        Footnote(state)
                    }
                }
            } else {
                // Écran bas (téléphone couché) : même ordre, en colonne qui défile.
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.l),
                ) {
                    Heading(state, rise.value)
                    PlayButton(state.primary, onEvent, fade)
                    DailyCard(state.daily, { onEvent(TitleEvent.DailyClicked) }, fade)
                    Secondary(state, onEvent, fade)
                    Footnote(state)
                }
            }
        }
        if (state.isReplaceConfirmVisible) {
            ReplaceGameDialog(
                onConfirm = { onEvent(TitleEvent.ReplaceConfirmed) },
                onDismiss = { onEvent(TitleEvent.ReplaceDismissed) },
            )
        }
    }
}

@Composable
private fun Heading(
    state: TitleUiState,
    rise: Float,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier.graphicsLayer {
                alpha = rise
                translationY = (1 - rise) * RISE_PX
            },
    ) {
        Text(stringResource(Res.string.title_name), style = KevTheme.type.display, modifier = Modifier.semantics { heading() })
        Ornament(Modifier.padding(vertical = Spacing.s))
        Text(stringResource(Res.string.title_tagline), style = KevTheme.type.quote, textAlign = TextAlign.Center)
        if (state.rank != Rank.SEED) {
            Text(
                stringResource(Res.string.rank_line, rankName(state.rank)),
                style = KevTheme.type.label,
                modifier = Modifier.padding(top = Spacing.s).testTag("rang"),
            )
        }
    }
}

/** Le gros bouton : une seule couleur d'action (l'or), au moins 240 × 64 dp. */
@Composable
private fun PlayButton(
    action: PrimaryAction,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val text =
        when (action) {
            PrimaryAction.FirstGame -> stringResource(Res.string.title_play_first)
            PrimaryAction.Resume -> stringResource(Res.string.title_resume)
            is PrimaryAction.Challenge -> stringResource(Res.string.title_play_challenge, action.name)
            PrimaryAction.Campaign -> stringResource(Res.string.title_play_campaign)
        }
    AppButton(
        text,
        { onEvent(TitleEvent.PlayClicked) },
        modifier
            .widthIn(min = Dimens.playMinWidth, max = Dimens.menuMaxWidth)
            .fillMaxWidth()
            .height(Dimens.buttonHeightLarge)
            .testTag(if (action == PrimaryAction.Resume) "reprendre" else "jouer"),
        ButtonStyle.PRIMARY,
    )
}

/** Les autres façons de jouer, puis règles et réglages : présents, mais jamais en concurrence avec le gros bouton. */
@Composable
private fun Secondary(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            val campaign =
                if (state.stars > 0) {
                    stringResource(Res.string.title_campaign_short_stars, state.stars)
                } else {
                    stringResource(Res.string.title_campaign_short)
                }
            ModeButton(campaign, { onEvent(TitleEvent.CampaignClicked) }, Modifier.weight(CAMPAIGN_WEIGHT).testTag("campagne"))
            ModeButton(
                stringResource(Res.string.title_quick_short),
                { onEvent(TitleEvent.QuickClicked) },
                Modifier.weight(1f).testTag("rapide"),
            )
            ModeButton(stringResource(Res.string.title_duo_short), { onEvent(TitleEvent.DuoClicked) }, Modifier.weight(1f).testTag("duo"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            ModeButton(
                stringResource(Res.string.title_rules),
                { onEvent(TitleEvent.RulesClicked) },
                Modifier.weight(1f).testTag("regles"),
                ghost = true,
            )
            ModeButton(
                stringResource(Res.string.title_settings),
                { onEvent(TitleEvent.SettingsClicked) },
                Modifier.weight(1f).testTag("reglages"),
                ghost = true,
            )
        }
    }
}

@Composable
private fun Footnote(state: TitleUiState) {
    Text(stringResource(Res.string.title_footnote, state.version), style = KevTheme.type.caption)
}

private const val RISE_MS = 900
private const val RISE_PX = 60f

/** Part de la hauteur laissée sous le gros bouton : son centre tombe vers 75 % de l'écran. */
private const val LOWER_SHARE = 0.2f
private const val TITLE_AIR = 0.45f
private const val CAMPAIGN_WEIGHT = 1.35f

@Preview
@Composable
private fun TitleScreenPreview() {
    KevAwaleTheme {
        Box {
            TitleScreenContent(
                TitleUiState(
                    primary = PrimaryAction.Challenge("mama-ngo", "Mama Ngo"),
                    stars = 7,
                    version = "1.0.0",
                    daily = DailyUiSummary(number = 12, streak = 3, nextMilestone = 7),
                    rank = Rank.SOWER,
                ),
                onEvent = {},
            )
        }
    }
}
