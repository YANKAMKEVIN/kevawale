package dev.kevin.kevawale.domain.coach

import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.rules.Awale
import kotlin.math.abs

/** Ce que la première partie apprend, une règle à la fois, par le geste. */
enum class CoachTopic { SOW, CAPTURE, GOAL }

/** Une leçon : son sujet et, s'il y a un geste à faire, la seule case à toucher. */
data class CoachTip(
    val topic: CoachTopic,
    val pit: Int?,
    val gain: Int = 0,
)

/**
 * Guide de la première partie : d'abord semer (une case éclairée, le reste éteint), puis capturer
 * dès qu'une prise se présente, enfin le but du jeu. Chaque leçon n'est donnée qu'une fois.
 */
object Coach {
    private const val CENTER = 2.5

    fun tip(
        state: GameState,
        seen: Set<CoachTopic>,
    ): CoachTip? {
        val moves = Awale.legalMoves(state)
        if (moves.isEmpty()) return null
        val gains = moves.associateWith { pit -> Awale.preview(state, pit)?.takeIf { !it.grandSlam }?.gain ?: 0 }
        val best = moves.maxWith(compareBy<Int> { gains.getValue(it) }.thenBy { -abs(it % Awale.PITS_PER_SIDE - CENTER) })
        return when {
            CoachTopic.SOW !in seen -> CoachTip(CoachTopic.SOW, best, gains.getValue(best))
            CoachTopic.CAPTURE !in seen && gains.getValue(best) > 0 -> CoachTip(CoachTopic.CAPTURE, best, gains.getValue(best))
            CoachTopic.GOAL !in seen -> CoachTip(CoachTopic.GOAL, null)
            else -> null
        }
    }

    /** Leçons acquises une fois le coup joué : le geste demandé a été fait, ou le but a été lu. */
    fun learned(
        tip: CoachTip?,
        seen: Set<CoachTopic>,
    ): Set<CoachTopic> = if (tip == null) seen else seen + tip.topic
}
