package dev.kevin.kevawale.presentation.online

/** Où en est l'écran « À deux ». */
enum class LobbyStep {
    /** Choix : sur ce téléphone, créer un salon, rejoindre un salon. */
    CHOOSE,

    /** Salon créé : on montre le code et on attend l'ami. */
    HOSTING,

    /** Saisie du code d'un ami, puis recherche du salon. */
    JOINING,
}

/** Ce que dit l'écran sous le code (ou sous la saisie). */
enum class LobbyStatus { NONE, CONNECTING, WAITING_FRIEND, LOOKING, NOT_FOUND, FAILED, VERSION_MISMATCH, OFFLINE }

data class TwoPlayersUiState(
    val step: LobbyStep = LobbyStep.CHOOSE,
    /** Cette version de l'appli sait jouer en ligne. */
    val onlineAvailable: Boolean = false,
    val name: String = "",
    val codeInput: String = "",
    /** Le code saisi a la bonne forme : on peut chercher le salon. */
    val canJoin: Boolean = false,
    /** Code du salon créé, espacé pour être lu à voix haute (« KQ7 4M »). */
    val roomCode: String? = null,
    val status: LobbyStatus = LobbyStatus.NONE,
    /** Une partie sur ce téléphone effacerait celle en cours : on demande confirmation. */
    val isReplaceConfirmVisible: Boolean = false,
) {
    /** Une recherche ou une ouverture est en cours : on ne relance pas. */
    val isBusy: Boolean get() = status == LobbyStatus.CONNECTING || status == LobbyStatus.LOOKING
}

sealed interface TwoPlayersEvent {
    data object LocalClicked : TwoPlayersEvent

    data object CreateClicked : TwoPlayersEvent

    data object JoinClicked : TwoPlayersEvent

    data class NameChanged(
        val name: String,
    ) : TwoPlayersEvent

    data class CodeChanged(
        val code: String,
    ) : TwoPlayersEvent

    data object JoinConfirmed : TwoPlayersEvent

    /** Annule le salon ouvert ou la saisie, et revient au choix. */
    data object CancelClicked : TwoPlayersEvent

    data object BackClicked : TwoPlayersEvent

    data object ReplaceConfirmed : TwoPlayersEvent

    data object ReplaceDismissed : TwoPlayersEvent
}
