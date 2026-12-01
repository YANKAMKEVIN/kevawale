package dev.kevin.kevawale.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevawale.presentation.game.ResultUiState
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.result_promoted
import dev.kevin.kevawale.ui.text.defeatText
import dev.kevin.kevawale.ui.text.featText
import dev.kevin.kevawale.ui.text.rankName
import dev.kevin.kevawale.ui.text.rewardText
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** La phrase de la partie : l'exploit d'une victoire, ou ce qui a manqué dans une défaite. */
@Composable
fun ResultStory(result: ResultUiState) {
    result.praise?.let {
        Text(
            featText(it.feat),
            style = KevTheme.type.body.copy(color = KevColors.Ivory),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("exploit"),
        )
    }
    result.defeat?.let {
        Text(
            defeatText(it),
            style = KevTheme.type.body.copy(color = KevColors.Ivory),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("defaite-expliquee"),
        )
    }
}

/** Ce que la victoire rapporte (nouveau rang) et ce qui vient ensuite (prochaine récompense, annoncée à l'avance). */
@Composable
fun ResultRewards(result: ResultUiState) {
    result.promotedTo?.let {
        Text(
            stringResource(Res.string.result_promoted, rankName(it)),
            style = KevTheme.type.label.copy(color = KevColors.Ebony),
            modifier =
                Modifier
                    .clip(CircleShape)
                    .background(KevColors.Gold)
                    .padding(horizontal = Spacing.m, vertical = Spacing.xs)
                    .testTag("nouveau-rang"),
        )
    }
    result.reward?.let {
        Text(
            rewardText(it),
            style = KevTheme.type.bodySmall.copy(color = KevColors.GoldLight),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("prochaine-recompense"),
        )
    }
}
