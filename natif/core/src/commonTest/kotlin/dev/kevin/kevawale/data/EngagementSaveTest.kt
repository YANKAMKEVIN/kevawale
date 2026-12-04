package dev.kevin.kevawale.data

import dev.kevin.kevawale.FakeEngagementRepository
import dev.kevin.kevawale.FakeProgressRepository
import dev.kevin.kevawale.data.repository.ENGAGEMENT_KEY
import dev.kevin.kevawale.data.repository.EngagementRepositoryImpl
import dev.kevin.kevawale.data.save.EngagementFormat
import dev.kevin.kevawale.domain.engagement.DailyPuzzles
import dev.kevin.kevawale.domain.model.DailyRecord
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kevawale.domain.usecase.AttemptDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.GetDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.GetDailyStatusUseCase
import dev.kevin.kevawale.domain.usecase.MarkTutorialSeenUseCase
import dev.kevin.kevawale.domain.usecase.ObserveEngagementUseCase
import dev.kevin.kevawale.domain.usecase.RecordVictoryUseCase
import dev.kevin.kevawale.domain.usecase.ResetProgressUseCase
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EngagementSaveTest {
    private val day = DailyPuzzles.FIRST_DAY + 9
    private val full = Engagement(4, 9, day, DailyRecord(day, 2, true), 11, 17)

    private fun parse(json: String): JsonObject = VersionedSave.JSON.parseToJsonElement(json).jsonObject

    @Test
    fun `le suivi survit a un aller-retour par la sauvegarde`() {
        assertEquals(full, EngagementFormat.sanitize(parse(EngagementFormat.encode(full))))
        val empty = Engagement()
        assertEquals(empty, EngagementFormat.sanitize(parse(EngagementFormat.encode(empty))))
        assertEquals(empty, EngagementFormat.default())
        assertTrue(EngagementFormat.migrations.isEmpty())
    }

    @Test
    fun `une sauvegarde abimee est nettoyee champ par champ`() {
        val raw =
            parse("""{"version":1,"streak":"x","bestStreak":-4,"lastDay":1.5,"daily":{"day":-2},"puzzlesSolved":3.4,"victories":null}""")
        assertEquals(Engagement(puzzlesSolved = 3), EngagementFormat.sanitize(raw))
        val odd = parse("""{"streak":5,"bestStreak":2,"lastDay":20790,"daily":{"day":20790,"tries":"a","solved":"oui"},"victories":7}""")
        assertEquals(Engagement(5, 5, 20_790, DailyRecord(20_790, 0, false), 0, 7), EngagementFormat.sanitize(odd))
        assertNull(EngagementFormat.sanitize(parse("""{"daily":4}""")).daily)
    }

    @Test
    fun `le depot ecrit le suivi et le relit au demarrage suivant`() {
        val store = MemoryStore()
        val repo = EngagementRepositoryImpl(store)
        assertEquals(Engagement(), repo.engagement.value)
        assertTrue(repo.update { full })
        assertEquals(full, EngagementRepositoryImpl(store).engagement.value)
        // Fichier principal abîmé : la copie de secours (version précédente) reprend la main.
        repo.update { it.copy(victories = 18) }
        store.write(ENGAGEMENT_KEY, "{cassé")
        assertEquals(17, EngagementRepositoryImpl(store).engagement.value.victories)
        repo.reset()
        assertEquals(Engagement(), repo.engagement.value)
        assertEquals(Engagement(), EngagementRepositoryImpl(store).engagement.value)
    }

    @Test
    fun `trouver le coup du jour prolonge la serie et le rater compte une tentative`() {
        val repo = FakeEngagementRepository()
        val clock = { day }
        val puzzle = GetDailyPuzzleUseCase(clock)()
        assertEquals(day, puzzle.day)
        val attempt = AttemptDailyPuzzleUseCase(repo, clock)
        val status = GetDailyStatusUseCase(clock)
        val wrong = Awale.legalMoves(puzzle.state).first { it != puzzle.solution }
        assertFalse(attempt(puzzle, wrong).correct)
        assertEquals(1, status(repo.engagement.value).tries)
        assertFalse(status(repo.engagement.value).doneToday)
        assertTrue(attempt(puzzle, puzzle.solution).correct)
        val after = status(ObserveEngagementUseCase(repo)().value)
        assertTrue(after.doneToday)
        assertEquals(1, after.streak)
        assertEquals(3, after.nextMilestone)
        assertEquals(2, after.tries)
    }

    @Test
    fun `un coup du jour perime ne compte pas`() {
        val repo = FakeEngagementRepository()
        val old = DailyPuzzles.forDay(day - 1)
        assertTrue(AttemptDailyPuzzleUseCase(repo) { day }(old, old.solution).correct)
        assertEquals(Engagement(), repo.engagement.value)
    }

    @Test
    fun `les victoires s'additionnent et tout s'efface avec la progression`() {
        val engagement = FakeEngagementRepository()
        val progress = FakeProgressRepository()
        assertEquals(1, RecordVictoryUseCase(engagement)())
        assertEquals(2, RecordVictoryUseCase(engagement)())
        val seen = MarkTutorialSeenUseCase(progress)
        assertTrue(seen())
        assertTrue(progress.progress.value.tutorialSeen)
        val writes = progress.writes
        assertTrue(seen())
        assertEquals(writes, progress.writes)
        ResetProgressUseCase(progress, engagement)()
        assertEquals(1, engagement.resets)
        assertFalse(progress.progress.value.tutorialSeen)
    }
}
