package dev.kevin.kevawale.domain.usecase

import dev.kevin.kevawale.domain.engagement.DailyPuzzles
import dev.kevin.kevawale.domain.engagement.DayClock
import dev.kevin.kevawale.domain.engagement.Streaks
import dev.kevin.kevawale.domain.model.DailyPuzzle
import dev.kevin.kevawale.domain.model.DailyVerdict
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.repository.EngagementRepository
import dev.kevin.kevawale.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveEngagementUseCase(
    private val repo: EngagementRepository,
) {
    operator fun invoke(): StateFlow<Engagement> = repo.engagement
}

/** Le coup du jour d'aujourd'hui (le même pour tous les joueurs). */
class GetDailyPuzzleUseCase(
    private val clock: DayClock,
) {
    operator fun invoke(): DailyPuzzle = DailyPuzzles.forDay(clock.today())
}

/** Où en est la série aujourd'hui. */
data class DailyStatus(
    /** Numéro du coup du jour. */
    val number: Int,
    val streak: Int,
    val doneToday: Boolean,
    val tries: Int,
    /** Prochain palier de série, annoncé à l'avance. */
    val nextMilestone: Int?,
)

class GetDailyStatusUseCase(
    private val clock: DayClock,
) {
    operator fun invoke(e: Engagement): DailyStatus {
        val today = clock.today()
        val streak = Streaks.current(e, today)
        return DailyStatus(
            DailyPuzzles.number(today),
            streak,
            Streaks.doneToday(e, today),
            Streaks.triesToday(e, today),
            Streaks.nextMilestone(streak),
        )
    }
}

/** Tente le coup du jour : le juge, compte la tentative et prolonge la série s'il est trouvé. */
class AttemptDailyPuzzleUseCase(
    private val repo: EngagementRepository,
    private val clock: DayClock,
) {
    operator fun invoke(
        puzzle: DailyPuzzle,
        pit: Int,
    ): DailyVerdict {
        val verdict = DailyPuzzles.judge(puzzle, pit)
        val today = clock.today()
        if (puzzle.day == today) repo.update { Streaks.attempt(it, today, verdict.correct) }
        return verdict
    }
}

/** Compte une victoire contre l'ordinateur (fait monter le rang) et renvoie le nouveau total. */
class RecordVictoryUseCase(
    private val repo: EngagementRepository,
) {
    operator fun invoke(): Int {
        repo.update { it.copy(victories = it.victories + 1) }
        return repo.engagement.value.victories
    }
}

/** La première partie guidée a commencé : on ne la reproposera plus d'office. */
class MarkTutorialSeenUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): Boolean = repo.progress.value.tutorialSeen || repo.update { it.copy(tutorialSeen = true) }
}
