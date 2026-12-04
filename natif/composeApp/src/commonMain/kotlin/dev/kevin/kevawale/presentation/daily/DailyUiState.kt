package dev.kevin.kevawale.presentation.daily

import dev.kevin.kevawale.presentation.board.SeedEvent
import dev.kevin.kevawale.presentation.game.BoardUiState
import dev.kevin.kevawale.presentation.game.MoveAnimation

/** Où en est le coup du jour à l'écran. */
enum class DailyPhase {
    SEARCHING,
    WRONG,

    /** Case touchée qu'on ne peut pas jouer (adverse ou vide) : le jeu le dit. */
    BLOCKED,
    SOLVED,
}

data class DailyUiState(
    val number: Int,
    val board: BoardUiState,
    val animation: MoveAnimation? = null,
    val phase: DailyPhase = DailyPhase.SEARCHING,
    /** Graines que prenait le dernier coup tenté (phase WRONG). */
    val lastGain: Int = 0,
    /** Graines de la meilleure capture (annoncées une fois trouvée). */
    val best: Int = 0,
    val tries: Int = 0,
    val streak: Int = 0,
    /** Prochain palier de série, annoncé à l'avance. */
    val nextMilestone: Int? = null,
    /** Déjà trouvé plus tôt dans la journée : on montre la solution, rien à rejouer. */
    val alreadyDone: Boolean = false,
    val fast: Boolean = false,
)

sealed interface DailyEvent {
    data class PitTapped(
        val pit: Int,
    ) : DailyEvent

    data class AnimationFinished(
        val id: Long,
    ) : DailyEvent

    data class BoardEffect(
        val effect: SeedEvent,
    ) : DailyEvent

    data object BackClicked : DailyEvent
}
