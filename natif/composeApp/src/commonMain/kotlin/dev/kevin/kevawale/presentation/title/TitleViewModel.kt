package dev.kevin.kevawale.presentation.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class TitleViewModel(
    observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
    private val config: AppConfig,
) : ViewModel() {
    val state: StateFlow<TitleUiState> =
        observeProgress()
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value))

    fun onEvent(event: TitleEvent) {
        when (event) {
            TitleEvent.ResumeClicked -> navigator.open(Route.Game(GameLaunch.Resume))
            TitleEvent.CampaignClicked -> navigator.open(Route.Campaign)
            TitleEvent.QuickClicked -> navigator.open(Route.Quick)
            TitleEvent.DuoClicked -> navigator.open(Route.Game(GameLaunch.Duo))
            TitleEvent.RulesClicked -> navigator.open(Route.Rules)
            TitleEvent.SettingsClicked -> navigator.open(Route.Settings)
        }
    }

    private fun toUiState(p: Progress) =
        TitleUiState(
            canResume = p.current != null,
            stars = Campaign.totalStars(p),
            version = config.version,
        )
}
