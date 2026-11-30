package dev.kevin.kevawale.domain.campaign

import dev.kevin.kevawale.domain.model.GameReport
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    private val win = GameReport(won = true, myScore = 30, theirScore = 10, plies = 50, usedAssist = false)

    @Test
    fun `seul le premier Maitre est ouvert au depart`() {
        assertEquals(listOf("ngo"), Campaign.unlockedMasters(Progress()).map { it.id })
        assertFalse(Campaign.isUnlocked(2, emptySet()))
        assertFalse(Campaign.isUnlocked(10, Masters.ALL.map { it.id }.toSet()))
    }

    @Test
    fun `une victoire debloque le Maitre suivant et garde les etoiles acquises`() {
        val (p, u) = Campaign.record(Progress(), "ngo", win)
        assertTrue(u.firstWin)
        assertEquals("ekane", u.unlocked?.id)
        assertEquals(3, Campaign.totalStars(p))
        val (p2, u2) = Campaign.record(p, "ngo", win.copy(won = false))
        assertEquals(listOf(false, false, false), u2.stars)
        assertNull(u2.unlocked)
        assertEquals(MasterRecord(listOf(true, true, true), 1, 1, 20), p2.campaign["ngo"])
    }

    @Test
    fun `battre le dernier Maitre termine la route une seule fois`() {
        var p = Progress()
        Masters.ALL.forEach { m -> p = Campaign.record(p, m.id, win).first }
        assertTrue(Campaign.complete(p))
        assertFalse(Campaign.record(p, "ndam", win).second.completed)
        assertFailsWith<IllegalArgumentException> { Campaign.record(p, "inconnu", win) }
    }

    @Test
    fun `compte les parties rapides`() {
        var p = Progress()
        p = Campaign.recordQuick(p, 2, Player.SOUTH)
        p = Campaign.recordQuick(p, 2, Player.NORTH)
        p = Campaign.recordQuick(p, 2, null)
        assertEquals(1, p.quick["2"]!!.wins)
        assertEquals(1, p.quick["2"]!!.losses)
        assertEquals(1, p.quick["2"]!!.draws)
    }
}
