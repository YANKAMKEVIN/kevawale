package dev.kevin.kevawale.domain.usecase

import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.campaign.CampaignUpdate
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.GameReport
import dev.kevin.kevawale.domain.model.GameSettings
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.repository.EngagementRepository
import dev.kevin.kevawale.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveProgressUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): StateFlow<Progress> = repo.progress
}

/** Garde la partie en cours (liste de coups) pour la reprendre après fermeture ; l'oublie quand elle est finie. */
class SaveCurrentMatchUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(match: Match?): Boolean = repo.update { it.copy(current = match?.takeIf { m -> m.outcome == null }?.toSaved()) }
}

/** Reprend la partie enregistrée ; une partie incohérente est oubliée. */
class ResumeMatchUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): Match? {
        val saved = repo.progress.value.current ?: return null
        val match = Match.fromSaved(saved)
        if (match == null) repo.update { it.copy(current = null) }
        return match
    }
}

/** Bilan d'une partie terminée, une fois enregistrée. */
data class MatchSummary(
    val scores: List<Int>,
    val campaign: CampaignUpdate?,
)

/** Enregistre la fin d'une partie : étoiles de campagne, compteurs de partie rapide ou de duo, graines prises. */
class RecordMatchResultUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(match: Match): MatchSummary {
        val outcome = requireNotNull(match.outcome) { "Partie non terminée" }
        val scores = match.state.scores
        var update: CampaignUpdate? = null
        repo.update { p0 ->
            var p = p0.copy(current = null, seedsCaptured = p0.seedsCaptured + scores[0])
            when (match.mode) {
                MatchMode.CAMPAIGN -> {
                    val report = GameReport(outcome.winner == Player.SOUTH, scores[0], scores[1], match.plies, match.usedAssist)
                    val (next, u) = Campaign.record(p, requireNotNull(match.masterId), report)
                    p = next
                    update = u
                }
                MatchMode.QUICK -> p = Campaign.recordQuick(p, match.level, outcome.winner)
                MatchMode.DUO -> p = p.copy(duo = p.duo + 1)
            }
            p
        }
        return MatchSummary(scores, update)
    }
}

class UpdateSettingsUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(transform: (GameSettings) -> GameSettings): Boolean = repo.update { it.copy(settings = transform(it.settings)) }
}

class MarkEndingSeenUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): Boolean = repo.update { it.copy(endingSeen = true) }
}

class ResetProgressUseCase(
    private val repo: ProgressRepository,
    private val engagement: EngagementRepository,
) {
    operator fun invoke() {
        repo.reset()
        engagement.reset()
    }
}
