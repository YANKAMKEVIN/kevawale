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
import dev.kevin.kevawale.presentation.title.TitleEvent
import dev.kevin.kevawale.presentation.title.TitleUiState
import dev.kevin.kevawale.presentation.title.TitleViewModel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.title_campaign
import dev.kevin.kevawale.resources.title_campaign_stars
import dev.kevin.kevawale.resources.title_duo
import dev.kevin.kevawale.resources.title_footnote
import dev.kevin.kevawale.resources.title_name
import dev.kevin.kevawale.resources.title_quick
import dev.kevin.kevawale.resources.title_resume
import dev.kevin.kevawale.resources.title_rules
import dev.kevin.kevawale.resources.title_settings
import dev.kevin.kevawale.resources.title_tagline
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.FloatingSeeds
import dev.kevin.kevawale.ui.components.Ornament
import dev.kevin.kevawale.ui.components.PaintedBackdrop
import dev.kevin.kevawale.ui.components.ReplaceGameDialog
import dev.kevin.kevawale.ui.components.ScreenBackground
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
            // Avec une partie en cours, le menu compte un bouton de plus : on remonte le titre
            // pour que tout, pied de page compris, tienne sans défiler.
            val top = maxHeight * if (state.canResume) TOP_SPACE_RESUME else TOP_SPACE
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.l, vertical = Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(top))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier.graphicsLayer {
                            alpha = rise.value
                            translationY = (1 - rise.value) * RISE_PX
                        },
                ) {
                    Text(stringResource(Res.string.title_name), style = KevTheme.type.display, modifier = Modifier.semantics { heading() })
                    Ornament(Modifier.padding(vertical = Spacing.s))
                    Text(stringResource(Res.string.title_tagline), style = KevTheme.type.quote, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(Spacing.xxl))
                Menu(state, onEvent, Modifier.graphicsLayer { alpha = rise.value })
                Spacer(Modifier.height(Spacing.l))
                Text(stringResource(Res.string.title_footnote, state.version), style = KevTheme.type.caption)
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
private fun Menu(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        val w = Modifier.fillMaxWidth()
        if (state.canResume) {
            AppButton(
                stringResource(Res.string.title_resume),
                { onEvent(TitleEvent.ResumeClicked) },
                w.testTag("reprendre"),
                ButtonStyle.PRIMARY,
            )
        }
        val campaign =
            if (state.stars >
                0
            ) {
                stringResource(Res.string.title_campaign_stars, state.stars)
            } else {
                stringResource(Res.string.title_campaign)
            }
        AppButton(campaign, {
            onEvent(TitleEvent.CampaignClicked)
        }, w.testTag("campagne"), if (state.canResume) ButtonStyle.NORMAL else ButtonStyle.PRIMARY)
        AppButton(stringResource(Res.string.title_quick), { onEvent(TitleEvent.QuickClicked) }, w.testTag("rapide"))
        AppButton(stringResource(Res.string.title_duo), { onEvent(TitleEvent.DuoClicked) }, w.testTag("duo"))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            AppButton(stringResource(Res.string.title_rules), {
                onEvent(TitleEvent.RulesClicked)
            }, Modifier.weight(1f).testTag("regles"), ButtonStyle.GHOST)
            AppButton(stringResource(Res.string.title_settings), {
                onEvent(TitleEvent.SettingsClicked)
            }, Modifier.weight(1f).testTag("reglages"), ButtonStyle.GHOST)
        }
    }
}

private const val RISE_MS = 900
private const val TOP_SPACE = 0.28f
private const val TOP_SPACE_RESUME = 0.12f
private const val RISE_PX = 60f

@Preview
@Composable
private fun TitleScreenPreview() {
    KevAwaleTheme { Box { TitleScreenContent(TitleUiState(canResume = true, stars = 7, version = "1.0.0"), onEvent = {}) } }
}
