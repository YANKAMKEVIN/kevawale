package dev.kevin.kevawale.domain.engagement

import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.model.Rank
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StreaksTest {
    private val day = 20_800L

    @Test
    fun `la serie grandit d'un jour a chaque coup du jour trouve`() {
        var e = Engagement()
        assertEquals(0, Streaks.current(e, day))
        e = Streaks.attempt(e, day, correct = true)
        assertEquals(1, Streaks.current(e, day))
        assertTrue(Streaks.doneToday(e, day))
        e = Streaks.attempt(e, day + 1, correct = true)
        e = Streaks.attempt(e, day + 2, correct = true)
        assertEquals(3, e.streak)
        assertEquals(3, e.bestStreak)
        assertEquals(3, e.puzzlesSolved)
    }

    @Test
    fun `la serie reste vivante le lendemain puis retombe apres un jour manque`() {
        val e = Streaks.attempt(Streaks.attempt(Engagement(), day, true), day + 1, true)
        assertEquals(2, Streaks.current(e, day + 2))
        assertFalse(Streaks.doneToday(e, day + 2))
        assertEquals(0, Streaks.current(e, day + 3))
        val again = Streaks.attempt(e, day + 3, true)
        assertEquals(1, again.streak)
        assertEquals(2, again.bestStreak)
    }

    @Test
    fun `une tentative ratee compte sans toucher a la serie`() {
        var e = Streaks.attempt(Engagement(), day, correct = false)
        assertEquals(1, Streaks.triesToday(e, day))
        assertEquals(0, e.streak)
        assertNull(e.lastDay)
        e = Streaks.attempt(e, day, correct = false)
        e = Streaks.attempt(e, day, correct = true)
        assertEquals(3, e.daily?.tries)
        assertEquals(true, e.daily?.solved)
        assertEquals(1, e.streak)
        assertEquals(0, Streaks.triesToday(e, day + 1))
    }

    @Test
    fun `le coup du jour ne compte qu'une fois par jour`() {
        val once = Streaks.attempt(Engagement(), day, true)
        assertEquals(once, Streaks.attempt(once, day, true))
        assertEquals(once, Streaks.attempt(once, day, false))
    }

    @Test
    fun `une horloge reculee ne prolonge pas la serie`() {
        val e = Streaks.attempt(Engagement(), day, true)
        assertEquals(0, Streaks.current(e, day - 1))
    }

    @Test
    fun `le prochain palier est annonce a l'avance`() {
        assertEquals(3, Streaks.nextMilestone(0))
        assertEquals(7, Streaks.nextMilestone(3))
        assertEquals(100, Streaks.nextMilestone(60))
        assertNull(Streaks.nextMilestone(100))
    }

    @Test
    fun `les rangs montent avec les victoires`() {
        assertEquals(Rank.SEED, Ranks.of(0))
        assertEquals(Rank.SOWER, Ranks.of(3))
        assertEquals(Rank.SOWER, Ranks.of(7))
        assertEquals(Rank.GOLDEN, Ranks.of(999))
        assertEquals(Rank.SOWER to 3, Ranks.next(0))
        assertEquals(Rank.HARVESTER to 1, Ranks.next(7))
        assertNull(Ranks.next(60))
        assertTrue(Ranks.promoted(3))
        assertFalse(Ranks.promoted(4))
        assertFalse(Ranks.promoted(0))
    }
}
