package dev.kevin.kevawale.domain.model

/** Un objectif d'étoile, évalué à la fin d'une partie gagnée. */
sealed interface StarGoal {
    data object Win : StarGoal

    data class Margin(
        val min: Int,
    ) : StarGoal

    /** Sans conseil ni retour en arrière. */
    data object Pure : StarGoal

    data class Fast(
        val maxPlies: Int,
    ) : StarGoal

    data class Clean(
        val maxConceded: Int,
    ) : StarGoal
}

/** Un Maître de la Route des Maîtres. */
data class Master(
    val id: String,
    val index: Int,
    val name: String,
    val title: String,
    val place: String,
    /** Couleur d'accent de l'étape (ARGB). */
    val accent: Long,
    val portrait: String,
    val profile: AiProfile,
    /** Qui commence : le joueur (Sud) ou le Maître (Nord). */
    val starter: Player,
    val intro: String,
    val lesson: String,
    val onWin: String,
    val onLose: String,
    val stars: List<StarGoal>,
)

/** Bilan d'une partie, pour l'attribution des étoiles. */
data class GameReport(
    val won: Boolean,
    val myScore: Int,
    val theirScore: Int,
    val plies: Int,
    val usedAssist: Boolean,
)
