package dev.kevin.kevawale.presentation.title

import dev.kevin.kevawale.domain.campaign.TitleCloth
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.Rank

/** Ce que fait le gros bouton de l'accueil : toujours la suite la plus naturelle pour ce joueur. */
sealed interface PrimaryAction {
    /** Nouveau venu : la première partie guidée. */
    data object FirstGame : PrimaryAction

    data object Resume : PrimaryAction

    /** Le prochain Maître à défier sur la Route. */
    data class Challenge(
        val masterId: String,
        val name: String,
    ) : PrimaryAction

    /** Toutes les étoiles sont gagnées : on rejoue où l'on veut. */
    data object Campaign : PrimaryAction
}

/** Le coup du jour et la série, tels que l'accueil les annonce. */
data class DailyUiSummary(
    val number: Int = 1,
    val streak: Int = 0,
    val doneToday: Boolean = false,
    /** Prochain palier de série, annoncé à l'avance. */
    val nextMilestone: Int? = null,
)

data class TitleUiState(
    val primary: PrimaryAction = PrimaryAction.FirstGame,
    val canResume: Boolean = false,
    /** Étoiles gagnées sur la Route des Maîtres (affichées sur le bouton dès la première). */
    val stars: Int = 0,
    val version: String = "",
    val daily: DailyUiSummary = DailyUiSummary(),
    val rank: Rank = Rank.SEED,
    /** Les bandes cousues sur le pagne de l'accueil, tirées de la sauvegarde. */
    val cloth: TitleCloth.Cloth = TitleCloth.of(Progress()),
)

sealed interface TitleEvent {
    /** Le gros bouton. */
    data object PlayClicked : TitleEvent

    data object ResumeClicked : TitleEvent

    data object CampaignClicked : TitleEvent

    data object QuickClicked : TitleEvent

    data object DuoClicked : TitleEvent

    data object DailyClicked : TitleEvent

    data object RulesClicked : TitleEvent

    data object SettingsClicked : TitleEvent
}
