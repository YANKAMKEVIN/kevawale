package dev.kevin.kevawale.presentation.quick

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.Tally
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.game.GameViewModel
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.GameStartGuard
import dev.kevin.kevawale.presentation.navigation.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.random.Random

class QuickSetupViewModel(
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val _state = MutableStateFlow(QuickSetupUiState(levels = levels(observeProgress().value)))
    private val guard =
        GameStartGuard(
            hasSavedGame = { observeProgress().value.current != null },
            start = { navigator.replace(Route.Game(it)) },
        )

    val state: StateFlow<QuickSetupUiState> =
        combine(_state, guard.pending) { s, pending -> s.copy(isReplaceConfirmVisible = pending != null) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, _state.value)

    fun onEvent(event: QuickSetupEvent) {
        when (event) {
            is QuickSetupEvent.LevelSelected ->
                if (AiLevels.ALL.any { it.id == event.id }) {
                    _state.update {
                        it.copy(
                            selectedLevel = event.id,
                        )
                    }
                }
            is QuickSetupEvent.StarterSelected -> _state.update { it.copy(starter = event.choice) }
            QuickSetupEvent.PlayClicked -> {
                val s = _state.value
                val starter =
                    when (s.starter) {
                        StarterChoice.ME -> Player.SOUTH
                        StarterChoice.OPPONENT -> Player.NORTH
                        StarterChoice.RANDOM -> GameViewModel.randomStarter(random)
                    }
                guard.request(GameLaunch.Quick(s.selectedLevel, starter))
            }
            QuickSetupEvent.BackClicked -> navigator.back()
            QuickSetupEvent.ReplaceConfirmed -> guard.confirm()
            QuickSetupEvent.ReplaceDismissed -> guard.dismiss()
        }
    }

    private fun levels(p: Progress): List<LevelCardUiState> =
        AiLevels.ALL.map { l ->
            val t = p.quick[l.id.toString()] ?: Tally()
            LevelCardUiState(l.id, l.name, l.blurb, t.wins, t.losses, t.draws)
        }
}
