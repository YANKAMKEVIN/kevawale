package dev.kevin.kevawale.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing

/** Les trois tissus d'une bande. */
enum class StripTone {
    /** Écru, texte indigo : le geste à faire, une seule par écran. */
    MAIN,

    /** Indigo, texte écru : les autres choix. */
    CLOTH,

    /** Indigo de l'envers, plus sourd : quitter, annuler, les choix discrets. */
    DEEP,
}

/**
 * Une bande de pagne cousue, le bouton du jeu : un nom, une note dessous, des graines brodées au bout
 * ([seeds], au bout de la ligne du nom, ou en colonne au bout de la bande si [seedColumn] ; côté fin de
 * ligne, donc à gauche en droite-à-gauche). Le nom se resserre plutôt que d'être coupé. Elle s'enfonce sous le doigt (son
 * ombre dure se réduit), joue le son d'interface et un effleurement.
 */
@Composable
fun Strip(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    seeds: Int = 0,
    tone: StripTone = StripTone.CLOTH,
    minHeight: Dp = Dimens.strip,
    centered: Boolean = false,
    enabled: Boolean = true,
    nameStyle: TextStyle? = null,
    seedLift: (Int) -> Float = { 0f },
    seedColumn: Boolean = false,
    noteLines: Int = 1,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed && enabled) 1f else 0f)
    val colors = stripColors(tone)
    val style = nameStyle ?: if (tone == StripTone.MAIN) KevTheme.type.strip else KevTheme.type.button
    Row(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .ndopPiece(fill = colors.fill, shade = colors.shade, stitch = colors.stitch, sink = sink)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                feedback()
                onClick()
            }.defaultMinSize(minHeight = minHeight)
            .graphicsLayer { translationY = sink * Dimens.clothDrop.toPx() }
            .padding(start = Spacing.m, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs + Dimens.clothDrop),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.spacedBy(Spacing.s),
    ) {
        Column(
            if (centered) Modifier else Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            // Les graines au bout de la ligne du nom : la note garde toute la largeur.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                StripName(name, style.copy(color = colors.text), centered, if (centered) Modifier else Modifier.weight(1f, fill = false))
                if (seeds > 0 && !seedColumn) SeedRow(seeds, color = colors.seed, lift = seedLift)
            }
            if (note != null) {
                BasicText(
                    note,
                    style = KevTheme.type.stripNote.copy(color = colors.note),
                    maxLines = noteLines,
                    softWrap = noteLines > 1,
                    overflow = TextOverflow.Clip,
                    autoSize = TextAutoSize.StepBased(MIN_NOTE, KevTheme.type.stripNote.fontSize, NAME_STEP),
                )
            }
        }
        if (seeds > 0 && seedColumn) SeedColumn(seeds, colors.seed)
    }
}

/**
 * Le nom d'une bande. Centré (bouton), il peut tenir sur deux lignes ; aligné (bande de l'accueil), il
 * reste sur une ligne et se resserre (autoSize) plutôt que d'être coupé.
 */
@Composable
private fun StripName(
    name: String,
    style: TextStyle,
    centered: Boolean,
    modifier: Modifier,
) {
    if (centered) {
        BasicText(name, modifier, style.copy(textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
    } else {
        BasicText(
            name,
            modifier,
            style.copy(textAlign = TextAlign.Start),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            autoSize = TextAutoSize.StepBased(MIN_NAME, style.fontSize, NAME_STEP),
        )
    }
}

/** Les couleurs d'un tissu : fond, tranche, couture, nom, note, graines. */
data class StripColors(
    val fill: Color,
    val shade: Color,
    val stitch: Color,
    val text: Color,
    val note: Color,
    val seed: Color,
)

fun stripColors(tone: StripTone): StripColors =
    when (tone) {
        StripTone.MAIN ->
            StripColors(
                fill = KevColors.Ecru,
                shade = KevColors.EcruShade,
                stitch = KevColors.Ndop.copy(alpha = MAIN_STITCH),
                text = KevColors.Ndop,
                note = KevColors.Ndop,
                seed = KevColors.Earth,
            )
        StripTone.CLOTH ->
            StripColors(
                fill = KevColors.Ndop,
                shade = KevColors.NdopNight,
                stitch = KevColors.Ecru.copy(alpha = CLOTH_STITCH),
                text = KevColors.Ecru,
                note = KevColors.Ecru.copy(alpha = NOTE),
                seed = KevColors.Seed,
            )
        StripTone.DEEP ->
            StripColors(
                fill = KevColors.NdopNight,
                shade = KevColors.Ebony,
                stitch = KevColors.Ecru.copy(alpha = DEEP_STITCH),
                text = KevColors.Ecru,
                note = KevColors.Ecru.copy(alpha = NOTE),
                seed = KevColors.Seed,
            )
    }

private const val DISABLED_ALPHA = 0.45f
private val MIN_NAME = 11.sp
private val MIN_NOTE = 10.sp
private val NAME_STEP = 0.5.sp
private const val MAIN_STITCH = 0.75f
private const val CLOTH_STITCH = 0.85f
private const val DEEP_STITCH = 0.5f
private const val NOTE = 0.88f
