package dev.kevin.kevawale.presentation.game

import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.MovePreview
import dev.kevin.kevawale.domain.model.MoveResult
import dev.kevin.kevawale.domain.model.NextReward
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Rank
import dev.kevin.kevawale.domain.model.StarGoal
import dev.kevin.kevawale.domain.result.DefeatNote
import dev.kevin.kevawale.domain.result.Feat
import dev.kevin.kevawale.domain.result.VictoryTitle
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

    /** L'ami en ligne, sur son propre téléphone. */
    data class Friend(
        val name: String,
        val presence: FriendPresence = FriendPresence.ONLINE,
    ) : PlayerLabel
}

/** Où en est l'ami en ligne, vu de ce téléphone. */
enum class FriendPresence {
    ONLINE,

    /** Hors ligne pour l'instant (son réseau ou le nôtre) : la partie reprendra à son retour. */
    AWAY,

    /** Il a quitté le salon : la partie ne peut plus continuer. */
    LEFT,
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
    /** Leçon de la première partie : seule cette case reste éclairée, les autres sont éteintes. */
    val spotlight: Int? = null,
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

    /** Toucher sans effet expliqué : case adverse, case vide, tour de l'adversaire, case hors leçon. */
    data object NotYourPit : ToastMessage

    data object EmptyPit : ToastMessage

    data object NotYourTurn : ToastMessage

    data object FollowCoach : ToastMessage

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
    /** Victoire contre l'ordinateur : titre variable et exploit nommé. */
    val praise: PraiseUiState? = null,
    /** Défaite : ce qui a manqué, en une phrase. */
    val defeat: DefeatNote? = null,
    /** Prochaine récompense, visible au moment de la victoire. */
    val reward: NextReward? = null,
    /** Rang que cette victoire vient de faire gagner. */
    val promotedTo: Rank? = null,
)

data class PraiseUiState(
    val title: VictoryTitle,
    val feat: Feat,
)

/** Ce que dit le bandeau de la première partie. */
enum class CoachLine {
    SOW,
    CAPTURE,
    GOAL,

    /** L'adversaire joue : on regarde. */
    WATCH,

    /** Leçons finies : le bandeau suit le grenier du joueur vers les 25 graines. */
    PROGRESS,
}

/** Bandeau de la première partie : ce qu'il faut faire maintenant, et la case éclairée s'il y en a une. */
data class CoachUiState(
    val line: CoachLine,
    val pit: Int? = null,
    val gain: Int = 0,
    /** Graines déjà au grenier du joueur (ligne PROGRESS). */
    val score: Int = 0,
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
    val coach: CoachUiState? = null,
    /** Partie en ligne : où en est l'ami (présent, revanche demandée…). */
    val online: OnlineUiState? = null,
)

/** Ce que l'écran de jeu montre du salon pendant une partie en ligne. */
data class OnlineUiState(
    val opponentPresent: Boolean = true,
    val connected: Boolean = true,
    val opponentLeft: Boolean = false,
    val iWantRematch: Boolean = false,
    val opponentWantsRematch: Boolean = false,
) {
    /** L'ami ne peut pas jouer en ce moment (réseau coupé d'un côté ou de l'autre). */
    val isInterrupted: Boolean get() = !connected || !opponentPresent || opponentLeft
}

sealed interface GameEvent {
    data class PitTapped(
        val pit: Int,
    ) : GameEvent

    /** Toucher sur une case qu'on ne peut pas jouer : le jeu dit pourquoi. */
    data class BlockedPitTapped(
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
