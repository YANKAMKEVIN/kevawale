package dev.kevin.kevawale.domain.model

enum class AnimSpeed(
    val code: String,
) {
    CALM("posee"),
    NORMAL("normale"),
    BRISK("vive"),
}

enum class MatchMode(
    val code: String,
) {
    CAMPAIGN("campagne"),
    QUICK("rapide"),
    DUO("duo"),

    /** Contre un ami sur son propre téléphone : jamais enregistrée en cours, l'adversaire est à distance. */
    ONLINE("en-ligne"),
    ;

    companion object {
        fun fromCode(code: String?): MatchMode? = entries.firstOrNull { it.code == code }
    }
}

data class GameSettings(
    val music: Double = 0.5,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
    val speed: AnimSpeed = AnimSpeed.NORMAL,
    /** Affiche l'aperçu du coup (case d'arrivée, captures) à l'appui. */
    val preview: Boolean = true,
)

data class MasterRecord(
    val stars: List<Boolean> = listOf(false, false, false),
    val wins: Int = 0,
    val losses: Int = 0,
    /** Meilleur écart de graines dans une victoire. */
    val best: Int = 0,
)

data class Tally(
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
)

/** Partie en cours, stockée sous forme de liste de coups (rejouée et validée au chargement). */
data class SavedMatch(
    val mode: MatchMode,
    val masterId: String?,
    val level: Int,
    val starter: Player,
    val moves: List<Int>,
    val usedAssist: Boolean,
)

/** Toute la progression du joueur. */
data class Progress(
    val campaign: Map<String, MasterRecord> = emptyMap(),
    val quick: Map<String, Tally> = emptyMap(),
    val duo: Long = 0,
    /** Le nom que ce joueur donne à ses amis en ligne (vide tant qu'il n'en a pas choisi). */
    val playerName: String = "",
    /** Bilan des parties en ligne, vu de ce téléphone. */
    val online: Tally = Tally(),
    val settings: GameSettings = GameSettings(),
    val tutorialSeen: Boolean = false,
    val endingSeen: Boolean = false,
    val current: SavedMatch? = null,
    /** Nombre total de graines capturées (statistique de vitrine). */
    val seedsCaptured: Long = 0,
    val writes: Long = 0,
)
