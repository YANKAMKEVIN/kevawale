package dev.kevin.kevawale.presentation.campaign

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.GameStartGuard
import dev.kevin.kevawale.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MasterIntroViewModel(
    private val masterId: String,
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val master = requireNotNull(Masters.byId(masterId)) { "Maître inconnu : $masterId" }

    private val guard =
        GameStartGuard(
            hasSavedGame = { observeProgress().value.current != null },
            start = { navigator.replace(Route.Game(it)) },
        )

    val state: StateFlow<MasterIntroUiState> =
        combine(observeProgress(), guard.pending, ::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value, null))

    fun onEvent(event: MasterIntroEvent) {
        when (event) {
            MasterIntroEvent.ChallengeClicked -> guard.request(GameLaunch.Campaign(masterId))
            MasterIntroEvent.BackClicked -> navigator.back()
            MasterIntroEvent.ReplaceConfirmed -> guard.confirm()
            MasterIntroEvent.ReplaceDismissed -> guard.dismiss()
        }
    }

    private fun toUiState(
        p: Progress,
        pending: GameLaunch?,
    ) = MasterIntroUiState(
        id = master.id,
        index = master.index,
        name = master.name,
        title = master.title,
        place = master.place,
        portrait = master.portrait,
        accent = master.accent,
        intro = master.intro,
        lesson = master.lesson,
        goals = master.stars,
        stars = (p.campaign[master.id] ?: MasterRecord()).stars,
        youStart = master.starter == Player.SOUTH,
        isReplaceConfirmVisible = pending != null,
    )
}
