package dev.kevin.kevawale.domain.engagement

import dev.kevin.kevawale.domain.model.DailyRecord
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.model.Rank

/** Règles de la série quotidienne : elle grandit d'un jour à chaque coup du jour trouvé, et retombe après un jour manqué. */
object Streaks {
    /** Paliers de série annoncés à l'avance. */
    val MILESTONES = listOf(3, 7, 14, 30, 60, 100)

    /** Série encore vivante aujourd'hui (0 si un jour a été manqué). */
    fun current(
        e: Engagement,
        today: Long,
    ): Int {
        val last = e.lastDay ?: return 0
        return if (today - last in 0..1) e.streak else 0
    }

    /** Vrai si le coup du jour a déjà été trouvé aujourd'hui. */
    fun doneToday(
        e: Engagement,
        today: Long,
    ): Boolean = e.lastDay == today

    /** Tentatives déjà faites aujourd'hui. */
    fun triesToday(
        e: Engagement,
        today: Long,
    ): Int = e.daily?.takeIf { it.day == today }?.tries ?: 0

    /** Enregistre une tentative ; trouver le coup prolonge la série (une seule fois par jour). */
    fun attempt(
        e: Engagement,
        today: Long,
        correct: Boolean,
    ): Engagement {
        if (doneToday(e, today)) return e
        val record = DailyRecord(today, triesToday(e, today) + 1, correct)
        if (!correct) return e.copy(daily = record)
        val streak = current(e, today) + 1
        return e.copy(
            streak = streak,
            bestStreak = maxOf(e.bestStreak, streak),
            lastDay = today,
            daily = record,
            puzzlesSolved = e.puzzlesSolved + 1,
        )
    }

    /** Prochain palier à atteindre, ou `null` au-delà du dernier. */
    fun nextMilestone(streak: Int): Int? = MILESTONES.firstOrNull { it > streak }
}

/** Rangs du joueur : un nouveau titre toutes les quelques victoires contre l'ordinateur. */
object Ranks {
    fun of(victories: Int): Rank = Rank.entries.last { it.victories <= victories }

    /** Le rang suivant et le nombre de victoires qui manquent, ou `null` au sommet. */
    fun next(
        victories: Int,
    ): Pair<Rank, Int>? = Rank.entries.firstOrNull { it.victories > victories }?.let { it to it.victories - victories }

    /** Vrai si cette victoire vient de faire monter le joueur d'un rang. */
    fun promoted(victories: Int): Boolean = victories > 0 && Rank.entries.any { it.victories == victories }
}
