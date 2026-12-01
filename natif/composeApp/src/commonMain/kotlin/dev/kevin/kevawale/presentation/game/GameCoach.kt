package dev.kevin.kevawale.presentation.game

import dev.kevin.kevawale.domain.coach.CoachTip
import dev.kevin.kevawale.domain.coach.CoachTopic

/** Bandeau de la première partie : traduit la leçon du moment en ligne à afficher. */
object GameCoach {
    /**
     * @param tip leçon en cours (au tour du joueur seulement).
     * @param learned leçons déjà acquises.
     * @param human vrai quand le joueur a la main.
     * @param score graines au grenier du joueur.
     */
    fun line(
        tip: CoachTip?,
        learned: Set<CoachTopic>,
        human: Boolean,
        score: Int,
    ): CoachUiState =
        when {
            tip != null ->
                CoachUiState(
                    when (tip.topic) {
                        CoachTopic.SOW -> CoachLine.SOW
                        CoachTopic.CAPTURE -> CoachLine.CAPTURE
                        CoachTopic.GOAL -> CoachLine.GOAL
                    },
                    tip.pit,
                    tip.gain,
                    score,
                )
            !human && CoachTopic.GOAL !in learned -> CoachUiState(CoachLine.WATCH, score = score)
            else -> CoachUiState(CoachLine.PROGRESS, score = score)
        }
}
