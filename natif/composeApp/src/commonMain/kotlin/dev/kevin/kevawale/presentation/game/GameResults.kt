package dev.kevin.kevawale.presentation.game

import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.engagement.Ranks
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Outcome
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.result.Praise
import dev.kevin.kevawale.domain.usecase.MatchSummary

/** Fabrique l'écran de fin de partie : verdict, étoiles, exploit nommé, défaite expliquée, prochaine récompense. */
object GameResults {
    /**
     * @param victories total des victoires contre l'ordinateur, celle-ci comprise (`null` si elle ne compte pas :
     * défaite, nulle ou partie à deux).
     * @param ownedStars étoiles déjà acquises contre ce Maître, cette partie comprise.
     */
    fun build(
        match: Match,
        o: Outcome,
        summary: MatchSummary,
        sides: List<Side>,
        victories: Int?,
        ownedStars: List<Boolean>,
    ): ResultUiState {
        val master = Masters.byId(match.masterId)?.takeIf { match.mode == MatchMode.CAMPAIGN }
        val won = o.winner == Player.SOUTH
        val update = summary.campaign
        val solo = match.mode != MatchMode.DUO
        val kind = kindOf(o, solo)
        val insights = Praise.insights(match)
        val stars = update?.let { u -> master?.stars?.mapIndexed { i, g -> StarUiState(g, u.stars[i], u.newStars[i]) } }
        return ResultUiState(
            kind = kind,
            winner = o.winner?.let { sides[it.index].label },
            scores = summary.scores,
            names = sides.map { it.label },
            reason = o.reason,
            opponent = sides[1].takeIf { solo }?.let { OpponentUiState(it.label, it.portrait, it.accent) },
            stars = stars,
            quote = master?.let { if (won) it.onWin else it.onLose },
            unlockedPlace = update?.unlocked?.place,
            hasNext = update?.completed == true || (master != null && won && Masters.ALL.getOrNull(master.index) != null),
            nextIsEnding = update?.completed == true,
            celebrate = won || kind == ResultKind.DUO_WIN,
            praise = if (kind == ResultKind.VICTORY) PraiseUiState(Praise.title(insights), Praise.feat(insights)) else null,
            defeat = if (kind == ResultKind.DEFEAT) Praise.defeat(insights, o.reason) else null,
            reward =
                if (kind == ResultKind.VICTORY && victories != null) {
                    Praise.nextReward(match, master?.stars.orEmpty(), ownedStars, victories)
                } else {
                    null
                },
            promotedTo = victories?.takeIf { Ranks.promoted(it) }?.let { Ranks.of(it) },
        )
    }

    private fun kindOf(
        o: Outcome,
        solo: Boolean,
    ): ResultKind =
        when {
            o.winner == null -> ResultKind.DRAW
            !solo -> ResultKind.DUO_WIN
            o.winner == Player.SOUTH -> ResultKind.VICTORY
            else -> ResultKind.DEFEAT
        }
}
