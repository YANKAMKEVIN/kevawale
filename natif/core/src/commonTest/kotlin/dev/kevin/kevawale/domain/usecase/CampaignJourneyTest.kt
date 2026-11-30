package dev.kevin.kevawale.domain.usecase

import dev.kevin.kevawale.data.repository.ProgressRepositoryImpl
import dev.kevin.kevawale.domain.ai.AiSearch
import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.AiProfile
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.SaveSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Parcours complet de la Route des Maîtres, joué par les cas d'usage et sauvegardé à chaque coup :
 * un joueur solide affronte les huit Maîtres (affaiblis, comme dans les parcours web), la partie est
 * reprise depuis la sauvegarde au milieu, et la route se termine.
 */
class CampaignJourneyTest {
    private val player = AiProfile(depth = 5, timeMs = 0, noise = 0.0, blunder = 0.0, hoard = 0.6, pressure = 0.9)

    private fun weakened(p: AiProfile) = p.copy(depth = minOf(p.depth, 1), timeMs = 0, blunder = maxOf(p.blunder, 0.5))

    @Test
    fun `de Mama Ngo au Grand Maitre Ndam`() {
        val store = MemoryStore()
        var repo = ProgressRepositoryImpl(store)
        for (m in Masters.ALL) {
            var tries = 0
            do {
                tries++
                var match = Match.start(MatchMode.CAMPAIGN, m.starter, m.id)
                while (match.outcome == null) {
                    val prof = if (match.state.turn == Player.SOUTH) player else weakened(m.profile)
                    match = match.apply(AiSearch.search(match.state, prof, 1000L + match.plies * 7919L + tries).move)
                    SaveCurrentMatchUseCase(repo)(match)
                    if (match.plies == 20 && match.outcome == null) {
                        // L'appli est fermée puis rouverte : tout repart de la sauvegarde.
                        repo = ProgressRepositoryImpl(store)
                        assertEquals(SaveSource.MAIN, repo.source)
                        match = ResumeMatchUseCase(repo)()!!
                    }
                }
                val summary = RecordMatchResultUseCase(repo)(match)
            } while (!summary.campaign!!.stars[0] && tries < 5)
            assertTrue(m.id in Campaign.beaten(repo.progress.value), "${m.name} n'a pas été battu")
        }
        assertTrue(Campaign.complete(repo.progress.value))
        assertTrue(Campaign.totalStars(repo.progress.value) >= 8)
        assertEquals(null, repo.progress.value.current)
    }
}
