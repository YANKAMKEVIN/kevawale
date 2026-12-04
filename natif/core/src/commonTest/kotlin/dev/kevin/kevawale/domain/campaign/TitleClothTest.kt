package dev.kevin.kevawale.domain.campaign

import dev.kevin.kevawale.domain.campaign.TitleCloth.Kind
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.SavedMatch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TitleClothTest {
    private fun won(stars: Int = 1) = MasterRecord(stars = List(3) { it < stars }, wins = 1)

    @Test
    fun `premier lancement - semer sa premiere partie contre le premier Maitre`() {
        val cloth = TitleCloth.of(Progress())
        assertEquals(Kind.FIRST_GAME, cloth.main.kind)
        assertEquals(1, cloth.stage.number)
        assertEquals(Masters.ALL.first().id, cloth.stage.masterId)
        assertEquals(0, cloth.stars)
    }

    @Test
    fun `une seule bande claire - toujours la premiere - et les autres dans l'ordre du web`() {
        for (p in listOf(Progress(), Progress(tutorialSeen = true), Progress(current = saved()))) {
            val bands = TitleCloth.of(p).bands
            assertEquals(1, bands.count { it.main })
            assertTrue(bands.first().main)
            assertEquals(listOf(Kind.ROUTE, Kind.QUICK, Kind.DUO), bands.drop(1).map { it.kind })
            assertTrue(bands.all { it.seeds in 1..4 })
        }
    }

    @Test
    fun `une partie gardee passe avant tout`() {
        val p = Progress(tutorialSeen = true, campaign = mapOf("ngo" to won()), current = saved())
        assertEquals(Kind.RESUME, TitleCloth.of(p).main.kind)
    }

    @Test
    fun `apres le premier Maitre - la bande claire seme a l'etape suivante et compte les etoiles`() {
        val p = Progress(tutorialSeen = true, campaign = mapOf("ngo" to won(stars = 2)))
        val cloth = TitleCloth.of(p)
        assertEquals(Kind.SOW, cloth.main.kind)
        assertEquals(2, cloth.stage.number)
        assertEquals("ekane", cloth.stage.masterId)
        assertEquals(Masters.ALL.size, cloth.stage.total)
        assertEquals(2, cloth.stars)
    }

    @Test
    fun `la Route parcourue en entier - l'etape nomme le Maitre ou il reste une etoile - sinon le dernier`() {
        val allButOne = Masters.ALL.associate { it.id to won(stars = 3) } + (Masters.ALL[3].id to won(stars = 2))
        assertEquals(4, TitleCloth.stage(Progress(tutorialSeen = true, campaign = allButOne)).number)
        val all = Masters.ALL.associate { it.id to won(stars = 3) }
        assertEquals(Masters.ALL.size, TitleCloth.stage(Progress(tutorialSeen = true, campaign = all)).number)
    }

    private fun saved() = SavedMatch(MatchMode.QUICK, null, 1, Player.SOUTH, listOf(2), usedAssist = false)
}
