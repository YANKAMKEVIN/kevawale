package dev.kevin.kevawale.domain.campaign

import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.model.Progress

/**
 * Le pagne de l'accueil : les bandes cousues, dans l'ordre, et ce qu'elles disent. Rien d'inventé :
 * la partie en cours, l'étape de la Route, les étoiles viennent de la sauvegarde. Le verbe du jeu est
 * « Semer ». Fonction pure : les écrans n'y ajoutent que les mots.
 */
object TitleCloth {
    /** Ce que fait une bande. */
    enum class Kind {
        /** Reprendre la partie gardée sur la natte. */
        RESUME,

        /** Première partie, guidée, contre le premier Maître. */
        FIRST_GAME,

        /** Semer : défier le Maître de l'étape en cours. */
        SOW,

        /** Ouvrir la Route des Maîtres. */
        ROUTE,
        QUICK,
        DUO,
    }

    /** Une bande : son rôle, si c'est la bande claire (une seule), et ses graines brodées (1 à 4). */
    data class Band(
        val kind: Kind,
        val main: Boolean,
        val seeds: Int,
    )

    /** L'étape de la Route où en est le joueur. */
    data class Stage(
        val number: Int,
        val total: Int,
        val masterId: String,
        val name: String,
        val place: String,
    )

    data class Cloth(
        val bands: List<Band>,
        val stage: Stage,
        val stars: Int,
        /** Nombre de forces d'adversaire en partie rapide. */
        val levels: Int,
    ) {
        val main: Band get() = bands.first { it.main }
    }

    /**
     * L'étape en cours : le Maître que le gros bouton propose de défier (le premier ouvert pas encore
     * battu, sinon le premier où il reste une étoile), sinon le dernier Maître ouvert.
     */
    fun stage(p: Progress): Stage {
        val m = Campaign.nextChallenge(p) ?: Campaign.unlockedMasters(p).lastOrNull() ?: Masters.ALL.first()
        return Stage(m.index, Masters.ALL.size, m.id, m.name, m.place)
    }

    fun of(p: Progress): Cloth {
        val main =
            when {
                p.current != null -> Kind.RESUME
                Campaign.isNewcomer(p) -> Kind.FIRST_GAME
                else -> Kind.SOW
            }
        val bands =
            listOf(
                Band(main, main = true, seeds = MAIN_SEEDS),
                Band(Kind.ROUTE, main = false, seeds = ROUTE_SEEDS),
                Band(Kind.QUICK, main = false, seeds = QUICK_SEEDS),
                Band(Kind.DUO, main = false, seeds = DUO_SEEDS),
            )
        return Cloth(bands, stage(p), Campaign.totalStars(p), AiLevels.ALL.size)
    }

    private const val MAIN_SEEDS = 4
    private const val ROUTE_SEEDS = 3
    private const val QUICK_SEEDS = 2
    private const val DUO_SEEDS = 3
}
