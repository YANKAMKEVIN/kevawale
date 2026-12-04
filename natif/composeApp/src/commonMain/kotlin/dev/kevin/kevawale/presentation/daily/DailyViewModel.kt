package dev.kevin.kevawale.presentation.daily

import androidx.lifecycle.ViewModel
import dev.kevin.kevawale.domain.model.DailyPuzzle
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kevawale.domain.usecase.AttemptDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.DailyStatus
import dev.kevin.kevawale.domain.usecase.GetDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.GetDailyStatusUseCase
import dev.kevin.kevawale.domain.usecase.ObserveEngagementUseCase
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.board.Timing
import dev.kevin.kevawale.presentation.feedback.GameFeedback
import dev.kevin.kevawale.presentation.game.BoardUiState
import dev.kevin.kevawale.presentation.game.MoveAnimation
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Cas d'usage du coup du jour, regroupés pour l'injection. */
class DailyDeps(
    val getPuzzle: GetDailyPuzzleUseCase,
    val attempt: AttemptDailyPuzzleUseCase,
    val observeEngagement: ObserveEngagementUseCase,
    val status: GetDailyStatusUseCase,
)

/**
 * Le coup du jour : une position, la même pour tous, où Sud doit trouver la plus grosse capture.
 * Un mauvais coup n'est pas joué : le jeu dit ce qu'il prenait et laisse chercher encore.
 * Le bon coup se sème sous les yeux du joueur et prolonge sa série.
 */
class DailyViewModel(
    private val deps: DailyDeps,
    private val navigator: AppNavigator,
    private val feedback: GameFeedback,
    private val config: AppConfig,
) : ViewModel() {
    private val puzzle: DailyPuzzle = deps.getPuzzle()
    private var nextId = 1L

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<DailyUiState> = _state.asStateFlow()

    fun onEvent(event: DailyEvent) {
        when (event) {
            is DailyEvent.PitTapped -> attempt(event.pit)
            is DailyEvent.AnimationFinished -> _state.update { if (it.animation?.id == event.id) it.copy(animation = null) else it }
            is DailyEvent.BoardEffect -> feedback.board(event.effect)
            DailyEvent.BackClicked -> navigator.back()
        }
    }

    private fun status(): DailyStatus = deps.status(deps.observeEngagement().value)

    private fun initialState(): DailyUiState {
        val s = status()
        val board =
            if (s.doneToday) {
                BoardUiState(puzzle.state, previewEnabled = false, hint = puzzle.solution)
            } else {
                BoardUiState(puzzle.state, legal = Awale.legalMoves(puzzle.state).toSet(), previewEnabled = false)
            }
        return DailyUiState(
            number = puzzle.number,
            board = board,
            phase = if (s.doneToday) DailyPhase.SOLVED else DailyPhase.SEARCHING,
            best = puzzle.gain,
            tries = s.tries,
            streak = s.streak,
            nextMilestone = s.nextMilestone,
            alreadyDone = s.doneToday,
            fast = config.fast,
        )
    }

    private fun attempt(pit: Int) {
        val now = _state.value
        if (now.phase == DailyPhase.SOLVED) return
        if (pit !in now.board.legal) {
            feedback.ui()
            _state.update { it.copy(phase = DailyPhase.BLOCKED) }
            return
        }
        val verdict = deps.attempt(puzzle, pit)
        val s = status()
        if (!verdict.correct) {
            feedback.ui()
            _state.update { it.copy(phase = DailyPhase.WRONG, lastGain = verdict.gain, tries = s.tries) }
            return
        }
        feedback.pick()
        val result = Awale.play(puzzle.state, pit)
        val animation = MoveAnimation(nextId++, result, Player.SOUTH, if (config.fast) Timing.INSTANT else Timing.NORMAL)
        _state.update {
            it.copy(
                board = BoardUiState(result.state, previewEnabled = false, lastFrom = pit, lastLanding = result.path.lastOrNull()),
                animation = if (config.fast) null else animation,
                phase = DailyPhase.SOLVED,
                tries = s.tries,
                streak = s.streak,
                nextMilestone = s.nextMilestone,
            )
        }
        feedback.star(0)
    }
}
