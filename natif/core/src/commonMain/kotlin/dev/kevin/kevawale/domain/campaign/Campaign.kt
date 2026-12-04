package dev.kevin.kevawale.domain.campaign

import dev.kevin.kevawale.domain.model.GameReport
import dev.kevin.kevawale.domain.model.Master
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.StarGoal
import dev.kevin.kevawale.domain.model.Tally

/** Ce qu'une partie de campagne a changé. */
data class CampaignUpdate(
    val stars: List<Boolean>,
    val newStars: List<Boolean>,
    val firstWin: Boolean,
    val unlocked: Master?,
    val completed: Boolean,
)

/** Règles de progression de la Route des Maîtres (étoiles, déblocages, fin). */
object Campaign {
    fun goalMet(
        goal: StarGoal,
        r: GameReport,
    ): Boolean {
        if (!r.won) return false
        return when (goal) {
            StarGoal.Win -> true
            is StarGoal.Margin -> r.myScore - r.theirScore >= goal.min
            StarGoal.Pure -> !r.usedAssist
            is StarGoal.Fast -> r.plies <= goal.maxPlies
            is StarGoal.Clean -> r.theirScore <= goal.maxConceded
        }
    }

    fun starsFor(
        m: Master,
        r: GameReport,
    ): List<Boolean> = m.stars.map { goalMet(it, r) }

    /** Un Maître est accessible si le précédent a été battu au moins une fois. */
    fun isUnlocked(
        index: Int,
        beaten: Set<String>,
    ): Boolean {
        if (index <= 1) return true
        val prev = Masters.ALL.getOrNull(index - 2) ?: return false
        return prev.id in beaten
    }

    fun beaten(p: Progress): Set<String> = p.campaign.filterValues { it.wins > 0 }.keys

    fun totalStars(p: Progress): Int = p.campaign.values.sumOf { r -> r.stars.count { it } }

    fun unlockedMasters(p: Progress): List<Master> {
        val b = beaten(p)
        return Masters.ALL.filter { isUnlocked(it.index, b) }
    }

    /** Le prochain défi à proposer : le premier Maître ouvert pas encore battu, sinon le premier où il reste une étoile. */
    fun nextChallenge(p: Progress): Master? {
        val open = unlockedMasters(p)
        val beaten = beaten(p)
        return open.firstOrNull { it.id !in beaten } ?: open.firstOrNull { m -> p.campaign[m.id]?.stars?.all { it } != true }
    }

    /** Vrai tant que le joueur n'a encore rien joué : on lui propose d'abord la première partie guidée. */
    fun isNewcomer(p: Progress): Boolean = !p.tutorialSeen && p.current == null && p.campaign.isEmpty() && p.quick.isEmpty() && p.duo == 0L

    fun complete(p: Progress): Boolean {
        val b = beaten(p)
        return Masters.ALL.all { it.id in b }
    }

    /** Enregistre une partie de campagne terminée : nouvelle progression et ce qui a changé. */
    fun record(
        p: Progress,
        masterId: String,
        r: GameReport,
    ): Pair<Progress, CampaignUpdate> {
        val m = requireNotNull(Masters.byId(masterId)) { "Maître inconnu : $masterId" }
        val rec = p.campaign[masterId] ?: MasterRecord()
        val wasComplete = complete(p)
        val before = unlockedMasters(p).size
        val stars = starsFor(m, r)
        val newStars = stars.mapIndexed { i, s -> s && !rec.stars[i] }
        val firstWin = r.won && rec.wins == 0
        val updated =
            rec.copy(
                wins = if (r.won) rec.wins + 1 else rec.wins,
                losses = if (r.won) rec.losses else rec.losses + 1,
                best = if (r.won) maxOf(rec.best, r.myScore - r.theirScore) else rec.best,
                stars = rec.stars.mapIndexed { i, s -> s || stars[i] },
            )
        val next = p.copy(campaign = p.campaign + (masterId to updated))
        val now = unlockedMasters(next)
        val unlocked = if (now.size > before) now.last() else null
        return next to CampaignUpdate(stars, newStars, firstWin, unlocked, !wasComplete && complete(next))
    }

    /** Compte une partie rapide (victoire, défaite ou nulle) pour le niveau donné. */
    fun recordQuick(
        p: Progress,
        level: Int,
        winner: Player?,
    ): Progress {
        val key = level.toString()
        return p.copy(quick = p.quick + (key to tallied(p.quick[key] ?: Tally(), winner)))
    }

    /** Ajoute une partie au bilan, vue de Sud : victoire, défaite ou nulle. */
    fun tallied(
        t: Tally,
        winner: Player?,
    ): Tally =
        when (winner) {
            Player.SOUTH -> t.copy(wins = t.wins + 1)
            Player.NORTH -> t.copy(losses = t.losses + 1)
            else -> t.copy(draws = t.draws + 1)
        }
}
