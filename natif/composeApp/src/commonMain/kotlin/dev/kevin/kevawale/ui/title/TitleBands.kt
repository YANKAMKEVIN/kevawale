package dev.kevin.kevawale.ui.title

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.kevin.kevawale.domain.campaign.TitleCloth
import dev.kevin.kevawale.domain.campaign.TitleCloth.Kind
import dev.kevin.kevawale.presentation.title.TitleEvent
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.band_duo
import dev.kevin.kevawale.resources.band_duo_note
import dev.kevin.kevawale.resources.band_first_note
import dev.kevin.kevawale.resources.band_quick
import dev.kevin.kevawale.resources.band_quick_note
import dev.kevin.kevawale.resources.band_resume
import dev.kevin.kevawale.resources.band_resume_note
import dev.kevin.kevawale.resources.band_route
import dev.kevin.kevawale.resources.band_route_note
import dev.kevin.kevawale.resources.band_route_note_stars
import dev.kevin.kevawale.resources.band_sow
import dev.kevin.kevawale.resources.band_sow_note
import dev.kevin.kevawale.resources.title_rules
import dev.kevin.kevawale.resources.title_settings
import dev.kevin.kevawale.ui.components.ModeButton
import dev.kevin.kevawale.ui.components.Strip
import dev.kevin.kevawale.ui.components.StripTone
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * La bande claire de l'accueil : écrue, nom brodé indigo (« Semer » ou « Reprendre »), et la note qui
 * nomme l'étape de la Route. Ses graines sautent l'une après l'autre, comme on sème.
 */
@Composable
fun MainBand(
    cloth: TitleCloth.Cloth,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val band = cloth.main
    val stage = cloth.stage
    val (name, note) =
        when (band.kind) {
            Kind.RESUME -> stringResource(Res.string.band_resume) to stringResource(Res.string.band_resume_note)
            Kind.FIRST_GAME -> stringResource(Res.string.band_sow) to stringResource(Res.string.band_first_note, stage.name, stage.place)
            else -> stringResource(Res.string.band_sow) to stringResource(Res.string.band_sow_note, stage.number, stage.place)
        }
    val sowing = rememberInfiniteTransition(label = "semer")
    val beat by sowing.animateFloat(0f, 1f, infiniteRepeatable(tween(SOW_MS, easing = LinearEasing), RepeatMode.Restart), label = "graines")
    Strip(
        name,
        { onEvent(TitleEvent.PlayClicked) },
        modifier.fillMaxWidth().testTag(if (band.kind == Kind.RESUME) "reprendre" else "jouer"),
        note = note,
        seeds = band.seeds,
        tone = StripTone.MAIN,
        minHeight = Dimens.stripMain,
        seedLift = { i -> hop(beat - i * SOW_STAGGER) },
        noteLines = 2,
    )
}

/**
 * Les autres bandes : la Route des Maîtres et la partie rapide côte à côte, puis « À deux sur la natte ».
 * [stacked] : une bande par ligne. Côte à côte, les graines se rangent en colonne au bout de la bande,
 * et seulement s'il y a la place : le nom passe avant.
 */
@Composable
fun OtherBands(
    cloth: TitleCloth.Cloth,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
) {
    val stage = cloth.stage
    val route =
        if (cloth.stars > 0) {
            stringResource(Res.string.band_route_note_stars, stage.number, stage.total, cloth.stars)
        } else {
            stringResource(Res.string.band_route_note, stage.number, stage.total)
        }
    val quick = stringResource(Res.string.band_quick_note, cloth.levels)
    BoxWithConstraints(modifier) {
        val seeded = stacked || maxWidth >= Dimens.seededRow
        val seeds = { kind: Kind -> if (seeded) cloth.bands.first { it.kind == kind }.seeds else 0 }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            val routeBand = @Composable { m: Modifier ->
                Band(stringResource(Res.string.band_route), route, seeds(Kind.ROUTE), m.testTag("campagne"), !stacked) {
                    onEvent(TitleEvent.CampaignClicked)
                }
            }
            val quickBand = @Composable { m: Modifier ->
                Band(stringResource(Res.string.band_quick), quick, seeds(Kind.QUICK), m.testTag("rapide"), !stacked) {
                    onEvent(TitleEvent.QuickClicked)
                }
            }
            if (stacked) {
                routeBand(Modifier.fillMaxWidth())
                quickBand(Modifier.fillMaxWidth())
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    routeBand(Modifier.weight(ROUTE_WEIGHT))
                    quickBand(Modifier.weight(1f))
                }
            }
            Band(
                stringResource(Res.string.band_duo),
                stringResource(Res.string.band_duo_note),
                cloth.bands.first { it.kind == Kind.DUO }.seeds,
                Modifier.fillMaxWidth().testTag("duo"),
                column = false,
            ) { onEvent(TitleEvent.DuoClicked) }
        }
    }
}

/** Les deux bandes courtes : Règles et Réglages. */
@Composable
fun ShortBands(
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        ModeButton(stringResource(Res.string.title_rules), {
            onEvent(TitleEvent.RulesClicked)
        }, Modifier.weight(1f).testTag("regles"), ghost = true)
        ModeButton(
            stringResource(Res.string.title_settings),
            { onEvent(TitleEvent.SettingsClicked) },
            Modifier.weight(1f).testTag("reglages"),
            ghost = true,
        )
    }
}

@Composable
private fun Band(
    name: String,
    note: String,
    seeds: Int,
    modifier: Modifier,
    column: Boolean,
    onClick: () -> Unit,
) {
    Strip(
        name,
        onClick,
        modifier,
        note = note,
        seeds = seeds,
        minHeight = Dimens.stripShort,
        nameStyle = KevTheme.type.band,
        seedColumn = column,
    )
}

/** Le saut d'une graine : un bond bref vers 78 % du cycle, puis elle se repose. */
private fun hop(t: Float): Float {
    val x = ((t % 1f) + 1f) % 1f
    return when {
        x < HOP_START -> 0f
        x < HOP_TOP -> (x - HOP_START) / (HOP_TOP - HOP_START)
        x < HOP_END -> 1f - (x - HOP_TOP) / (HOP_END - HOP_TOP)
        else -> 0f
    }
}

private const val SOW_MS = 3200
private const val SOW_STAGGER = 0.056f
private const val HOP_START = 0.7f
private const val HOP_TOP = 0.78f
private const val HOP_END = 0.86f
private const val ROUTE_WEIGHT = 1.25f
