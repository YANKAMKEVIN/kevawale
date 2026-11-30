package dev.kevin.kevawale.presentation.title

data class TitleUiState(
    val canResume: Boolean = false,
    /** Étoiles gagnées sur la Route des Maîtres (affichées sur le bouton dès la première). */
    val stars: Int = 0,
    val version: String = "",
)

sealed interface TitleEvent {
    data object ResumeClicked : TitleEvent

    data object CampaignClicked : TitleEvent

    data object QuickClicked : TitleEvent

    data object DuoClicked : TitleEvent

    data object RulesClicked : TitleEvent

    data object SettingsClicked : TitleEvent
}
