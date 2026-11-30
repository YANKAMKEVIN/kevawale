package dev.kevin.kevawale.ui.ending

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.presentation.ending.EndingEvent
import dev.kevin.kevawale.presentation.ending.EndingUiState
import dev.kevin.kevawale.presentation.ending.EndingViewModel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.ending_crown
import dev.kevin.kevawale.resources.ending_done
import dev.kevin.kevawale.resources.ending_quote
import dev.kevin.kevawale.resources.ending_stars
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.FloatingSeeds
import dev.kevin.kevawale.ui.components.Ornament
import dev.kevin.kevawale.ui.components.PaintedBackdrop
import dev.kevin.kevawale.ui.components.ScreenBackground
import dev.kevin.kevawale.ui.game.SeedRain
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EndingScreen(viewModel: EndingViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EndingScreenContent(state, viewModel::onEvent)
}

@Composable
fun EndingScreenContent(
    state: EndingUiState,
    onEvent: (EndingEvent) -> Unit,
) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(RISE_MS)) }
    ScreenBackground(Modifier.testTag("ecran-fin")) {
        PaintedBackdrop()
        FloatingSeeds(Modifier.fillMaxSize())
        SeedRain(Modifier.fillMaxSize())
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.xl)
                    .graphicsLayer { alpha = rise.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.CenterVertically),
        ) {
            Text(stringResource(Res.string.ending_crown), style = KevTheme.type.title, textAlign = TextAlign.Center)
            Ornament()
            Text(stringResource(Res.string.ending_quote), style = KevTheme.type.quote, textAlign = TextAlign.Center)
            Text(
                stringResource(Res.string.ending_stars, state.stars, state.maxStars),
                style = KevTheme.type.body,
                textAlign = TextAlign.Center,
            )
            AppButton(
                stringResource(Res.string.ending_done),
                { onEvent(EndingEvent.DoneClicked) },
                Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("terminer"),
                ButtonStyle.PRIMARY,
            )
        }
    }
}

private const val RISE_MS = 1600

@Preview
@Composable
private fun EndingScreenPreview() {
    KevAwaleTheme { EndingScreenContent(EndingUiState(19, 24), onEvent = {}) }
}
