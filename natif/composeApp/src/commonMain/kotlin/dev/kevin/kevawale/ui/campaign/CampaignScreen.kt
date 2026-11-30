package dev.kevin.kevawale.ui.campaign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.presentation.campaign.CampaignEvent
import dev.kevin.kevawale.presentation.campaign.CampaignUiState
import dev.kevin.kevawale.presentation.campaign.CampaignViewModel
import dev.kevin.kevawale.presentation.campaign.MasterCardUiState
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.campaign_locked
import dev.kevin.kevawale.resources.campaign_locked_name
import dev.kevin.kevawale.resources.campaign_locked_text
import dev.kevin.kevawale.resources.campaign_place
import dev.kevin.kevawale.resources.campaign_stars
import dev.kevin.kevawale.resources.campaign_title
import dev.kevin.kevawale.resources.stars_earned
import dev.kevin.kevawale.ui.components.GameCard
import dev.kevin.kevawale.ui.components.KevIcons
import dev.kevin.kevawale.ui.components.MenuScaffold
import dev.kevin.kevawale.ui.components.Portrait
import dev.kevin.kevawale.ui.components.StarRow
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CampaignScreen(viewModel: CampaignViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CampaignScreenContent(state, viewModel::onEvent)
}

@Composable
fun CampaignScreenContent(
    state: CampaignUiState,
    onEvent: (CampaignEvent) -> Unit,
) {
    MenuScaffold(
        title = stringResource(Res.string.campaign_title),
        subtitle = stringResource(Res.string.campaign_stars, state.totalStars, state.maxStars),
        onBack = { onEvent(CampaignEvent.BackClicked) },
        tag = "ecran-campagne",
    ) {
        state.masters.forEach { m -> MasterCard(m) { onEvent(CampaignEvent.MasterClicked(m.id)) } }
    }
}

@Composable
private fun MasterCard(
    m: MasterCardUiState,
    onClick: () -> Unit,
) {
    val accent = Color(m.accent.toInt())
    val lockedText = stringResource(Res.string.campaign_locked)
    GameCard(
        onClick = onClick,
        accent = accent,
        selected = m.isUnlocked,
        enabled = m.isUnlocked,
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("maitre-${m.id}")
                .semantics { if (!m.isUnlocked) disabled() },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            if (m.isUnlocked) {
                Portrait(m.portrait, m.name, accent, Dimens.portraitCard)
            } else {
                Portrait(null, "?", KevColors.WoodDark, Dimens.portraitCard)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(stringResource(Res.string.campaign_place, m.index, m.place), style = KevTheme.type.label.copy(color = accent))
                Text(if (m.isUnlocked) m.name else stringResource(Res.string.campaign_locked_name), style = KevTheme.type.heading)
                Text(if (m.isUnlocked) m.title else stringResource(Res.string.campaign_locked_text), style = KevTheme.type.bodySmall)
                StarRow(m.stars, stringResource(Res.string.stars_earned, m.stars.count { it }, m.stars.size))
            }
            if (!m.isUnlocked) {
                Box(Modifier.semantics { contentDescription = lockedText }) {
                    Icon(KevIcons.Lock, contentDescription = null, tint = KevColors.IvoryDim, modifier = Modifier.size(Dimens.icon))
                }
            }
        }
    }
}

@Preview
@Composable
private fun CampaignScreenPreview() {
    KevAwaleTheme {
        CampaignScreenContent(
            CampaignUiState(
                masters =
                    Masters.ALL.map {
                        MasterCardUiState(
                            it.id,
                            it.index,
                            it.name,
                            it.title,
                            it.place,
                            it.portrait,
                            it.accent,
                            it.index <= 2,
                            listOf(it.index == 1, false, false),
                        )
                    },
                totalStars = 1,
                maxStars = 24,
            ),
            onEvent = {},
        )
    }
}
