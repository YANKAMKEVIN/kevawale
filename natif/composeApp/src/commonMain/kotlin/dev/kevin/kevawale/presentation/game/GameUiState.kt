package dev.kevin.kevawale.presentation.game

import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.MovePreview
import dev.kevin.kevawale.domain.model.MoveResult
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.StarGoal
import dev.kevin.kevawale.presentation.board.SeedEvent
import dev.kevin.kevawale.presentation.board.Timing

/** Ce que dit la carte d'un joueur sous son nom. */
enum class PlayerStatus { YOUR_TURN, THINKING, WAITING }

/** Qui est assis de chaque côté ; l'écran en tire le nom et le sous-titre (textes traduisibles). */
sealed interface PlayerLabel {
    data object Me : PlayerLabel

    data object DuoSouth : PlayerLabel

    data object DuoNorth : PlayerLabel

    data class Master(
        val name: String,
        val title: String,
    ) : PlayerLabel

    data class Level(
        val name: String,
        val id: Int,
        val count: Int,
    ) : PlayerLabel
}

data class PlayerUiState(
    val label: PlayerLabel,
    val portrait: String?,
    val accent: Long,
    val isHuman: Boolean,
    val isActive: Boolean,
    val status: PlayerStatus,
)

data class BoardUiState(
    /** Position logique (après le dernier coup) : le plateau animé s'y recale toujours. */
    val position: GameState,
    val legal: Set<Int> = emptySet(),
    val previewEnabled: Boolean = true,
    /** Aperçu de chaque coup jouable (case d'arrivée, cases prises), montré à l'appui long. */
    val previews: Map<Int, MovePreview> = emptyMap(),
    val hint: Int? = null,
    val lastFrom: Int? = null,
    val lastLanding: Int? = null,
)

/** Un coup à animer ; l'écran répond par [GameEvent.AnimationFinished] avec le même identifiant. */
data class MoveAnimation(
    val id: Long,
    val result: MoveResult,
    val mover: Player,
    val timing: Timing,
)

sealed interface ToastMessage {
    /** `by` : camp qui capture (null : le joueur, en partie contre l'IA). */
    data class Capture(
        val by: PlayerLabel?,
        val gain: Int,
    ) : ToastMessage

    data object GrandSlam : ToastMessage

    data object Famine : ToastMessage

    data object Stalled : ToastMessage

    data object MustFeed : ToastMessage

    data class Lesson(
        val text: String,
    ) : ToastMessage
}

data class ToastUiState(
    val id: Long,
    val message: ToastMessage,
    val isInfo: Boolean,
)

enum class ResultKind { VICTORY, DEFEAT, DRAW, DUO_WIN }

data class StarUiState(
    val goal: StarGoal,
    val earned: Boolean,
    val isNew: Boolean,
)

data class OpponentUiState(
    val label: PlayerLabel,
    val portrait: String?,
    val accent: Long,
)

data class ResultUiState(
    val kind: ResultKind,
    val winner: PlayerLabel?,
    val scores: List<Int>,
    val names: List<PlayerLabel>,
    val reason: EndReason,
    val opponent: OpponentUiState?,
    val stars: List<StarUiState>?,
    val quote: String?,
    val unlockedPlace: String?,
    val hasNext: Boolean,
    val nextIsEnding: Boolean,
    /** Pluie de graines d'or. */
    val celebrate: Boolean,
)

data class GameUiState(
    val mode: MatchMode,
    val players: List<PlayerUiState>,
    val board: BoardUiState,
    val animation: MoveAnimation? = null,
    val canUndo: Boolean = false,
    val canHint: Boolean = false,
    val isBusy: Boolean = false,
    val toast: ToastUiState? = null,
    val isPaused: Boolean = false,
    val canResign: Boolean = false,
    val result: ResultUiState? = null,
    /** Mode rapide (parcours automatisés) : animations instantanées. */
    val fast: Boolean = false,
)

sealed interface GameEvent {
    data class PitTapped(
        val pit: Int,
    ) : GameEvent

    data class AnimationFinished(
        val id: Long,
    ) : GameEvent

    /** Un moment de l'animation (graine posée, capture…) : sons et vibrations. */
    data class BoardEffect(
        val effect: SeedEvent,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object MenuClicked : GameEvent

    data object BackPressed : GameEvent

    data object ResumeClicked : GameEvent

    data object RestartClicked : GameEvent

    data object ResignClicked : GameEvent

    data object QuitClicked : GameEvent

    data object NextClicked : GameEvent

    data object AgainClicked : GameEvent

    data object HomeClicked : GameEvent
}
