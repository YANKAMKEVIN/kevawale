package dev.kevin.kevawale.domain.model

/** Réglages d'un adversaire artificiel. */
data class AiProfile(
    /** Profondeur maximale (demi-coups). */
    val depth: Int,
    /** Budget de temps en ms pour l'approfondissement itératif (0 = profondeur fixe). */
    val timeMs: Int,
    /** Bruit ajouté aux évaluations à la racine (en graines). Rend l'adversaire humain. */
    val noise: Double,
    /** Probabilité de jouer un coup au hasard (bévue). */
    val blunder: Double,
    /** Style : poids des graines dans son propre camp (réserve). */
    val hoard: Double,
    /** Style : poids de la vulnérabilité adverse (cases à 1 ou 2 graines). */
    val pressure: Double,
)

/** Un niveau de partie rapide. */
data class AiLevel(
    val id: Int,
    val name: String,
    val blurb: String,
    val profile: AiProfile,
)
