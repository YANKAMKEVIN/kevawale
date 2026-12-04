package dev.kevin.kevawale.ui.title

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.model.Rank
import dev.kevin.kevawale.presentation.title.DailyUiSummary
import dev.kevin.kevawale.presentation.title.TitleEvent
import dev.kevin.kevawale.presentation.title.TitleUiState
import dev.kevin.kevawale.presentation.title.TitleViewModel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.title_footnote
import dev.kevin.kevawale.ui.components.FloatingSeeds
import dev.kevin.kevawale.ui.components.PaintedBackdrop
import dev.kevin.kevawale.ui.components.ScreenBackground
import dev.kevin.kevawale.ui.components.Selvage
import dev.kevin.kevawale.ui.components.ndopMotif
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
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
 * Accueil : le tableau peint reste le décor, entier, sans voile ; le titre brodé y est posé en haut.
 * En bas, un pan de pagne ndop bordé de sa lisière porte les bandes cousues. La bande claire (« Semer »
 * ou « Reprendre ») tombe aux trois quarts de la hauteur, à portée de pouce. Téléphone couché : le
 * titre à gauche sur le tableau, le pagne en pan à droite.
 */
@Composable
fun TitleScreenContent(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(RISE_MS)) }
    ScreenBackground(Modifier.testTag("ecran-titre")) {
        PaintedBackdrop(veil = false)
        FloatingSeeds(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val title =
                Modifier.graphicsLayer {
                    alpha = rise.value
                    translationY = (1 - rise.value) * RISE_PX
                }
            val height = maxHeight
            val width = maxWidth
            val markSize = if (maxWidth < Dimens.narrowScreen) NARROW_TITLE else KevTheme.type.display.fontSize
            if (maxHeight >= Dimens.tallScreen) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        TitleMark(
                            state.rank,
                            title
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                                ).padding(Spacing.l),
                            markSize,
                        )
                    }
                    PortraitCloth(state, onEvent, lower = height * LOWER_SHARE)
                }
            } else {
                Row(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                            .padding(Spacing.l),
                    ) {
                        TitleMark(state.rank, title, LANDSCAPE_TITLE)
                    }
                    LandscapeCloth(state, onEvent, Modifier.width(min(width * PANEL_SHARE, Dimens.clothPanel)))
                }
            }
        }
    }
}

/**
 * Le pan de pagne en bas de l'écran. Au-dessus de la bande claire : Règles et Réglages, puis le coup du
 * jour ; dessous, une part fixe de la hauteur ([lower]) porte les autres bandes et la mention.
 */
@Composable
private fun PortraitCloth(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    lower: Dp,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clothShadow(top = true)
            .background(KevColors.Ndop)
            .ndopMotif(),
    ) {
        Selvage(Modifier.fillMaxWidth().height(Dimens.selvage))
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val column = Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()
            Spacer(Modifier.height(Spacing.m))
            ShortBands(onEvent, column)
            Spacer(Modifier.height(Spacing.s))
            DailyCard(state.daily, { onEvent(TitleEvent.DailyClicked) }, column)
            Spacer(Modifier.height(Spacing.m))
            MainBand(state.cloth, onEvent, column)
            Column(
                column.heightIn(min = lower),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(Spacing.xxs))
                OtherBands(state.cloth, onEvent, Modifier.fillMaxWidth())
                Footnote(state)
            }
        }
    }
}

/** Téléphone couché : le pan de pagne à droite, lisière verticale, les bandes défilent. */
@Composable
private fun LandscapeCloth(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier
            .fillMaxHeight()
            .clothShadow(top = false)
            .background(KevColors.Ndop)
            .ndopMotif(),
    ) {
        Selvage(Modifier.fillMaxHeight().width(Dimens.selvage), vertical = true)
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            MainBand(state.cloth, onEvent)
            OtherBands(state.cloth, onEvent, Modifier.fillMaxWidth())
            DailyCard(state.daily, { onEvent(TitleEvent.DailyClicked) }, Modifier.fillMaxWidth())
            ShortBands(onEvent, Modifier.fillMaxWidth())
            Footnote(state)
        }
    }
}

@Composable
private fun Footnote(state: TitleUiState) {
    Text(
        stringResource(Res.string.title_footnote, state.version),
        style = KevTheme.type.caption.copy(color = KevColors.Ecru.copy(alpha = FOOTNOTE_ALPHA)),
        textAlign = TextAlign.Center,
        modifier = Modifier.background(KevColors.Ndop).padding(horizontal = Spacing.s),
    )
}

/** L'ombre que le pagne jette sur le tableau : au-dessus (portrait) ou à gauche (couché). */
private fun Modifier.clothShadow(top: Boolean): Modifier =
    drawBehind {
        val reach = Dimens.clothShadow.toPx()
        val dark = Color.Black.copy(alpha = SHADOW_ALPHA)
        if (top) {
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, dark), startY = -reach, endY = 0f),
                Offset(0f, -reach),
                Size(size.width, reach),
            )
        } else {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, dark), startX = -reach, endX = 0f),
                Offset(-reach, 0f),
                Size(reach, size.height),
            )
        }
    }

private const val RISE_MS = 900
private const val RISE_PX = 60f

/** Part de la hauteur laissée sous la bande claire : son centre tombe vers 75 % de l'écran. */
private const val LOWER_SHARE = 0.2f
private const val PANEL_SHARE = 0.46f
private const val FOOTNOTE_ALPHA = 0.75f
private const val SHADOW_ALPHA = 0.45f
private val NARROW_TITLE = 50.sp
private val LANDSCAPE_TITLE = 50.sp

@Preview
@Composable
private fun TitleScreenPreview() {
    KevAwaleTheme {
        Box {
            TitleScreenContent(
                TitleUiState(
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
