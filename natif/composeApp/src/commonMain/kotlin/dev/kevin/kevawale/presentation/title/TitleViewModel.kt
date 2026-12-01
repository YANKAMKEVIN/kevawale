package dev.kevin.kevawale.presentation.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.GameStartGuard
import dev.kevin.kevawale.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class TitleViewModel(
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
    private val config: AppConfig,
) : ViewModel() {
    private val guard =
        GameStartGuard(
            hasSavedGame = { observeProgress().value.current != null },
            start = { navigator.open(Route.Game(it)) },
        )

    val state: StateFlow<TitleUiState> =
        combine(observeProgress(), guard.pending, ::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value, null))

    fun onEvent(event: TitleEvent) {
        when (event) {
            TitleEvent.ResumeClicked -> navigator.open(Route.Game(GameLaunch.Resume))
            TitleEvent.CampaignClicked -> navigator.open(Route.Campaign)
            TitleEvent.QuickClicked -> navigator.open(Route.Quick)
            TitleEvent.DuoClicked -> guard.request(GameLaunch.Duo)
            TitleEvent.RulesClicked -> navigator.open(Route.Rules)
            TitleEvent.SettingsClicked -> navigator.open(Route.Settings)
            TitleEvent.ReplaceConfirmed -> guard.confirm()
            TitleEvent.ReplaceDismissed -> guard.dismiss()
        }
    }

    private fun toUiState(
        p: Progress,
        pending: GameLaunch?,
    ) = TitleUiState(
        canResume = p.current != null,
        stars = Campaign.totalStars(p),
        version = config.version,
        isReplaceConfirmVisible = pending != null,
    )
}
