package dev.kevin.kevawale.ui.title

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevawale.presentation.title.DailyUiSummary
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.daily_card_check
import dev.kevin.kevawale.resources.daily_card_new
import dev.kevin.kevawale.resources.daily_title
import dev.kevin.kevawale.ui.components.LocalUiFeedback
import dev.kevin.kevawale.ui.components.ndopPiece
import dev.kevin.kevawale.ui.text.streakLine
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Le rendez-vous quotidien, cousu sur le pagne au-dessus de la bande claire : numéro du coup du jour,
 * la série et son prochain palier, et un écusson qui dit s'il reste à trouver (« Nouveau », graine
 * pleine) ou non (« ✓ Fait », jamais la couleur seule).
 */
@Composable
fun DailyCard(
    daily: DailyUiSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalUiFeedback.current
    Row(
        modifier
            .ndopPiece(fill = KevColors.NdopNight, shade = KevColors.Ebony, accent = if (daily.doneToday) null else KevColors.Seed)
            .clickable(role = Role.Button) {
                feedback()
                onClick()
            }.defaultMinSize(minHeight = Dimens.stripShort)
            .padding(start = Spacing.l, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs + Dimens.clothDrop)
            .testTag("coup-du-jour"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.daily_title, daily.number), style = KevTheme.type.button, maxLines = 1)
            Text(
                streakLine(daily.streak, daily.nextMilestone),
                style = KevTheme.type.stripNote.copy(color = KevColors.Seed),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("serie"),
            )
        }
        Text(
            stringResource(if (daily.doneToday) Res.string.daily_card_check else Res.string.daily_card_new),
            style = KevTheme.type.label.copy(color = if (daily.doneToday) KevColors.Jade else KevColors.Ndop),
            modifier =
                Modifier
                    .background(if (daily.doneToday) KevColors.Transparent else KevColors.Seed, RoundedCornerShape(Dimens.clothCorner))
                    .padding(horizontal = Spacing.s, vertical = Spacing.xxs)
                    .testTag("coup-du-jour-etat"),
        )
    }
}
