package dev.kevin.kevawale.ui.campaign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.presentation.campaign.MasterIntroEvent
import dev.kevin.kevawale.presentation.campaign.MasterIntroUiState
import dev.kevin.kevawale.presentation.campaign.MasterIntroViewModel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.intro_challenge
import dev.kevin.kevawale.resources.intro_lesson
import dev.kevin.kevawale.resources.intro_master_starts
import dev.kevin.kevawale.resources.intro_you_start
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.KevIcons
import dev.kevin.kevawale.ui.components.MenuScaffold
import dev.kevin.kevawale.ui.components.Portrait
import dev.kevin.kevawale.ui.components.ReplaceGameDialog
import dev.kevin.kevawale.ui.text.goalText
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun MasterIntroScreen(
    masterId: String,
    viewModel: MasterIntroViewModel = koinViewModel { parametersOf(masterId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MasterIntroScreenContent(state, viewModel::onEvent)
}

@Composable
fun MasterIntroScreenContent(
    state: MasterIntroUiState,
    onEvent: (MasterIntroEvent) -> Unit,
) {
    val accent = Color(state.accent.toInt())
    MenuScaffold(title = state.place, onBack = { onEvent(MasterIntroEvent.BackClicked) }, tag = "ecran-maitre") {
        Portrait(state.portrait, state.name, accent, Dimens.portraitLarge, glow = true)
        Text(state.name, style = KevTheme.type.title)
        Text(state.title, style = KevTheme.type.label.copy(color = accent))
        Text("« ${state.intro} »", style = KevTheme.type.quote, textAlign = TextAlign.Center)
        val lesson = stringResource(Res.string.intro_lesson)
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = KevColors.Gold)) { append(lesson) }
                append(state.lesson)
            },
            style = KevTheme.type.body,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(KevColors.Indigo.copy(alpha = 0.35f), RoundedCornerShape(Dimens.cardRadius))
                    .padding(Spacing.m),
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            state.goals.forEachIndexed { i, g ->
                val on = state.stars.getOrElse(i) { false }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Icon(
                        KevIcons.Star,
                        null,
                        tint = if (on) KevColors.GoldLight else KevColors.IvoryFaint.copy(alpha = 0.2f),
                        modifier = Modifier.size(Dimens.star),
                    )
                    Text(goalText(g), style = KevTheme.type.body)
                }
            }
        }
        AppButton(
            stringResource(Res.string.intro_challenge, state.name),
            { onEvent(MasterIntroEvent.ChallengeClicked) },
            Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("defier"),
            ButtonStyle.PRIMARY,
        )
        Text(
            if (state.youStart) stringResource(Res.string.intro_you_start) else stringResource(Res.string.intro_master_starts, state.name),
            style = KevTheme.type.caption,
        )
        if (state.isReplaceConfirmVisible) {
            ReplaceGameDialog(
                onConfirm = { onEvent(MasterIntroEvent.ReplaceConfirmed) },
                onDismiss = { onEvent(MasterIntroEvent.ReplaceDismissed) },
            )
        }
    }
}

@Preview
@Composable
private fun MasterIntroScreenPreview() {
    val m = Masters.ALL[1]
    KevAwaleTheme {
        MasterIntroScreenContent(
            MasterIntroUiState(
                m.id,
                m.index,
                m.name,
                m.title,
                m.place,
                m.portrait,
                m.accent,
                m.intro,
                m.lesson,
                m.stars,
                listOf(true, false, false),
                m.starter == Player.SOUTH,
            ),
            onEvent = {},
        )
    }
}
