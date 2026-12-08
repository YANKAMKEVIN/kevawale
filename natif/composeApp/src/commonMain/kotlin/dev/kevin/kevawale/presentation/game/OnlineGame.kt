package dev.kevin.kevawale.presentation.game

import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.presentation.online.OnlineRoom
import dev.kevin.kevawale.presentation.online.RoomState

/** Ce que la partie à l'écran doit faire après un changement du salon. */
sealed interface OnlineCue {
    data object None : OnlineCue

    /** Le salon et l'écran ne racontent plus la même partie (nouvelle partie, remise à niveau) : on repart du salon. */
    data object Reload : OnlineCue

    data object OpponentResigned : OnlineCue

    data class OpponentMove(
        val pit: Int,
    ) : OnlineCue
}

/**
 * Le lien entre l'écran de jeu et le salon : la partie de départ, l'étiquette de l'ami,
 * et ce qu'il faut faire quand le salon change. Ne lance rien : le ViewModel décide quand.
 */
class OnlineGame(
    val room: OnlineRoom,
) {
    /** Numéro de la partie que montre cet écran. */
    val game: Int = room.state.value.game

    /** La partie telle que le salon la connaît (coups déjà joués compris, après une reconnexion). */
    fun startMatch(): Match {
        val s = room.state.value
        var m = Match.start(MatchMode.ONLINE, s.starter)
        for (pit in s.moves) {
            if (!m.canPlay(pit)) break
            m = m.apply(pit)
        }
        return m
    }

    fun opponent(): Side =
        Side(
            PlayerLabel.Friend(
                room.state.value.opponentName
                    .orEmpty(),
            ),
            null,
            GameViewModel.INDIGO,
            null,
            remote = true,
        )

    /** L'ami tel que sa carte le montre : en ligne, hors ligne, ou parti pour de bon. */
    fun presence(s: RoomState = room.state.value): FriendPresence =
        when {
            s.opponentLeft -> FriendPresence.LEFT
            !s.connected || !s.opponentPresent -> FriendPresence.AWAY
            else -> FriendPresence.ONLINE
        }

    /** L'ami a quitté le salon : plus personne pour répondre, on ne joue plus. */
    val abandoned: Boolean get() = room.state.value.opponentLeft

    fun ui(s: RoomState): OnlineUiState =
        OnlineUiState(
            opponentPresent = s.opponentPresent,
            connected = s.connected,
            opponentLeft = s.opponentLeft,
            iWantRematch = s.iWantRematch,
            opponentWantsRematch = s.opponentWantsRematch,
        )

    fun cue(
        s: RoomState,
        match: Match,
    ): OnlineCue {
        val shown = match.moves
        return when {
            s.game != game || s.moves.size < shown.size || s.moves.take(shown.size) != shown -> OnlineCue.Reload
            s.moves.size > shown.size ->
                if (match.outcome == null &&
                    match.state.turn == Player.NORTH
                ) {
                    OnlineCue.OpponentMove(s.moves[shown.size])
                } else {
                    OnlineCue.Reload
                }
            s.opponentResigned && match.outcome == null -> OnlineCue.OpponentResigned
            else -> OnlineCue.None
        }
    }
}
