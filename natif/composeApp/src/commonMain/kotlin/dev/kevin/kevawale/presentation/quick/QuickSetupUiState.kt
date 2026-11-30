package dev.kevin.kevawale.presentation.quick

enum class StarterChoice { ME, OPPONENT, RANDOM }

data class LevelCardUiState(
    val id: Int,
    val name: String,
    val blurb: String,
    val wins: Int,
    val losses: Int,
    val draws: Int,
) {
    val hasRecord: Boolean get() = wins + losses + draws > 0
}

data class QuickSetupUiState(
    val levels: List<LevelCardUiState> = emptyList(),
    val selectedLevel: Int = DEFAULT_LEVEL,
    val starter: StarterChoice = StarterChoice.ME,
    /** Une nouvelle partie effacerait celle en cours : on demande confirmation. */
    val isReplaceConfirmVisible: Boolean = false,
) {
    companion object {
        const val DEFAULT_LEVEL = 3
    }
}

sealed interface QuickSetupEvent {
    data class LevelSelected(
        val id: Int,
    ) : QuickSetupEvent

    data class StarterSelected(
        val choice: StarterChoice,
    ) : QuickSetupEvent

    data object PlayClicked : QuickSetupEvent

    data object BackClicked : QuickSetupEvent

    data object ReplaceConfirmed : QuickSetupEvent

    data object ReplaceDismissed : QuickSetupEvent
}
