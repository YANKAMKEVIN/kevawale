package dev.kevin.kevawale.domain.rules

import dev.kevin.kevawale.domain.model.Capture
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.MovePreview
import dev.kevin.kevawale.domain.model.MoveResult
import dev.kevin.kevawale.domain.model.Outcome
import dev.kevin.kevawale.domain.model.Player

/** Résultat brut du semis, sans validation de légalité. Partagé par l'IA (rapide) et le jeu. */
class SowResult(
    val pits: IntArray,
    val last: Int,
    val path: List<Int>,
    val captured: List<Capture>,
    val gain: Int,
    val grandSlam: Boolean,
)

/**
 * Règles de l'awalé (variante abapa, la plus répandue en compétition), portées fidèlement
 * depuis la version web et vérifiées contre ses fixtures (natif/spec/regles.json).
 *
 * - On prend toutes les graines d'une de ses cases et on les sème une à une dans les cases suivantes,
 *   en sautant la case de départ si l'on en fait le tour (12 graines ou plus).
 * - Si la dernière graine tombe chez l'adversaire et porte la case à 2 ou 3, on la capture, puis on remonte :
 *   chaque case précédente adverse à 2 ou 3 est capturée aussi.
 * - Grand chelem : une capture qui viderait tout le camp adverse n'a pas lieu (le coup reste jouable).
 * - Il faut nourrir : si l'adversaire n'a plus de graines, on doit jouer un coup qui lui en donne.
 *   Si c'est impossible, la partie s'arrête et l'on ramasse les graines de son camp.
 * - Plus de 24 graines capturées : victoire. 24 partout : partie nulle.
 */
object Awale {
    const val PITS = 12
    const val PITS_PER_SIDE = 6
    const val SEEDS_PER_PIT = 4
    const val TOTAL_SEEDS = PITS * SEEDS_PER_PIT
    const val WIN_SCORE = TOTAL_SEEDS / 2 + 1

    /** Au-delà de ce nombre de demi-coups sans capture, la partie est déclarée bloquée. */
    const val STALL_LIMIT = 100

    fun owner(pit: Int): Player = if (pit < PITS_PER_SIDE) Player.SOUTH else Player.NORTH

    fun sideOf(p: Player): IntRange = (p.index * PITS_PER_SIDE) until (p.index * PITS_PER_SIDE + PITS_PER_SIDE)

    fun initialState(starter: Player = Player.SOUTH): GameState = GameState(List(PITS) { SEEDS_PER_PIT }, listOf(0, 0), starter, 0, 0)

    fun seedsOnSide(
        pits: List<Int>,
        p: Player,
    ): Int = sideOf(p).sumOf { pits[it] }

    fun seedsOnSide(
        pits: IntArray,
        p: Player,
    ): Int {
        var n = 0
        for (i in sideOf(p)) n += pits[i]
        return n
    }

    fun sow(
        pits: IntArray,
        from: Int,
        withPath: Boolean = true,
    ): SowResult {
        val next = pits.copyOf()
        var seeds = next[from]
        next[from] = 0
        val path = if (withPath) ArrayList<Int>(seeds) else emptyList<Int>()
        var i = from
        while (seeds > 0) {
            i = (i + 1) % PITS
            if (i == from) continue
            next[i]++
            if (withPath) (path as ArrayList).add(i)
            seeds--
        }
        val mover = owner(from)
        val captured = ArrayList<Capture>()
        var gain = 0
        var grandSlam = false
        if (owner(i) != mover) {
            var j = i
            while (j >= 0 && owner(j) != mover && (next[j] == 2 || next[j] == 3)) {
                captured.add(Capture(j, next[j]))
                gain += next[j]
                j--
            }
            if (gain > 0) {
                if (gain == seedsOnSide(next, mover.other)) {
                    grandSlam = true
                    captured.clear()
                    gain = 0
                } else {
                    for (c in captured) next[c.pit] = 0
                }
            }
        }
        return SowResult(next, i, path, captured, gain, grandSlam)
    }

    fun sow(
        pits: List<Int>,
        from: Int,
        withPath: Boolean = true,
    ): SowResult = sow(pits.toIntArray(), from, withPath)

    /** Vrai si semer n graines depuis `pit` en dépose au moins une dans le camp adverse. */
    fun feeds(
        pit: Int,
        n: Int,
    ): Boolean = pit % PITS_PER_SIDE + n >= PITS_PER_SIDE

    /** Coups légaux du joueur `turn` (obligation de nourrir comprise). */
    fun legalMoves(
        pits: IntArray,
        turn: Player,
    ): List<Int> {
        val oppEmpty = seedsOnSide(pits, turn.other) == 0
        val moves = ArrayList<Int>(PITS_PER_SIDE)
        for (pit in sideOf(turn)) {
            val n = pits[pit]
            if (n == 0) continue
            if (oppEmpty && !feeds(pit, n)) continue
            moves.add(pit)
        }
        return moves
    }

    fun legalMoves(state: GameState): List<Int> = legalMoves(state.pits.toIntArray(), state.turn)

    fun isLegal(
        state: GameState,
        pit: Int,
    ): Boolean = pit in legalMoves(state)

    /** Fin de partie déterminée à partir de l'état (score, famine, blocage), avec les graines ramassées. */
    fun evaluateEnd(state: GameState): Pair<Outcome, List<Int>>? {
        val s0 = state.scores[0]
        val s1 = state.scores[1]
        return when {
            s0 >= WIN_SCORE -> Outcome(Player.SOUTH, EndReason.SCORE) to listOf(0, 0)
            s1 >= WIN_SCORE -> Outcome(Player.NORTH, EndReason.SCORE) to listOf(0, 0)
            legalMoves(state).isEmpty() -> finish(state, EndReason.FAMINE)
            state.quiet >= STALL_LIMIT -> finish(state, EndReason.STALLED)
            s0 == TOTAL_SEEDS / 2 && s1 == TOTAL_SEEDS / 2 -> Outcome(null, EndReason.SCORE) to listOf(0, 0)
            else -> null
        }
    }

    private fun finish(
        state: GameState,
        reason: EndReason,
    ): Pair<Outcome, List<Int>> {
        val sweep = listOf(seedsOnSide(state.pits, Player.SOUTH), seedsOnSide(state.pits, Player.NORTH))
        val a = state.scores[0] + sweep[0]
        val b = state.scores[1] + sweep[1]
        val winner =
            when {
                a > b -> Player.SOUTH
                b > a -> Player.NORTH
                else -> null
            }
        return Outcome(winner, reason) to sweep
    }

    /** Joue un coup légal et renvoie le nouvel état avec tout le détail. */
    fun play(
        state: GameState,
        pit: Int,
    ): MoveResult {
        require(isLegal(state, pit)) { "Coup illégal : case $pit" }
        val r = sow(state.pits, pit)
        val scores = state.scores.toMutableList()
        scores[state.turn.index] += r.gain
        var next =
            GameState(
                pits = r.pits.toList(),
                scores = scores,
                turn = state.turn.other,
                quiet = if (r.gain > 0) 0 else state.quiet + 1,
                ply = state.ply + 1,
            )
        val end = evaluateEnd(next)
        var sweep: List<Int>? = null
        if (end != null && (end.first.reason == EndReason.FAMINE || end.first.reason == EndReason.STALLED)) {
            sweep = end.second
            next = next.copy(pits = List(PITS) { 0 }, scores = listOf(scores[0] + end.second[0], scores[1] + end.second[1]))
        }
        return MoveResult(next, pit, r.path, r.captured, r.grandSlam, sweep, end?.first)
    }

    /** Somme de contrôle : aucune graine ne doit apparaître ni disparaître. */
    fun conserved(state: GameState): Boolean =
        state.pits.sum() + state.scores.sum() == TOTAL_SEEDS && state.pits.all { it >= 0 }

    /** Prévisualisation d'un coup pour l'interface (sans le jouer). */
    fun preview(
        state: GameState,
        pit: Int,
    ): MovePreview? {
        if (!isLegal(state, pit)) return null
        val r = sow(state.pits, pit, withPath = false)
        return MovePreview(r.last, r.gain, r.grandSlam, r.captured.map { it.pit })
    }

    /** Valide une position arbitraire (sauvegarde, tests). */
    fun isValidState(state: GameState): Boolean =
        state.pits.size == PITS &&
            state.scores.size == 2 &&
            state.quiet >= 0 &&
            state.ply >= 0 &&
            (state.pits + state.scores).all { it >= 0 } &&
            conserved(state)
}
