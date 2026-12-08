package dev.kevin.kevawale.presentation.online

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.online.Role
import dev.kevin.kevawale.domain.online.RoomCode
import dev.kevin.kevawale.domain.online.WireCodec
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.domain.usecase.SetPlayerNameUseCase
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
import kotlinx.coroutines.launch

/** Ce que l'écran « À deux » utilise : progression (nom, partie en cours), salon, navigation. */
class TwoPlayersDeps(
    val observeProgress: ObserveProgressUseCase,
    val setPlayerName: SetPlayerNameUseCase,
    val room: OnlineRoom,
    val navigator: AppNavigator,
)

/**
 * « À deux » : une partie sur ce téléphone, ou chacun sur le sien grâce à un code de salon.
 * Dès que le salon annonce une partie, on passe à l'écran de jeu.
 */
class TwoPlayersViewModel(
    private val deps: TwoPlayersDeps,
) : ViewModel() {
    private val room get() = deps.room
    private val guard =
        GameStartGuard(
            hasSavedGame = { deps.observeProgress().value.current != null },
            start = { deps.navigator.replace(Route.Game(it)) },
        )
    private val local =
        MutableStateFlow(
            TwoPlayersUiState(onlineAvailable = room.available, name = deps.observeProgress().value.playerName),
        )

    /** Vrai une fois la partie en ligne lancée : le salon doit survivre à cet écran. */
    private var handedOver = false

    val state: StateFlow<TwoPlayersUiState> =
        combine(local, room.state, guard.pending) { s, r, pending -> s.withRoom(r).copy(isReplaceConfirmVisible = pending != null) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, local.value)

    init {
        viewModelScope.launch { room.state.collect(::onRoom) }
    }

    fun onEvent(event: TwoPlayersEvent) {
        when (event) {
            TwoPlayersEvent.LocalClicked -> guard.request(GameLaunch.Duo)
            TwoPlayersEvent.CreateClicked -> create()
            TwoPlayersEvent.JoinClicked -> if (room.available) local.update { it.copy(step = LobbyStep.JOINING) }
            is TwoPlayersEvent.NameChanged -> local.update { it.copy(name = event.name.take(WireCodec.MAX_NAME)) }
            is TwoPlayersEvent.CodeChanged -> codeChanged(event.code)
            TwoPlayersEvent.JoinConfirmed -> join()
            TwoPlayersEvent.CancelClicked -> cancel()
            TwoPlayersEvent.BackClicked ->
                if (local.value.step == LobbyStep.CHOOSE) {
                    // Le nom tapé est gardé même si on repart sans ouvrir de salon.
                    myName()
                    deps.navigator.back()
                } else {
                    cancel()
                }
            TwoPlayersEvent.ReplaceConfirmed -> guard.confirm()
            TwoPlayersEvent.ReplaceDismissed -> guard.dismiss()
        }
    }

    private fun myName(): String {
        val name = WireCodec.cleanName(local.value.name)
        deps.setPlayerName(name)
        return name.ifEmpty { DEFAULT_NAME }
    }

    private fun create() {
        if (!room.available) return
        local.update { it.copy(step = LobbyStep.HOSTING) }
        room.create(myName())
    }

    private fun codeChanged(input: String) {
        // On garde ce que le joueur tape (lisible), on ne retient que les caractères possibles d'un code.
        val kept = input.uppercase().filter { it in RoomCode.ALPHABET || it == ' ' }.take(MAX_CODE_INPUT)
        local.update { it.copy(codeInput = kept, canJoin = RoomCode.normalize(kept) != null) }
    }

    private fun join() {
        val code = RoomCode.normalize(local.value.codeInput) ?: return
        if (state.value.isBusy) return
        room.join(code, myName())
    }

    private fun cancel() {
        room.leave()
        local.update { it.copy(step = LobbyStep.CHOOSE) }
    }

    private fun onRoom(r: RoomState) {
        if (r.phase == RoomPhase.PLAYING && local.value.step != LobbyStep.CHOOSE && !handedOver) {
            handedOver = true
            deps.navigator.replace(Route.Game(GameLaunch.Online))
        }
    }

    override fun onCleared() {
        // Écran quitté sans partie lancée : on ferme le salon pour que l'ami ne l'attende pas.
        if (!handedOver && local.value.step != LobbyStep.CHOOSE) room.leave()
    }

    private fun TwoPlayersUiState.withRoom(r: RoomState): TwoPlayersUiState {
        if (step == LobbyStep.CHOOSE) return this
        val status =
            when {
                !r.connected -> LobbyStatus.OFFLINE
                else ->
                    when (r.phase) {
                        RoomPhase.IDLE -> LobbyStatus.NONE
                        RoomPhase.CONNECTING -> if (r.role == Role.GUEST) LobbyStatus.LOOKING else LobbyStatus.CONNECTING
                        RoomPhase.WAITING -> if (r.role == Role.GUEST) LobbyStatus.LOOKING else LobbyStatus.WAITING_FRIEND
                        RoomPhase.PLAYING -> LobbyStatus.NONE
                        RoomPhase.NOT_FOUND -> LobbyStatus.NOT_FOUND
                        RoomPhase.FAILED -> LobbyStatus.FAILED
                        RoomPhase.VERSION_MISMATCH -> LobbyStatus.VERSION_MISMATCH
                    }
            }
        return copy(roomCode = r.code?.takeIf { r.role == Role.HOST }?.let(RoomCode::spaced), status = status)
    }

    companion object {
        /** Nom envoyé à l'ami si le joueur n'en donne pas. */
        const val DEFAULT_NAME = "Joueur"
        private const val MAX_CODE_INPUT = 8
    }
}
