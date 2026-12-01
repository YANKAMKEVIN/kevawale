package dev.kevin.kevawale.presentation.campaign

import dev.kevin.kevawale.domain.model.StarGoal

data class MasterCardUiState(
    val id: String,
    val index: Int,
    val name: String,
    val title: String,
    val place: String,
    val portrait: String,
    val accent: Long,
    val isUnlocked: Boolean,
    val stars: List<Boolean>,
)

data class CampaignUiState(
    val masters: List<MasterCardUiState> = emptyList(),
    val totalStars: Int = 0,
    val maxStars: Int = 0,
)

sealed interface CampaignEvent {
    data class MasterClicked(
        val id: String,
    ) : CampaignEvent

    data object BackClicked : CampaignEvent
}

/** Fiche d'un Maître avant le défi. Les objectifs d'étoile restent typés : l'écran en tire leurs libellés traduits. */
data class MasterIntroUiState(
    val id: String,
    val index: Int,
    val name: String,
    val title: String,
    val place: String,
    val portrait: String,
    val accent: Long,
    val intro: String,
    val lesson: String,
    val goals: List<StarGoal>,
    val stars: List<Boolean>,
    val youStart: Boolean,
    /** Une nouvelle partie effacerait celle en cours : on demande confirmation. */
    val isReplaceConfirmVisible: Boolean = false,
)

sealed interface MasterIntroEvent {
    data object ChallengeClicked : MasterIntroEvent

    data object BackClicked : MasterIntroEvent

    data object ReplaceConfirmed : MasterIntroEvent

    data object ReplaceDismissed : MasterIntroEvent
}
