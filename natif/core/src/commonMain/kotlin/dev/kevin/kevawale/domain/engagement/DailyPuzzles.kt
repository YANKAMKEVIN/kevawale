package dev.kevin.kevawale.domain.engagement

import dev.kevin.kevawale.domain.model.DailyPuzzle
import dev.kevin.kevawale.domain.model.DailyVerdict
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kit.random.Mulberry32

/**
 * Le coup du jour. La position est tirée d'une graine publique (le jour) : tout le monde reçoit la même,
 * et n'importe qui peut la recalculer. On joue une partie au hasard depuis le début, puis on garde la
 * première position où Sud a une capture nettement meilleure que toutes les autres.
 */
object DailyPuzzles {
    /** Le 1er décembre 2026 : coup du jour n° 1. */
    const val FIRST_DAY = 20_788L

    private const val MIN_GAIN = 4
    private const val MIN_LEAD = 2
    private const val MIN_PLIES = 8
    private const val EXTRA_PLIES = 22
    private const val SEED_STEP = 1009L
    private const val MAX_SCORE = 18

    fun number(day: Long): Int = (day - FIRST_DAY + 1).coerceAtLeast(1).toInt()

    fun forDay(day: Long): DailyPuzzle {
        var attempt = 0L
        while (true) {
            candidate(day, attempt)?.let { return it }
            attempt++
        }
    }

    /** Juge un coup : seul le coup qui capture le plus est le bon. */
    fun judge(
        puzzle: DailyPuzzle,
        pit: Int,
    ): DailyVerdict {
        val gain = Awale.preview(puzzle.state, pit)?.takeIf { !it.grandSlam }?.gain ?: 0
        return DailyVerdict(pit == puzzle.solution, gain, puzzle.gain)
    }

    private fun candidate(
        day: Long,
        attempt: Long,
    ): DailyPuzzle? {
        val rng = Mulberry32(day * SEED_STEP + attempt)
        var state = Awale.initialState(Player.SOUTH)
        val plies = MIN_PLIES + rng.nextInt(EXTRA_PLIES)
        var played = 0
        while (played < plies || state.turn != Player.SOUTH) {
            val moves = Awale.legalMoves(state)
            val result = Awale.play(state, moves[rng.nextInt(moves.size)])
            if (result.outcome != null) return null
            state = result.state
            played++
        }
        return solve(day, state)
    }

    private fun solve(
        day: Long,
        state: GameState,
    ): DailyPuzzle? {
        if (state.scores.any { it > MAX_SCORE }) return null
        val gains =
            Awale
                .legalMoves(state)
                .map { pit -> pit to (Awale.preview(state, pit)?.takeIf { !it.grandSlam }?.gain ?: 0) }
                .sortedByDescending { it.second }
        val best = gains.firstOrNull() ?: return null
        val second = gains.getOrNull(1)?.second ?: 0
        if (gains.size < 3 || best.second < MIN_GAIN || best.second - second < MIN_LEAD) return null
        return DailyPuzzle(day, number(day), state, best.first, best.second)
    }
}
