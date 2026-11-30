package dev.kevin.kevawale.domain.model

/**
 * Une position. Cases 0..5 au Sud (de gauche à droite), 6..11 au Nord (de droite à gauche vu du Sud) ;
 * on sème dans le sens croissant des indices.
 */
data class GameState(
    val pits: List<Int>,
    val scores: List<Int>,
    val turn: Player,
    /** Demi-coups joués depuis la dernière capture. */
    val quiet: Int,
    val ply: Int,
) {
    fun score(p: Player): Int = scores[p.index]
}

data class Capture(
    val pit: Int,
    val seeds: Int,
)

enum class EndReason(
    val code: String,
) {
    SCORE("score"),
    FAMINE("famine"),
    STALLED("bloque"),
    RESIGN("abandon"),
}

/** Fin de partie : gagnant (null pour une nulle) et raison. */
data class Outcome(
    val winner: Player?,
    val reason: EndReason,
)

/** Ce qu'un coup a produit, utile pour l'animation et l'interface. */
data class MoveResult(
    val state: GameState,
    val from: Int,
    /** Les cases touchées, dans l'ordre, une entrée par graine semée. */
    val path: List<Int>,
    val captures: List<Capture>,
    /** Vrai si une capture a été annulée par la règle du grand chelem. */
    val grandSlam: Boolean,
    /** Graines ramassées en fin de partie (famine ou blocage), par joueur. */
    val sweep: List<Int>?,
    val outcome: Outcome?,
) {
    val gain: Int get() = captures.sumOf { it.seeds }
}

/** Aperçu d'un coup (sans le jouer) : case d'arrivée et captures. */
data class MovePreview(
    val last: Int,
    val gain: Int,
    val grandSlam: Boolean,
    val captured: List<Int>,
)
