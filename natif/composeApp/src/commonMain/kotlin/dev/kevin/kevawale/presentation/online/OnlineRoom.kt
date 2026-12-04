package dev.kevin.kevawale.presentation.online

import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.online.OnlineEvent
import dev.kevin.kevawale.domain.online.OnlineSession
import dev.kevin.kevawale.domain.online.OnlineStep
import dev.kevin.kevawale.domain.online.Role
import dev.kevin.kevawale.domain.online.RoomLink
import dev.kevin.kevawale.domain.online.RoomSignal
import dev.kevin.kevawale.domain.online.RoomTransport
import dev.kevin.kevawale.domain.online.WireCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Où en est le salon, vu de ce téléphone. */
enum class RoomPhase {
    /** Aucun salon ouvert. */
    IDLE,

    /** Ouverture du salon en cours. */
    CONNECTING,

    /** Salon ouvert, on attend l'ami (hôte) ou la première partie (invité). */
    WAITING,

    /** Une partie est en cours ou vient de finir. */
    PLAYING,

    /** Personne n'a ouvert ce salon. */
    NOT_FOUND,

    /** Le service ne répond pas. */
    FAILED,

    /** L'ami n'a pas la même version du jeu. */
    VERSION_MISMATCH,
}

/** Ce que les écrans montrent du salon. Les cases sont celles de ce téléphone (on y joue toujours au Sud). */
data class RoomState(
    val phase: RoomPhase = RoomPhase.IDLE,
    val role: Role? = null,
    val code: String? = null,
    val opponentName: String? = null,
    /** L'ami est dans le salon en ce moment. */
    val opponentPresent: Boolean = false,
    /** L'ami a quitté le salon pour de bon. */
    val opponentLeft: Boolean = false,
    /** Ce téléphone est relié au service. */
    val connected: Boolean = true,
    val game: Int = 0,
    val starter: Player = Player.SOUTH,
    val moves: List<Int> = emptyList(),
    val opponentResigned: Boolean = false,
    val iWantRematch: Boolean = false,
    val opponentWantsRematch: Boolean = false,
)

/**
 * Le salon de l'appli : relie [OnlineSession] (les règles du salon) à un [RoomTransport] (le réseau).
 * Vit aussi longtemps que l'appli, pour qu'une partie survive au passage de l'accueil à l'écran de jeu.
 * Tout se passe sur [scope] (le fil principal dans l'appli) : pas de verrou à prendre.
 */
class OnlineRoom(
    private val transport: RoomTransport,
    private val scope: CoroutineScope,
    private val random: Random = Random.Default,
    private val joinTimeoutMs: Long = JOIN_TIMEOUT_MS,
) {
    private var session: OnlineSession? = null
    private var link: RoomLink? = null
    private var listener: Job? = null
    private var timeout: Job? = null

    private val _state = MutableStateFlow(RoomState())
    val state: StateFlow<RoomState> = _state.asStateFlow()

    /** Vrai si cette version de l'appli sait jouer en ligne. */
    val available: Boolean get() = transport.available

    /** Ouvre un salon : on en est l'hôte, l'ami le rejoint avec le code affiché. */
    fun create(name: String) = open(OnlineSession.host(name, random))

    /** Rejoint le salon d'un ami. Le code doit déjà être normalisé ([dev.kevin.kevawale.domain.online.RoomCode.normalize]). */
    fun join(
        code: String,
        name: String,
    ) = open(OnlineSession.guest(code, name))

    /** Joue la case [localPit] de cet écran ; faux si le salon la refuse (pas son tour, partie finie…). */
    fun play(localPit: Int): Boolean {
        val step = session?.play(localPit) ?: return false
        apply(step)
        return true
    }

    fun resign() {
        session?.resign()?.let(::apply)
    }

    fun askRematch() {
        session?.askRematch()?.let(::apply)
    }

    /** Quitte le salon et prévient l'ami. */
    fun leave() {
        val s = session ?: return reset()
        apply(s.leave())
        reset()
    }

    private fun open(s: OnlineSession) {
        reset()
        session = s
        _state.value = RoomState(phase = RoomPhase.CONNECTING, role = s.role, code = s.code)
        listener =
            scope.launch {
                val l =
                    runCatching { transport.open(s.code) }.getOrElse {
                        _state.update { it.copy(phase = RoomPhase.FAILED) }
                        return@launch
                    }
                link = l
                _state.update { it.copy(phase = RoomPhase.WAITING) }
                apply(s.join())
                if (s.role == Role.GUEST) watchForHost()
                l.signals.collect(::onSignal)
            }
    }

    /** L'invité qui n'entend aucun hôte dans le délai conclut que le salon n'existe pas. */
    private fun watchForHost() {
        timeout =
            scope.launch {
                delay(joinTimeoutMs)
                if (_state.value.phase == RoomPhase.WAITING && !_state.value.opponentPresent) {
                    _state.update { it.copy(phase = RoomPhase.NOT_FOUND) }
                    close()
                }
            }
    }

    private fun onSignal(signal: RoomSignal) {
        val s = session ?: return
        when (signal) {
            is RoomSignal.Message -> apply(s.receive(signal.text))
            RoomSignal.PeerPresent -> {
                _state.update { it.copy(opponentPresent = true, opponentLeft = false) }
                apply(s.join())
            }
            RoomSignal.PeerAbsent -> _state.update { it.copy(opponentPresent = false) }
            RoomSignal.Offline -> _state.update { it.copy(connected = false) }
            RoomSignal.Online -> {
                _state.update { it.copy(connected = true) }
                apply(s.join())
            }
        }
    }

    private fun apply(step: OnlineStep) {
        session = step.session
        val l = link
        if (l != null && step.send.isNotEmpty()) {
            val texts = step.send.map(WireCodec::encode)
            scope.launch { texts.forEach { runCatching { l.send(it) } } }
        }
        step.events.forEach(::onEvent)
        publish(step.session)
    }

    private fun onEvent(e: OnlineEvent) {
        when (e) {
            is OnlineEvent.OpponentArrived -> {
                timeout?.cancel()
                _state.update { it.copy(opponentPresent = true) }
            }
            OnlineEvent.OpponentLeft -> _state.update { it.copy(opponentPresent = false, opponentLeft = true) }
            OnlineEvent.VersionMismatch -> _state.update { it.copy(phase = RoomPhase.VERSION_MISMATCH) }
            is OnlineEvent.GameReady -> timeout?.cancel()
            is OnlineEvent.OpponentMoved, OnlineEvent.OpponentResigned, OnlineEvent.OpponentWantsRematch -> Unit
        }
    }

    private fun publish(s: OnlineSession) {
        val other = s.role.other
        _state.update {
            it.copy(
                phase =
                    when {
                        it.phase == RoomPhase.VERSION_MISMATCH || it.phase == RoomPhase.NOT_FOUND -> it.phase
                        s.started -> RoomPhase.PLAYING
                        else -> it.phase
                    },
                opponentName = s.opponentName,
                game = s.game,
                starter = s.localStarter(),
                moves = s.moves.map(s::local),
                opponentResigned = s.resigned == other,
                iWantRematch = s.role in s.rematch,
                opponentWantsRematch = other in s.rematch,
            )
        }
    }

    private fun close() {
        timeout?.cancel()
        val l = link
        link = null
        listener?.cancel()
        listener = null
        if (l != null) scope.launch { runCatching { l.close() } }
    }

    private fun reset() {
        close()
        session = null
        _state.value = RoomState()
    }

    companion object {
        const val JOIN_TIMEOUT_MS = 8_000L
    }
}
