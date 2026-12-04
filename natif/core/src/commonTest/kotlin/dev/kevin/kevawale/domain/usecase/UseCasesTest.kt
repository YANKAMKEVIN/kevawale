package dev.kevin.kevawale.domain.usecase

import dev.kevin.kevawale.FakeEngagementRepository
import dev.kevin.kevawale.FakeProgressRepository
import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.AnimSpeed
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Tally
import dev.kevin.kevawale.domain.rules.Awale
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCasesTest {
    private val repo = FakeProgressRepository()

    @Test
    fun `garde la partie en cours puis la reprend`() {
        val m = Match.start(MatchMode.QUICK, Player.SOUTH, level = 5).apply(3)
        SaveCurrentMatchUseCase(repo)(m)
        val back = assertNotNull(ResumeMatchUseCase(repo)())
        assertEquals(m.state, back.state)
        assertEquals(5, back.level)
    }

    @Test
    fun `oublie une partie enregistree incoherente`() {
        val bad = Match.start(MatchMode.QUICK, Player.SOUTH).toSaved().copy(moves = listOf(7))
        repo.update { it.copy(current = bad) }
        assertNull(ResumeMatchUseCase(repo)())
        assertNull(repo.progress.value.current)
        assertNull(ResumeMatchUseCase(repo)())
    }

    @Test
    fun `enregistre une fin de partie selon le mode`() {
        val finished = Match.start(MatchMode.CAMPAIGN, Player.SOUTH, "ngo").apply(0).resign()
        val summary = RecordMatchResultUseCase(repo)(finished)
        assertEquals(false, summary.campaign!!.firstWin)
        assertEquals(
            1,
            repo.progress.value.campaign["ngo"]!!
                .losses,
        )
        RecordMatchResultUseCase(repo)(Match.start(MatchMode.QUICK, Player.SOUTH, level = 4).resign())
        assertEquals(
            1,
            repo.progress.value.quick["4"]!!
                .losses,
        )
        val duo = RecordMatchResultUseCase(repo)(Match.start(MatchMode.DUO, Player.SOUTH).resign())
        assertNull(duo.campaign)
        assertEquals(1L, repo.progress.value.duo)
        assertNull(repo.progress.value.current)
    }

    @Test
    fun `une partie en ligne compte au bilan sans toucher a la partie mise de cote`() {
        val solo = Match.start(MatchMode.QUICK, Player.SOUTH, level = 2).apply(1)
        SaveCurrentMatchUseCase(repo)(solo)
        val online = Match.start(MatchMode.ONLINE, Player.SOUTH).apply(0)
        SaveCurrentMatchUseCase(repo)(online)
        assertEquals(solo.toSaved(), repo.progress.value.current)
        RecordMatchResultUseCase(repo)(online.resignedBy(Player.NORTH))
        RecordMatchResultUseCase(repo)(Match.start(MatchMode.ONLINE, Player.NORTH).resign())
        assertEquals(Tally(wins = 1, losses = 1), repo.progress.value.online)
        assertEquals(solo.toSaved(), repo.progress.value.current)
    }

    @Test
    fun `retient un nom propre pour jouer en ligne`() {
        SetPlayerNameUseCase(repo)("  Kévin|\n le Grand Maître de l'awalé  ")
        assertEquals("Kévin le Grand Maître de", repo.progress.value.playerName)
    }

    @Test
    fun `reglages - fin vue et remise a zero`() {
        UpdateSettingsUseCase(repo).invoke { it.copy(speed = AnimSpeed.BRISK, haptics = false) }
        assertEquals(AnimSpeed.BRISK, ObserveProgressUseCase(repo)().value.settings.speed)
        MarkEndingSeenUseCase(repo)()
        assertTrue(repo.progress.value.endingSeen)
        ResetProgressUseCase(repo, FakeEngagementRepository())()
        assertEquals(AnimSpeed.NORMAL, repo.progress.value.settings.speed)
    }

    @Test
    fun `l'IA et le conseil jouent des coups legaux`() =
        runTest {
            val d = StandardTestDispatcher(testScheduler)
            val s = Awale.initialState(Player.NORTH)
            val move = ChooseAiMoveUseCase(d)(s, AiLevels.level(3).profile, 42)
            assertTrue(move in Awale.legalMoves(s))
            val hint = GetHintUseCase(d)(Awale.initialState())
            assertTrue(hint in 0..5)
        }
}
