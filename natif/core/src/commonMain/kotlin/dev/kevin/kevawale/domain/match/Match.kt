package dev.kevin.kevawale.domain.match

import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.MoveResult
import dev.kevin.kevawale.domain.model.Outcome
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.SavedMatch
import dev.kevin.kevawale.domain.rules.Awale

/**
 * Une partie : état courant, historique (retour arrière, sauvegarde) et drapeaux d'assistance.
 * Ne connaît ni l'affichage ni l'IA. Immuable : chaque action renvoie une nouvelle partie.
 */
data class Match(
    val mode: MatchMode,
    val masterId: String?,
    val level: Int,
    val starter: Player,
    private val states: List<GameState>,
    val moves: List<Int>,
    val results: List<MoveResult>,
    val usedAssist: Boolean,
    val outcome: Outcome?,
) {
    /** Le camp humain (Sud). En duo, les deux camps sont humains. */
    val human: Player get() = Player.SOUTH

    val state: GameState get() = states.last()

    val plies: Int get() = moves.size

    val lastResult: MoveResult? get() = results.lastOrNull()

    fun isHumanTurn(): Boolean = outcome == null && (mode == MatchMode.DUO || state.turn == human)

    fun canPlay(pit: Int): Boolean = outcome == null && Awale.isLegal(state, pit)

    fun apply(pit: Int): Match {
        check(outcome == null) { "Partie terminée" }
        val r = Awale.play(state, pit)
        return copy(states = states + r.state, moves = moves + pit, results = results + r, outcome = r.outcome)
    }

    fun canUndo(): Boolean =
        when (mode) {
            MatchMode.DUO -> moves.isNotEmpty()
            // En ligne, un coup joué est déjà parti chez l'adversaire.
            MatchMode.ONLINE -> false
            else -> lastHumanIndex() >= 0
        }

    /** Revient au dernier tour humain (ou au coup précédent en duo). Compte comme une aide. */
    fun undo(): Match? {
        if (!canUndo()) return null
        val target = if (mode == MatchMode.DUO) moves.size - 1 else lastHumanIndex()
        if (target < 0) return null
        return copy(
            states = states.take(target + 1),
            moves = moves.take(target),
            results = results.take(target),
            outcome = null,
            usedAssist = true,
        )
    }

    fun withAssist(): Match = copy(usedAssist = true)

    private fun lastHumanIndex(): Int = moves.indices.lastOrNull { states[it].turn == human } ?: -1

    /** L'humain abandonne : victoire de l'adversaire. */
    fun resign(): Match {
        val winner = if (mode == MatchMode.DUO) state.turn.other else Player.NORTH
        return resignedBy(winner.other)
    }

    /** [loser] abandonne (en ligne, l'adversaire peut abandonner de chez lui). */
    fun resignedBy(loser: Player): Match = if (outcome != null) this else copy(outcome = Outcome(loser.other, EndReason.RESIGN))

    fun toSaved(): SavedMatch = SavedMatch(mode, masterId, level, starter, moves, usedAssist)

    companion object {
        fun start(
            mode: MatchMode,
            starter: Player,
            masterId: String? = null,
            level: Int = 3,
        ): Match = Match(mode, masterId, level, starter, listOf(Awale.initialState(starter)), emptyList(), emptyList(), false, null)

        /** Reconstruit une partie en rejouant ses coups ; null si la liste est incohérente ou la partie finie. */
        fun fromSaved(g: SavedMatch): Match? {
            var m = start(g.mode, g.starter, g.masterId, g.level)
            for (pit in g.moves) {
                if (!m.canPlay(pit)) return null
                m = m.apply(pit)
            }
            if (m.outcome != null) return null
            return m.copy(usedAssist = g.usedAssist)
        }
    }
}
