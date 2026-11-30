package dev.kevin.kevawale.domain.rules

import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AwaleTest {
    private fun st(
        pits: List<Int>,
        turn: Player = Player.SOUTH,
        quiet: Int = 0,
    ): GameState {
        val rest = Awale.TOTAL_SEEDS - pits.sum()
        return GameState(pits, listOf(rest / 2, rest - rest / 2), turn, quiet, 0)
    }

    @Test
    fun `position initiale`() {
        val s = Awale.initialState()
        assertEquals(List(12) { 4 }, s.pits)
        assertEquals(listOf(0, 1, 2, 3, 4, 5), Awale.legalMoves(s))
        assertEquals(listOf(6, 7, 8, 9, 10, 11), Awale.legalMoves(Awale.initialState(Player.NORTH)))
        assertTrue(Awale.isValidState(s))
    }

    @Test
    fun `seme dans le sens croissant et saute la case de depart`() {
        val r = Awale.play(Awale.initialState(), 2)
        assertEquals(listOf(3, 4, 5, 6), r.path)
        assertEquals(Player.NORTH, r.state.turn)
        val big = Awale.sow(listOf(0, 0, 0, 0, 0, 13, 1, 1, 1, 1, 1, 1), 5)
        assertFalse(5 in big.path)
        assertEquals(13, big.path.size)
    }

    @Test
    fun `capture en chaine et grand chelem`() {
        val chain = Awale.sow(listOf(0, 0, 0, 0, 1, 2, 1, 2, 0, 3, 0, 0), 5)
        assertEquals(listOf(7, 6), chain.captured.map { it.pit })
        assertEquals(5, chain.gain)
        val slam = Awale.sow(listOf(0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 0, 0), 5)
        assertTrue(slam.grandSlam)
        assertEquals(0, slam.gain)
        assertEquals(2, slam.pits[6])
    }

    @Test
    fun `il faut nourrir - sinon famine`() {
        val s = st(listOf(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        assertEquals(listOf(5), Awale.legalMoves(s))
        val starving = st(listOf(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        val end = Awale.evaluateEnd(starving)!!
        assertEquals(EndReason.FAMINE, end.first.reason)
        assertEquals(listOf(1, 0), end.second)
    }

    @Test
    fun `victoire au score - nulle a 24 partout - blocage`() {
        assertEquals(
            Player.SOUTH,
            Awale
                .evaluateEnd(
                    GameState(
                        List(12) { 0 }.mapIndexed { i, _ ->
                            if (i ==
                                6
                            ) {
                                23
                            } else {
                                0
                            }
                        },
                        listOf(25, 0),
                        Player.NORTH,
                        0,
                        0,
                    ),
                )!!
                .first.winner,
        )
        val draw = GameState(listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0), listOf(24, 24), Player.SOUTH, 0, 0)
        assertNull(Awale.evaluateEnd(draw)!!.first.winner)
        val stalled = st(List(12) { 1 }, quiet = Awale.STALL_LIMIT)
        assertEquals(EndReason.STALLED, Awale.evaluateEnd(stalled)!!.first.reason)
    }

    @Test
    fun `refuse un coup illegal et conserve toujours 48 graines`() {
        assertFailsWith<IllegalArgumentException> { Awale.play(Awale.initialState(), 7) }
        assertNull(Awale.preview(Awale.initialState(), 7))
        val rng = Mulberry32(9)
        repeat(30) {
            var s = Awale.initialState()
            while (true) {
                val legal = Awale.legalMoves(s)
                if (legal.isEmpty()) break
                val r = Awale.play(s, legal[rng.nextInt(legal.size)])
                assertTrue(Awale.conserved(r.state))
                s = r.state
                if (r.outcome != null) break
            }
        }
    }
}
