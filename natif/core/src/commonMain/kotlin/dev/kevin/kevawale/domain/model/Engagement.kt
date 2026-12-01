package dev.kevin.kevawale.domain.model

/** Le coup du jour tel que le joueur l'a tenté. */
data class DailyRecord(
    /** Jour (nombre de jours depuis le 1er janvier 1970, heure locale). */
    val day: Long,
    val tries: Int,
    val solved: Boolean,
)

/**
 * Ce qui donne envie de revenir : série quotidienne, coup du jour, rang du joueur.
 * Gardé à part de la progression (qui reste identique à celle du jeu web).
 */
data class Engagement(
    /** Jours d'affilée où le coup du jour a été trouvé. */
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** Dernier jour où le coup du jour a été trouvé. */
    val lastDay: Long? = null,
    val daily: DailyRecord? = null,
    val puzzlesSolved: Int = 0,
    /** Victoires contre l'ordinateur, tous modes confondus (fait monter le rang). */
    val victories: Int = 0,
)

/** Le coup du jour : une position où Sud doit trouver la plus grosse capture. Le même pour tout le monde. */
data class DailyPuzzle(
    val day: Long,
    /** Numéro affiché (« Coup du jour n° 12 »). */
    val number: Int,
    val state: GameState,
    val solution: Int,
    val gain: Int,
)

/** Réponse à une tentative sur le coup du jour. */
data class DailyVerdict(
    val correct: Boolean,
    /** Graines que prend le coup tenté. */
    val gain: Int,
    val best: Int,
)

/** Un rang du joueur, gagné à force de victoires. */
enum class Rank(
    val victories: Int,
) {
    SEED(0),
    SOWER(3),
    HARVESTER(8),
    KEEPER(15),
    ELDER(25),
    SAGE(40),
    GOLDEN(60),
}

/** La prochaine récompense, annoncée à l'avance. */
sealed interface NextReward {
    /** Une étoile reste à gagner contre ce Maître. */
    data class Star(
        val goal: StarGoal,
    ) : NextReward

    /** Encore `remaining` victoires avant le rang suivant. */
    data class RankUp(
        val rank: Rank,
        val remaining: Int,
    ) : NextReward

    /** Un niveau plus fort attend le joueur. */
    data class Harder(
        val level: Int,
        val name: String,
    ) : NextReward
}
