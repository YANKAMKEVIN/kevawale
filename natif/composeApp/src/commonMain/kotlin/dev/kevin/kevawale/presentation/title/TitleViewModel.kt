package dev.kevin.kevawale.presentation.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.engagement.Ranks
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.usecase.GetDailyStatusUseCase
import dev.kevin.kevawale.domain.usecase.ObserveEngagementUseCase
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

/** Ce que l'accueil observe : progression, suivi (série, rang) et état du coup du jour. */
class TitleDeps(
    val observeProgress: ObserveProgressUseCase,
    val observeEngagement: ObserveEngagementUseCase,
    val dailyStatus: GetDailyStatusUseCase,
)

class TitleViewModel(
    private val deps: TitleDeps,
    private val navigator: AppNavigator,
    private val config: AppConfig,
) : ViewModel() {
    private val guard =
        GameStartGuard(
            hasSavedGame = { deps.observeProgress().value.current != null },
            start = { navigator.open(Route.Game(it)) },
        )

    val state: StateFlow<TitleUiState> =
        combine(deps.observeProgress(), deps.observeEngagement(), guard.pending, ::toUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                toUiState(deps.observeProgress().value, deps.observeEngagement().value, null),
            )

    fun onEvent(event: TitleEvent) {
        when (event) {
            TitleEvent.PlayClicked -> play(state.value.primary)
            TitleEvent.ResumeClicked -> navigator.open(Route.Game(GameLaunch.Resume))
            TitleEvent.CampaignClicked -> navigator.open(Route.Campaign)
            TitleEvent.QuickClicked -> navigator.open(Route.Quick)
            TitleEvent.DuoClicked -> guard.request(GameLaunch.Duo)
            TitleEvent.DailyClicked -> navigator.open(Route.Daily)
            TitleEvent.RulesClicked -> navigator.open(Route.Rules)
            TitleEvent.SettingsClicked -> navigator.open(Route.Settings)
            TitleEvent.ReplaceConfirmed -> guard.confirm()
            TitleEvent.ReplaceDismissed -> guard.dismiss()
        }
    }

    private fun play(action: PrimaryAction) {
        when (action) {
            PrimaryAction.FirstGame -> navigator.open(Route.Game(GameLaunch.FirstGame))
            PrimaryAction.Resume -> navigator.open(Route.Game(GameLaunch.Resume))
            is PrimaryAction.Challenge -> navigator.open(Route.MasterIntro(action.masterId))
            PrimaryAction.Campaign -> navigator.open(Route.Campaign)
        }
    }

    private fun primaryFor(p: Progress): PrimaryAction {
        val next = Campaign.nextChallenge(p)
        return when {
            p.current != null -> PrimaryAction.Resume
            Campaign.isNewcomer(p) -> PrimaryAction.FirstGame
            next != null -> PrimaryAction.Challenge(next.id, next.name)
            else -> PrimaryAction.Campaign
        }
    }

    private fun toUiState(
        p: Progress,
        e: Engagement,
        pending: GameLaunch?,
    ): TitleUiState {
        val daily = deps.dailyStatus(e)
        return TitleUiState(
            primary = primaryFor(p),
            canResume = p.current != null,
            stars = Campaign.totalStars(p),
            version = config.version,
            isReplaceConfirmVisible = pending != null,
            daily = DailyUiSummary(daily.number, daily.streak, daily.doneToday, daily.nextMilestone),
            rank = Ranks.of(e.victories),
        )
    }
}
