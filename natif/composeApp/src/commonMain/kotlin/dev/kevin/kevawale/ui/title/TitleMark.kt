package dev.kevin.kevawale.ui.title

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import dev.kevin.kevawale.domain.model.Rank
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.rank_line
import dev.kevin.kevawale.resources.title_awale
import dev.kevin.kevawale.resources.title_kev
import dev.kevin.kevawale.resources.title_name
import dev.kevin.kevawale.resources.title_over
import dev.kevin.kevawale.ui.text.rankName
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Le titre brodé, posé sur le tableau peint : le surtitre sur un ruban indigo, puis « Kev » et
 * « awalé » en Caprasimo écru, chacun sur sa pièce d'indigo, avec une ombre dure couleur terre.
 * Lu d'un seul tenant (« Kevawalé ») par les lecteurs d'écran. [size] : corps du titre.
 */
@Composable
fun TitleMark(
    rank: Rank,
    modifier: Modifier = Modifier,
    size: TextUnit = KevTheme.type.display.fontSize,
) {
    val name = stringResource(Res.string.title_name)
    val drop = with(LocalDensity.current) { Dimens.titleShadow.toPx() }
    val style =
        KevTheme.type.display.copy(
            fontSize = size,
            lineHeight = size,
            shadow = Shadow(KevColors.Earth, Offset(drop, drop), 0f),
        )
    Column(modifier, horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            stringResource(Res.string.title_over).uppercase(),
            style = KevTheme.type.label.copy(color = KevColors.Ecru, letterSpacing = OVER_SPACING.em),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.background(KevColors.Ndop).padding(horizontal = Spacing.s, vertical = Spacing.xs),
        )
        Column(
            Modifier.clearAndSetSemantics {
                heading()
                contentDescription = name
            },
            verticalArrangement = Arrangement.spacedBy(Dimens.titlePieceGap),
        ) {
            Piece(stringResource(Res.string.title_kev), style)
            Piece(stringResource(Res.string.title_awale), style)
        }
        if (rank != Rank.SEED) {
            Text(
                stringResource(Res.string.rank_line, rankName(rank)),
                style = KevTheme.type.label.copy(color = KevColors.Seed),
                modifier =
                    Modifier
                        .background(KevColors.NdopNight)
                        .padding(horizontal = Spacing.s, vertical = Spacing.xxs)
                        .testTag("rang"),
            )
        }
    }
}

/** Une pièce d'indigo et le mot brodé dessus. */
@Composable
private fun Piece(
    word: String,
    style: TextStyle,
) {
    Text(
        word,
        style = style,
        maxLines = 1,
        modifier =
            Modifier
                .background(KevColors.Ndop)
                .padding(start = Spacing.s, end = Spacing.m, bottom = Spacing.s),
    )
}

private const val OVER_SPACING = 0.18f
