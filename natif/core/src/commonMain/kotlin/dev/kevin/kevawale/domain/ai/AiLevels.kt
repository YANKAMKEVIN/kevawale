package dev.kevin.kevawale.domain.ai

import dev.kevin.kevawale.domain.model.AiLevel
import dev.kevin.kevawale.domain.model.AiProfile

/** Les six niveaux de difficulté proposés en partie rapide (mêmes réglages que la version web). */
object AiLevels {
    val ALL: List<AiLevel> =
        listOf(
            AiLevel(1, "Novice", "Découvre les semailles, joue souvent au hasard.", AiProfile(1, 0, 2.5, 0.45, 0.2, 0.2)),
            AiLevel(2, "Apprenti", "Saisit les captures faciles, oublie de se protéger.", AiProfile(2, 0, 1.2, 0.15, 0.3, 0.3)),
            AiLevel(3, "Habitué", "Voit deux coups d’avance. Un bon partenaire du soir.", AiProfile(4, 0, 0.6, 0.04, 0.4, 0.5)),
            AiLevel(4, "Expert", "Calcule les rafles et prépare ses greniers.", AiProfile(6, 400, 0.25, 0.0, 0.5, 0.7)),
            AiLevel(5, "Maître", "Lit la partie loin devant. Peu d’erreurs.", AiProfile(9, 700, 0.05, 0.0, 0.6, 0.8)),
            AiLevel(6, "Grand Maître", "Calcul profond, aucune pitié.", AiProfile(20, 1200, 0.0, 0.0, 0.6, 0.9)),
        )

    /** Profil du conseil donné au joueur : recherche solide et rapide, sans personnalité. */
    val HINT = AiProfile(depth = 10, timeMs = 400, noise = 0.0, blunder = 0.0, hoard = 0.6, pressure = 0.8)

    fun level(id: Int): AiLevel = ALL.firstOrNull { it.id == id } ?: ALL[2]
}
