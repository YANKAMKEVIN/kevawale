package dev.kevin.kevawale.domain.online

import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import kotlin.random.Random

/** Ce qui arrive dans le salon, du point de vue de ce téléphone (cases déjà retournées pour son écran). */
sealed interface OnlineEvent {
    data class OpponentArrived(
        val name: String,
    ) : OnlineEvent

    /** Une partie commence (ou recommence après une reconnexion) : on repart de ces coups-là. */
    data class GameReady(
        val game: Int,
        val starter: Player,
        val moves: List<Int>,
    ) : OnlineEvent

    data class OpponentMoved(
        val pit: Int,
    ) : OnlineEvent

    data object OpponentResigned : OnlineEvent

    data object OpponentWantsRematch : OnlineEvent

    data object OpponentLeft : OnlineEvent

    /** L'autre téléphone n'a pas la même version du jeu. */
    data object VersionMismatch : OnlineEvent
}

/** Résultat d'une étape : le nouvel état, les messages à envoyer, ce qu'il faut montrer. */
data class OnlineStep(
    val session: OnlineSession,
    val send: List<Wire> = emptyList(),
    val events: List<OnlineEvent> = emptyList(),
)

/**
 * Un salon à deux, sans interface ni réseau : on lui donne ce qui arrive, il dit quoi envoyer et quoi montrer.
 *
 * - Les coups circulent vus de l'hôte ; ce téléphone joue toujours au Sud sur son propre écran.
 * - Chaque coup porte son numéro : un doublon est ignoré, un trou ou un coup impossible déclenche une remise à niveau.
 * - En cas de désaccord, l'hôte fait foi ; l'invité qui avait un coup d'avance le renvoie simplement.
 */
data class OnlineSession(
    val role: Role,
    val code: String,
    val myName: String,
    val opponentName: String? = null,
    val game: Int = 0,
    val hostStarts: Boolean = true,
    /** Coups de la partie en cours, vus de l'hôte. Vide tant qu'aucune partie n'a commencé. */
    val moves: List<Int> = emptyList(),
    val started: Boolean = false,
    val resigned: Role? = null,
    val rematch: Set<Role> = emptySet(),
) {
    /** La partie vue de l'hôte, rejouée depuis ses coups (Sud = hôte). */
    private fun hostMatch(
        starts: Boolean = hostStarts,
        list: List<Int> = moves,
    ): Match? {
        var m = Match.start(MatchMode.DUO, if (starts) Player.SOUTH else Player.NORTH)
        for (pit in list) {
            if (!m.canPlay(pit)) return null
            m = m.apply(pit)
        }
        return m
    }

    private val mySide: Player get() = if (role == Role.HOST) Player.SOUTH else Player.NORTH

    /** Case vue de l'hôte → case sur l'écran de ce téléphone (et inversement : l'opération est sa propre inverse). */
    fun local(pit: Int): Int = if (role == Role.HOST) pit else (pit + Awale.PITS_PER_SIDE) % Awale.PITS

    fun localStarter(): Player = if (hostStarts == (role == Role.HOST)) Player.SOUTH else Player.NORTH

    val isOver: Boolean get() = resigned != null || hostMatch()?.outcome != null

    /** Arrivée dans le salon, ou retour après une coupure : on se présente. */
    fun join(): OnlineStep = OnlineStep(this, listOf(Wire.Hello(role, myName)))

    /** Ce téléphone joue la case [localPit] de son écran. Refusé (null) si ce n'est pas un coup possible ici et maintenant. */
    fun play(localPit: Int): OnlineStep? {
        val m = hostMatch() ?: return null
        val pit = local(localPit)
        if (!started || resigned != null || m.state.turn != mySide || !m.canPlay(pit)) return null
        val next = copy(moves = moves + pit)
        return OnlineStep(next, listOf(Wire.Move(game, moves.size, pit)))
    }

    fun resign(): OnlineStep? {
        if (!started || isOver) return null
        return OnlineStep(copy(resigned = role), listOf(Wire.Resign(game, role)))
    }

    /** Rejouer : la nouvelle partie commence dès que les deux le veulent ; celui qui n'a pas commencé commence. */
    fun askRematch(): OnlineStep? {
        if (!isOver || role in rematch) return null
        val asked = copy(rematch = rematch + role)
        val step = OnlineStep(asked, listOf(Wire.Rematch(game, role)))
        return if (asked.rematch.size == 2) asked.nextGame(step.send) else step
    }

    fun leave(): OnlineStep = OnlineStep(this, listOf(Wire.Bye(role)))

    /** L'adversaire a quitté le salon sans prévenir (réseau coupé, appli fermée). */
    fun opponentGone(): OnlineStep = OnlineStep(this, events = listOf(OnlineEvent.OpponentLeft))

    fun receive(text: String): OnlineStep =
        when (val d = WireCodec.decode(text)) {
            is WireCodec.Decoded.Ok -> receive(d.wire)
            is WireCodec.Decoded.OtherVersion -> OnlineStep(this, events = listOf(OnlineEvent.VersionMismatch))
            WireCodec.Decoded.Garbled -> OnlineStep(this)
        }

    fun receive(w: Wire): OnlineStep =
        when (w) {
            is Wire.Hello -> if (w.role == role) OnlineStep(this) else hello(w)
            is Wire.Sync -> if (role == Role.HOST) syncFromGuest(w) else syncFromHost(w)
            is Wire.Move -> move(w)
            is Wire.Resign ->
                if (w.game == game && w.role != role && started && !isOver) {
                    OnlineStep(copy(resigned = w.role), events = listOf(OnlineEvent.OpponentResigned))
                } else {
                    OnlineStep(this)
                }
            is Wire.Rematch -> rematch(w)
            is Wire.Bye -> if (w.role != role) OnlineStep(this, events = listOf(OnlineEvent.OpponentLeft)) else OnlineStep(this)
        }

    private fun hello(w: Wire.Hello): OnlineStep {
        val arrived = if (opponentName == null) listOf(OnlineEvent.OpponentArrived(w.name)) else emptyList()
        val named = copy(opponentName = w.name)
        if (role == Role.GUEST) return OnlineStep(named, events = arrived)
        // L'hôte lance la partie à la première arrivée, puis renvoie l'état à chaque retour de l'invité.
        val ready = if (started) named else named.copy(started = true, hostStarts = hostStarts)
        return OnlineStep(ready, listOf(ready.sync()), arrived + ready.ready())
    }

    private fun sync(): Wire.Sync = Wire.Sync(game, hostStarts, moves, resigned)

    private fun ready(): OnlineEvent.GameReady = OnlineEvent.GameReady(game, localStarter(), moves.map(::local))

    /** L'invité adopte l'état de l'hôte, sauf s'il avait joué un coup que l'hôte n'a pas encore reçu. */
    private fun syncFromHost(w: Wire.Sync): OnlineStep {
        if (hostMatch(w.hostStarts, w.moves) == null) return OnlineStep(this)
        val sameGame = started && w.game == game && w.hostStarts == hostStarts
        if (sameGame && moves.size > w.moves.size && moves.take(w.moves.size) == w.moves) {
            val missing = moves.drop(w.moves.size).mapIndexed { i, pit -> Wire.Move(game, w.moves.size + i, pit) }
            return OnlineStep(this, missing)
        }
        if (sameGame && moves == w.moves && resigned == w.resigned) return OnlineStep(this)
        val adopted =
            copy(game = w.game, hostStarts = w.hostStarts, moves = w.moves, resigned = w.resigned, started = true, rematch = emptySet())
        return OnlineStep(adopted, events = listOf(adopted.ready()))
    }

    /** L'hôte ne reçoit un état complet de l'invité que si celui-ci est perdu : il renvoie le sien, qui fait foi. */
    private fun syncFromGuest(w: Wire.Sync): OnlineStep = if (started && w != sync()) OnlineStep(this, listOf(sync())) else OnlineStep(this)

    private fun move(w: Wire.Move): OnlineStep {
        if (!started || w.game != game) return resync()
        if (w.ply < moves.size) return OnlineStep(this) // déjà reçu
        if (w.ply > moves.size || !expects(w.pit)) return resync()
        return OnlineStep(copy(moves = moves + w.pit), events = listOf(OnlineEvent.OpponentMoved(local(w.pit))))
    }

    /** Le coup de l'adversaire est-il possible maintenant ? */
    private fun expects(pit: Int): Boolean {
        val m = hostMatch() ?: return false
        return resigned == null && m.outcome == null && m.state.turn != mySide && m.canPlay(pit)
    }

    /** Quelque chose ne colle pas : l'hôte renvoie son état ; l'invité renvoie le sien, ce qui fait répondre l'hôte. */
    private fun resync(): OnlineStep =
        OnlineStep(
            this,
            listOf(
                if (role ==
                    Role.HOST
                ) {
                    sync()
                } else {
                    Wire.Sync(game, hostStarts, moves, resigned)
                },
            ),
        )

    private fun rematch(w: Wire.Rematch): OnlineStep {
        if (w.game != game || w.role == role || !isOver || w.role in rematch) return OnlineStep(this)
        val asked = copy(rematch = rematch + w.role)
        return if (asked.rematch.size ==
            2
        ) {
            asked.nextGame(emptyList())
        } else {
            OnlineStep(asked, events = listOf(OnlineEvent.OpponentWantsRematch))
        }
    }

    private fun nextGame(alreadySent: List<Wire>): OnlineStep {
        val next =
            copy(game = game + 1, hostStarts = !hostStarts, moves = emptyList(), resigned = null, rematch = emptySet(), started = true)
        val announce = if (role == Role.HOST) listOf(next.sync()) else emptyList()
        return OnlineStep(next, alreadySent + announce, listOf(next.ready()))
    }

    companion object {
        /** Ouvre un salon : on en est l'hôte. Qui commence la première partie est tiré au sort. */
        fun host(
            name: String,
            random: Random = Random.Default,
            code: String = RoomCode.generate(random),
        ): OnlineSession = OnlineSession(Role.HOST, code, name, hostStarts = random.nextBoolean())

        fun guest(
            code: String,
            name: String,
        ): OnlineSession = OnlineSession(Role.GUEST, code, name)
    }
}
