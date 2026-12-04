package dev.kevin.kevawale.domain.match

import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchTest {
    @Test
    fun `retour arriere jusqu'au dernier coup humain - compte comme une aide`() {
        var m = Match.start(MatchMode.QUICK, Player.SOUTH)
        assertFalse(m.canUndo())
        m = m.apply(2).apply(8).apply(3)
        val back = assertNotNull(m.undo())
        assertEquals(listOf(2, 8), back.moves)
        assertTrue(back.usedAssist)
        assertEquals(Player.SOUTH, back.state.turn)
    }

    @Test
    fun `en duo - on annule un seul coup`() {
        val m = Match.start(MatchMode.DUO, Player.SOUTH).apply(1).apply(7)
        assertTrue(m.isHumanTurn())
        assertEquals(listOf(1), m.undo()!!.moves)
        assertEquals(Player.NORTH, m.resign().outcome!!.winner)
    }

    @Test
    fun `abandon contre l'IA et tour de l'IA`() {
        val m = Match.start(MatchMode.CAMPAIGN, Player.NORTH, "ngo")
        assertFalse(m.isHumanTurn())
        val r = m.resign()
        assertEquals(EndReason.RESIGN, r.outcome!!.reason)
        assertFalse(r.isHumanTurn())
        assertFalse(r.canPlay(6))
    }

    @Test
    fun `se sauvegarde en liste de coups et se reconstruit`() {
        val m =
            Match
                .start(MatchMode.CAMPAIGN, Player.SOUTH, "ekane", 4)
                .apply(0)
                .apply(6)
                .withAssist()
        val back = assertNotNull(Match.fromSaved(m.toSaved()))
        assertEquals(m.state, back.state)
        assertTrue(back.usedAssist)
        assertNull(Match.fromSaved(m.toSaved().copy(moves = listOf(0, 0))))
        assertEquals(m.lastResult, back.lastResult)
        assertEquals(2, back.plies)
    }

    @Test
    fun `en ligne - pas de retour arriere et l'adversaire peut abandonner`() {
        val m = Match.start(MatchMode.ONLINE, Player.SOUTH).apply(2).apply(8)
        assertTrue(m.isHumanTurn())
        assertFalse(m.canUndo())
        assertNull(m.undo())
        val gone = m.resignedBy(Player.NORTH)
        assertEquals(Player.SOUTH, gone.outcome!!.winner)
        assertEquals(EndReason.RESIGN, gone.outcome!!.reason)
        assertEquals(gone, gone.resignedBy(Player.SOUTH))
        assertEquals(Player.NORTH, m.resign().outcome!!.winner)
    }
}
