package dev.kevin.kevawale.domain.coach

import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoachTest {
    private fun state(
        south: List<Int>,
        north: List<Int>,
    ) = GameState(south + north, listOf(0, 48 - south.sum() - north.sum()), Player.SOUTH, 0, 4)

    @Test
    fun `la premiere lecon designe une seule case a semer et au milieu`() {
        val tip = Coach.tip(Awale.initialState(), emptySet())
        assertEquals(CoachTopic.SOW, tip?.topic)
        assertTrue(tip?.pit in listOf(2, 3))
        assertEquals(0, tip?.gain)
    }

    @Test
    fun `la capture est enseignee des qu'une prise se presente`() {
        // La case 5 (1 graine) tombe sur la case 6 qui en compte 1 : elle passe à 2, capture.
        val s = state(listOf(4, 4, 1, 4, 4, 1), listOf(1, 4, 4, 4, 4, 4))
        val tip = Coach.tip(s, setOf(CoachTopic.SOW))
        assertEquals(CoachTip(CoachTopic.CAPTURE, 5, 2), tip)
    }

    @Test
    fun `sans prise possible et le but du jeu est rappele une fois puis le guide se tait`() {
        val start = Awale.initialState()
        assertEquals(CoachTip(CoachTopic.GOAL, null), Coach.tip(start, setOf(CoachTopic.SOW)))
        assertNull(Coach.tip(start, setOf(CoachTopic.SOW, CoachTopic.GOAL)))
        assertNull(Coach.tip(start, CoachTopic.entries.toSet()))
    }

    @Test
    fun `la capture reste a apprendre meme apres le but`() {
        val s = state(listOf(4, 4, 1, 4, 4, 1), listOf(1, 4, 4, 4, 4, 4))
        assertEquals(CoachTopic.CAPTURE, Coach.tip(s, setOf(CoachTopic.SOW, CoachTopic.GOAL))?.topic)
    }

    @Test
    fun `une lecon est acquise une fois le coup joue`() {
        val tip = CoachTip(CoachTopic.SOW, 2)
        assertEquals(setOf(CoachTopic.SOW), Coach.learned(tip, emptySet()))
        assertEquals(setOf(CoachTopic.GOAL), Coach.learned(null, setOf(CoachTopic.GOAL)))
    }

    @Test
    fun `pas de lecon quand aucun coup n'est possible`() {
        val s = GameState(List(12) { 0 }, listOf(24, 24), Player.SOUTH, 0, 40)
        assertNull(Coach.tip(s, emptySet()))
    }
}
