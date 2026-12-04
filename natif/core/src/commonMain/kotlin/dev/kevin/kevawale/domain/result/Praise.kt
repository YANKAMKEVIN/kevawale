package dev.kevin.kevawale.domain.result

import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.engagement.Ranks
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.NextReward
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.StarGoal
import dev.kevin.kevawale.domain.rules.Awale

/** Titres de victoire : le mot change selon la manière dont la partie a été gagnée. */
enum class VictoryTitle { SHUTOUT, RAID, ROYAL, FULL_STORE, SURE_HAND, FLAWLESS, PHOTO_FINISH, ON_THE_WIRE, FINE_HARVEST, WELL_SOWN }

/** L'exploit de la partie, nommé dans la phrase sous le titre. */
sealed interface Feat {
    /** L'adversaire n'a presque rien pris. */
    data class Shutout(
        val conceded: Int,
    ) : Feat

    data class Margin(
        val seeds: Int,
    ) : Feat

    /** Une capture d'un seul coup, particulièrement grosse. */
    data class BigCapture(
        val seeds: Int,
    ) : Feat

    /** Ni conseil ni retour en arrière. */
    data object Pure : Feat

    data class Narrow(
        val seeds: Int,
    ) : Feat

    data object Plain : Feat
}

/** Pourquoi la partie a été perdue, en une phrase utile pour la suivante. */
sealed interface DefeatNote {
    data class Close(
        val missing: Int,
    ) : DefeatNote

    /** Une seule capture adverse a fait la différence. */
    data class BigCapture(
        val seeds: Int,
    ) : DefeatNote

    data class Outpaced(
        val missing: Int,
    ) : DefeatNote

    data object Resigned : DefeatNote
}

/** Ce qu'une partie terminée raconte. */
data class MatchInsights(
    val myScore: Int,
    val theirScore: Int,
    val myBest: Int,
    val theirBest: Int,
    val usedAssist: Boolean,
    val plies: Int,
) {
    val margin: Int get() = myScore - theirScore
}

/** Choix du titre, de la phrase et de la prochaine récompense d'une fin de partie. */
object Praise {
    private const val SHUTOUT_MAX = 5
    private const val BIG_MARGIN = 10
    private const val BIG_CAPTURE = 6
    private const val NARROW_MAX = 3
    private const val CLOSE_MAX = 4

    fun insights(match: Match): MatchInsights {
        val mine = match.results.filter { Awale.owner(it.from) == Player.SOUTH }.maxOfOrNull { it.gain } ?: 0
        val theirs = match.results.filter { Awale.owner(it.from) == Player.NORTH }.maxOfOrNull { it.gain } ?: 0
        return MatchInsights(match.state.scores[0], match.state.scores[1], mine, theirs, match.usedAssist, match.plies)
    }

    fun feat(i: MatchInsights): Feat =
        when {
            i.theirScore <= SHUTOUT_MAX -> Feat.Shutout(i.theirScore)
            i.margin >= BIG_MARGIN -> Feat.Margin(i.margin)
            i.myBest >= BIG_CAPTURE -> Feat.BigCapture(i.myBest)
            i.margin <= NARROW_MAX -> Feat.Narrow(i.margin)
            !i.usedAssist -> Feat.Pure
            else -> Feat.Plain
        }

    /** Deux titres par exploit : le nombre de coups choisit lequel, pour que le mot change d'une partie à l'autre. */
    fun title(i: MatchInsights): VictoryTitle {
        val pair =
            when (feat(i)) {
                is Feat.Shutout -> VictoryTitle.SHUTOUT to VictoryTitle.RAID
                is Feat.Margin -> VictoryTitle.ROYAL to VictoryTitle.FULL_STORE
                is Feat.BigCapture -> VictoryTitle.RAID to VictoryTitle.FULL_STORE
                is Feat.Narrow -> VictoryTitle.PHOTO_FINISH to VictoryTitle.ON_THE_WIRE
                Feat.Pure -> VictoryTitle.SURE_HAND to VictoryTitle.FLAWLESS
                Feat.Plain -> VictoryTitle.FINE_HARVEST to VictoryTitle.WELL_SOWN
            }
        return if ((i.plies / 2) % 2 == 0) pair.first else pair.second
    }

    fun defeat(
        i: MatchInsights,
        reason: EndReason,
    ): DefeatNote {
        val missing = (Awale.WIN_SCORE - i.myScore).coerceAtLeast(1)
        return when {
            reason == EndReason.RESIGN -> DefeatNote.Resigned
            missing <= CLOSE_MAX -> DefeatNote.Close(missing)
            i.theirBest >= BIG_CAPTURE -> DefeatNote.BigCapture(i.theirBest)
            else -> DefeatNote.Outpaced(missing)
        }
    }

    /**
     * La prochaine récompense à montrer au moment de la victoire : une étoile encore à gagner contre ce
     * Maître, sinon le rang suivant, sinon un niveau plus fort en partie rapide.
     */
    fun nextReward(
        match: Match,
        goals: List<StarGoal>,
        stars: List<Boolean>,
        victories: Int,
    ): NextReward? {
        if (match.mode == MatchMode.DUO || match.mode == MatchMode.ONLINE) return null
        goals.zip(stars).firstOrNull { !it.second }?.let { return NextReward.Star(it.first) }
        Ranks.next(victories)?.let { return NextReward.RankUp(it.first, it.second) }
        return AiLevels.ALL.firstOrNull { it.id == match.level + 1 }?.takeIf { match.mode == MatchMode.QUICK }?.let {
            NextReward.Harder(it.id, it.name)
        }
    }
}
