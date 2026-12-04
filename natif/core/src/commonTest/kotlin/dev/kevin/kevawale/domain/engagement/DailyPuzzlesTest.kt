package dev.kevin.kevawale.domain.engagement

import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyPuzzlesTest {
    @Test
    fun `le coup du jour est le meme pour tous et change chaque jour`() {
        val a = DailyPuzzles.forDay(DailyPuzzles.FIRST_DAY)
        assertEquals(a, DailyPuzzles.forDay(DailyPuzzles.FIRST_DAY))
        assertEquals(1, a.number)
        val week = (0L until 7).map { DailyPuzzles.forDay(DailyPuzzles.FIRST_DAY + it).state }
        assertEquals(7, week.toSet().size)
    }

    @Test
    fun `une annee de coups du jour a toujours une seule meilleure capture`() {
        for (d in 0L until 366) {
            val p = DailyPuzzles.forDay(DailyPuzzles.FIRST_DAY + d)
            assertEquals(Player.SOUTH, p.state.turn, "jour $d")
            assertTrue(Awale.isValidState(p.state), "jour $d")
            val gains = Awale.legalMoves(p.state).associateWith { Awale.preview(p.state, it)!!.let { v -> if (v.grandSlam) 0 else v.gain } }
            assertTrue(gains.size >= 3, "jour $d : trop peu de coups")
            assertEquals(p.gain, gains.getValue(p.solution), "jour $d")
            assertTrue(p.gain >= 4, "jour $d")
            val others = gains.filterKeys { it != p.solution }.values.max()
            assertTrue(p.gain - others >= 2, "jour $d : capture pas assez nette")
            assertEquals((d + 1).toInt(), p.number)
        }
    }

    @Test
    fun `seule la plus grosse capture est acceptee`() {
        val p = DailyPuzzles.forDay(DailyPuzzles.FIRST_DAY + 3)
        val good = DailyPuzzles.judge(p, p.solution)
        assertTrue(good.correct)
        assertEquals(p.gain, good.gain)
        val other = Awale.legalMoves(p.state).first { it != p.solution }
        val bad = DailyPuzzles.judge(p, other)
        assertFalse(bad.correct)
        assertEquals(p.gain, bad.best)
        assertTrue(bad.gain < p.gain)
        assertEquals(0, DailyPuzzles.judge(p, 11).gain)
    }

    @Test
    fun `le numero ne descend jamais sous un`() {
        assertEquals(1, DailyPuzzles.number(0))
        assertEquals(31, DailyPuzzles.number(DailyPuzzles.FIRST_DAY + 30))
    }

    @Test
    fun `l'horloge donne le jour local du joueur`() {
        // 1er décembre 2026 à 23 h 30 UTC : encore le 1er à Londres, déjà le 2 à Paris et à Douala.
        val utc = DailyPuzzles.FIRST_DAY * 86_400 + 23 * 3600 + 1800
        assertEquals(DailyPuzzles.FIRST_DAY, SystemDayClock({ 0 }, { utc }).today())
        assertEquals(DailyPuzzles.FIRST_DAY + 1, SystemDayClock({ 3600 }, { utc }).today())
        assertEquals(DailyPuzzles.FIRST_DAY, SystemDayClock({ -5 * 3600 }, { utc }).today())
        assertEquals(-1, SystemDayClock({ -3600 }, { 0 }).today())
        assertTrue(SystemDayClock({ 0 }).today() > 20_000)
    }
}
