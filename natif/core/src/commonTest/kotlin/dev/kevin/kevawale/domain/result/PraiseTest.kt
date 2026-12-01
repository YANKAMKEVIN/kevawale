package dev.kevin.kevawale.domain.result

import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.NextReward
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Rank
import dev.kevin.kevawale.domain.model.StarGoal
import dev.kevin.kevawale.domain.rules.Awale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PraiseTest {
    private fun insights(
        mine: Int,
        theirs: Int,
        myBest: Int = 3,
        theirBest: Int = 3,
        assist: Boolean = true,
        plies: Int = 40,
    ) = MatchInsights(mine, theirs, myBest, theirBest, assist, plies)

    @Test
    fun `l'exploit nomme ce que le joueur a reussi`() {
        assertEquals(Feat.Shutout(4), Praise.feat(insights(25, 4)))
        assertEquals(Feat.Margin(12), Praise.feat(insights(26, 14)))
        assertEquals(Feat.BigCapture(7), Praise.feat(insights(25, 18, myBest = 7)))
        assertEquals(Feat.Narrow(2), Praise.feat(insights(25, 23)))
        assertEquals(Feat.Pure, Praise.feat(insights(25, 19, assist = false)))
        assertEquals(Feat.Plain, Praise.feat(insights(25, 19)))
    }

    @Test
    fun `le titre change d'une partie a l'autre et couvre huit mots au moins`() {
        val seen = HashSet<VictoryTitle>()
        for (plies in listOf(40, 42)) {
            seen += Praise.title(insights(25, 4, plies = plies))
            seen += Praise.title(insights(26, 14, plies = plies))
            seen += Praise.title(insights(25, 18, myBest = 7, plies = plies))
            seen += Praise.title(insights(25, 23, plies = plies))
            seen += Praise.title(insights(25, 19, assist = false, plies = plies))
            seen += Praise.title(insights(25, 19, plies = plies))
        }
        assertTrue(seen.size >= 8, "titres vus : $seen")
        assertEquals(VictoryTitle.entries.toSet(), seen)
        assertTrue(Praise.title(insights(25, 19, plies = 40)) != Praise.title(insights(25, 19, plies = 42)))
    }

    @Test
    fun `la defaite est expliquee`() {
        assertEquals(DefeatNote.Resigned, Praise.defeat(insights(3, 8), EndReason.RESIGN))
        assertEquals(DefeatNote.Close(2), Praise.defeat(insights(23, 25), EndReason.SCORE))
        assertEquals(DefeatNote.BigCapture(8), Praise.defeat(insights(12, 25, theirBest = 8), EndReason.SCORE))
        assertEquals(DefeatNote.Outpaced(13), Praise.defeat(insights(12, 25), EndReason.SCORE))
        assertEquals(DefeatNote.Close(1), Praise.defeat(insights(30, 31), EndReason.FAMINE))
    }

    @Test
    fun `le bilan retrouve la plus grosse prise de chaque camp`() {
        var m = Match.start(MatchMode.QUICK, Player.SOUTH, level = 1)
        var guard = 0
        while (m.outcome == null && guard++ < 400) m = m.apply(Awale.legalMoves(m.state).first())
        val i = Praise.insights(m)
        assertEquals(m.state.scores[0], i.myScore)
        assertEquals(m.state.scores[1], i.theirScore)
        assertEquals(i.myScore - i.theirScore, i.margin)
        assertEquals(m.results.filter { Awale.owner(it.from) == Player.SOUTH }.maxOf { it.gain }, i.myBest)
        assertEquals(m.results.filter { Awale.owner(it.from) == Player.NORTH }.maxOf { it.gain }, i.theirBest)
        assertEquals(0, Praise.insights(Match.start(MatchMode.DUO, Player.SOUTH)).myBest)
    }

    @Test
    fun `la prochaine recompense est une etoile puis puis un rang puis puis un niveau plus fort`() {
        val goals = listOf(StarGoal.Win, StarGoal.Margin(8), StarGoal.Pure)
        val campaign = Match.start(MatchMode.CAMPAIGN, Player.SOUTH, "ngo")
        assertEquals(NextReward.Star(StarGoal.Margin(8)), Praise.nextReward(campaign, goals, listOf(true, false, false), 1))
        assertEquals(NextReward.RankUp(Rank.SOWER, 2), Praise.nextReward(campaign, goals, listOf(true, true, true), 1))
        val quick = Match.start(MatchMode.QUICK, Player.SOUTH, level = 2)
        assertEquals(NextReward.RankUp(Rank.HARVESTER, 5), Praise.nextReward(quick, emptyList(), emptyList(), 3))
        assertEquals(NextReward.Harder(3, "Habitué"), Praise.nextReward(quick, emptyList(), emptyList(), 60))
        assertNull(Praise.nextReward(quick.copy(level = 6), emptyList(), emptyList(), 60))
        assertNull(Praise.nextReward(campaign, goals, listOf(true, true, true), 60))
        assertNull(Praise.nextReward(Match.start(MatchMode.DUO, Player.SOUTH), emptyList(), emptyList(), 0))
    }
}
