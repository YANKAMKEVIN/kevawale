package dev.kevin.kevawale.domain.ai

import dev.kevin.kevawale.domain.model.AiProfile
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kit.random.Mulberry32
import kotlin.math.abs
import kotlin.time.TimeSource

data class RankedMove(
    val move: Int,
    val score: Double,
)

data class SearchResult(
    val move: Int,
    val score: Double,
    val depth: Int,
    val nodes: Int,
    /** Évaluation de chaque coup à la racine, du meilleur au moins bon. */
    val ranked: List<RankedMove>,
)

private const val MATE = 10_000
private const val TT_LIMIT = 400_000
private const val BIG_PIT = 12

/** Nœud de recherche : position minimale (cases, scores, trait). */
class Node(
    val pits: IntArray,
    val s0: Int,
    val s1: Int,
    val turn: Player,
) {
    fun score(p: Player): Int = if (p.index == 0) s0 else s1
}

private data class Key(
    val lo: Long,
    val hi: Int,
)

private class Entry(
    val depth: Int,
    val value: Double,
    /** 0 exact, 1 borne basse, 2 borne haute. */
    val flag: Int,
    val best: Int,
)

/**
 * Recherche alpha-bêta (negamax), approfondissement itératif, table de transposition et personnalité
 * (bruit, bévues). Portage exact de la version web : à profondeur fixe, mêmes coups, mêmes scores et
 * même nombre de nœuds (vérifié par natif/spec/ia.json).
 */
object AiSearch {
    /** Évaluation statique du point de vue du joueur `p`. */
    fun evaluate(
        n: Node,
        p: Player,
        hoard: Double,
        pressure: Double,
    ): Double {
        val q = p.other
        var v: Double = ((n.score(p) - n.score(q)) * 10).toDouble()
        val mine = Awale.seedsOnSide(n.pits, p)
        val theirs = Awale.seedsOnSide(n.pits, q)
        v += (mine - theirs) * hoard
        var weakQ = 0
        var weakP = 0
        for (i in 0 until Awale.PITS_PER_SIDE) {
            val a = n.pits[p.index * Awale.PITS_PER_SIDE + i]
            val b = n.pits[q.index * Awale.PITS_PER_SIDE + i]
            if (a == 1 || a == 2) weakP++
            if (b == 1 || b == 2) weakQ++
            // Une grosse case (kroo) permet un tour complet et une rafle.
            if (a >= BIG_PIT) v += 3 * hoard
            if (b >= BIG_PIT) v -= 3 * hoard
        }
        v += (weakQ - weakP) * pressure
        return v
    }

    fun child(
        n: Node,
        move: Int,
    ): Node {
        val r = Awale.sow(n.pits, move, withPath = false)
        return if (n.turn.index == 0) Node(r.pits, n.s0 + r.gain, n.s1, n.turn.other) else Node(r.pits, n.s0, n.s1 + r.gain, n.turn.other)
    }

    /** Ordre des coups : meilleur coup connu, puis captures, puis le reste (tri stable, comme en JavaScript). */
    fun order(
        n: Node,
        moves: List<Int>,
        hint: Int?,
    ): List<Int> =
        moves
            .map { m ->
                val r = Awale.sow(n.pits, m, withPath = false)
                m to ((if (m == hint) 1000.0 else 0.0) + r.gain * 10 + n.pits[m] * 0.01)
            }.sortedByDescending { it.second }
            .map { it.first }

    /** Cherche le meilleur coup. `seed` rend le bruit et les bévues reproductibles. */
    fun search(
        state: GameState,
        prof: AiProfile,
        seed: Long = 1,
    ): SearchResult {
        val root = Node(state.pits.toIntArray(), state.scores[0], state.scores[1], state.turn)
        val moves = Awale.legalMoves(state)
        require(moves.isNotEmpty()) { "Aucun coup légal" }
        val rng = Mulberry32(seed)
        val s = Searcher(prof)
        val start = TimeSource.Monotonic.markNow()
        var ranked = moves.map { RankedMove(it, 0.0) }
        var reached = 0
        val maxDepth = maxOf(1, prof.depth)
        for (d in 1..maxDepth) {
            if (prof.timeMs > 0) s.deadlineMs = prof.timeMs.toLong()
            s.start = start
            val iter = ArrayList<RankedMove>()
            for (m in order(root, moves, ranked.firstOrNull()?.move)) {
                val v = -s.negamax(child(root, m), d - 1, -MATE * 2.0, MATE * 2.0, 1)
                if (s.aborted) break
                iter.add(RankedMove(m, v))
            }
            if (s.aborted) break
            ranked = iter.sortedByDescending { it.score }
            reached = d
            if (abs(ranked.firstOrNull()?.score ?: 0.0) >= MATE / 2) break
            if (prof.timeMs > 0 && start.elapsedNow().inWholeMilliseconds > prof.timeMs * 0.45) break
        }
        val pick = personality(ranked, moves, prof, rng)
        return SearchResult(pick.move, pick.score, reached, s.nodes, ranked)
    }

    /** Personnalité : bruit et bévues, jamais sur un gain ou une défense forcée évidents. */
    private fun personality(
        ranked: List<RankedMove>,
        moves: List<Int>,
        prof: AiProfile,
        rng: Mulberry32,
    ): RankedMove {
        var pick = ranked.firstOrNull() ?: RankedMove(moves[0], 0.0)
        val forced = abs(pick.score) >= MATE / 2
        if (!forced && prof.blunder > 0 && rng.next() < prof.blunder) {
            pick = ranked.getOrNull((rng.next() * ranked.size).toInt()) ?: pick
        } else if (!forced && prof.noise > 0) {
            var bestNoisy = Double.NEGATIVE_INFINITY
            for (r in ranked) {
                val v = r.score + (rng.next() * 2 - 1) * prof.noise * 10
                if (v > bestNoisy) {
                    bestNoisy = v
                    pick = r
                }
            }
        }
        return pick
    }

    private class Searcher(
        private val prof: AiProfile,
    ) {
        var nodes = 0
        var aborted = false
        var deadlineMs = Long.MAX_VALUE
        var start = TimeSource.Monotonic.markNow()
        private val tt = HashMap<Key, Entry>()

        /** Structure identique à la version web (retours anticipés compris) : c'est ce qui garantit la conformité. */
        @Suppress("ReturnCount", "CyclomaticComplexMethod")
        fun negamax(
            n: Node,
            depth: Int,
            alphaIn: Double,
            betaIn: Double,
            ply: Int,
        ): Double {
            nodes++
            if ((nodes and 1023) == 0 && start.elapsedNow().inWholeMilliseconds > deadlineMs) aborted = true
            if (aborted) return 0.0
            terminal(n)?.let { t -> return if (t > 0) (t - ply).toDouble() else (t + ply).toDouble() }
            val moves = Awale.legalMoves(n.pits, n.turn)
            if (moves.isEmpty()) return famineValue(n)
            if (depth <= 0) return evaluate(n, n.turn, prof.hoard, prof.pressure)
            var alpha = alphaIn
            var beta = betaIn
            val key = keyOf(n)
            val e = tt[key]
            val alpha0 = alpha
            if (e != null && e.depth >= depth) {
                if (e.flag == 0) return e.value
                if (e.flag == 1) alpha = maxOf(alpha, e.value) else beta = minOf(beta, e.value)
                if (alpha >= beta) return e.value
            }
            val ordered = order(n, moves, e?.best)
            var best = Double.NEGATIVE_INFINITY
            var bestMove = ordered.firstOrNull() ?: -1
            for (m in ordered) {
                val v = -negamax(child(n, m), depth - 1, -beta, -alpha, ply + 1)
                if (aborted) return 0.0
                if (v > best) {
                    best = v
                    bestMove = m
                }
                if (v > alpha) alpha = v
                if (alpha >= beta) break
            }
            val flag =
                when {
                    best <= alpha0 -> 2
                    best >= beta -> 1
                    else -> 0
                }
            if (tt.size > TT_LIMIT) tt.clear()
            tt[key] = Entry(depth, best, flag, bestMove)
            return best
        }
    }

    private fun terminal(n: Node): Int? =
        when {
            n.s0 >= Awale.WIN_SCORE -> if (n.turn.index == 0) MATE else -MATE
            n.s1 >= Awale.WIN_SCORE -> if (n.turn.index == 1) MATE else -MATE
            else -> null
        }

    /** Valeur finale quand le joueur au trait ne peut plus jouer (famine) : chacun ramasse son camp. */
    private fun famineValue(n: Node): Double {
        val a = n.score(n.turn) + Awale.seedsOnSide(n.pits, n.turn)
        val b = n.score(n.turn.other) + Awale.seedsOnSide(n.pits, n.turn.other)
        return when {
            a == b -> 0.0
            a > b -> (MATE / 2 + (a - b)).toDouble()
            else -> (-MATE / 2 - (b - a)).toDouble()
        }
    }

    /** Clé compacte : 10 cases sur 60 bits, puis 2 cases, les scores et le trait sur 25 bits. */
    private fun keyOf(n: Node): Key {
        var lo = 0L
        for (i in 0 until 10) lo = lo or (n.pits[i].toLong() shl (i * 6))
        val hi = n.pits[10] or (n.pits[11] shl 6) or (n.s0 shl 12) or (n.s1 shl 18) or (n.turn.index shl 24)
        return Key(lo, hi)
    }
}
