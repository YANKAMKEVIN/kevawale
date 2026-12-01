package dev.kevin.kevawale.ui.title

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import dev.kevin.kevawale.presentation.title.DailyUiSummary
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.daily_card_check
import dev.kevin.kevawale.resources.daily_card_done
import dev.kevin.kevawale.resources.daily_card_new
import dev.kevin.kevawale.resources.daily_card_todo
import dev.kevin.kevawale.resources.daily_title
import dev.kevin.kevawale.ui.components.GameCard
import dev.kevin.kevawale.ui.text.streakLine
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Le rendez-vous quotidien, annoncé dès l'accueil : numéro du coup du jour, s'il reste à trouver
 * (pastille « Nouveau ») ou non (« ✓ Fait », jamais la couleur seule), la série et son prochain palier.
 */
@Composable
fun DailyCard(
    daily: DailyUiSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GameCard(
        onClick = onClick,
        modifier = modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("coup-du-jour"),
        accent = KevColors.Gold,
        selected = !daily.doneToday,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(Res.string.daily_title, daily.number), style = KevTheme.type.heading)
                Text(
                    stringResource(if (daily.doneToday) Res.string.daily_card_check else Res.string.daily_card_new),
                    style = KevTheme.type.label.copy(color = if (daily.doneToday) KevColors.Jade else KevColors.Ebony),
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(if (daily.doneToday) KevColors.Transparent else KevColors.Gold)
                            .padding(horizontal = Spacing.s, vertical = Spacing.xxs)
                            .testTag("coup-du-jour-etat"),
                )
            }
            Text(
                stringResource(if (daily.doneToday) Res.string.daily_card_done else Res.string.daily_card_todo),
                style = KevTheme.type.bodySmall,
            )
            Text(streakLine(daily.streak, daily.nextMilestone), style = KevTheme.type.label, modifier = Modifier.testTag("serie"))
        }
    }
}
