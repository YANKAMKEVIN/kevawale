package dev.kevin.kevawale.presentation

/** Réglages de lancement. Les parcours automatisés lancent le jeu en mode rapide, IA plafonnée. */
data class AppConfig(
    /** Animations instantanées et aucune attente artificielle. */
    val fast: Boolean = false,
    /** Si > 0, profondeur maximale de l'IA adverse (et bévues fréquentes). */
    val aiCap: Int = 0,
    val version: String = "",
    /** Parcours automatisés : ne lance pas d'office la première partie guidée. */
    val skipIntro: Boolean = false,
    /** Décalage du fuseau horaire du joueur, en secondes (pour le coup du jour et la série). */
    val utcOffsetSeconds: () -> Int = { 0 },
)
