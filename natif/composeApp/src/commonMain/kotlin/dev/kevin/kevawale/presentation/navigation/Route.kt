package dev.kevin.kevawale.presentation.navigation

import dev.kevin.kevawale.domain.model.Player

/** Comment une partie démarre. */
sealed interface GameLaunch {
    data class Campaign(
        val masterId: String,
    ) : GameLaunch

    data class Quick(
        val level: Int,
        val starter: Player,
    ) : GameLaunch

    data object Duo : GameLaunch

    /** Contre un ami sur son téléphone : la partie est celle du salon ouvert. */
    data object Online : GameLaunch

    /** Reprend la partie enregistrée. */
    data object Resume : GameLaunch

    /** Première partie : un adversaire facile, les règles apprises en jouant. */
    data object FirstGame : GameLaunch
}

/** Les écrans du jeu. */
sealed interface Route {
    data object Title : Route

    data object Campaign : Route

    data class MasterIntro(
        val masterId: String,
    ) : Route

    data object Quick : Route

    /** « À deux » : sur ce téléphone, ou chacun sur le sien avec un code de salon. */
    data object TwoPlayers : Route

    data object Rules : Route

    data object Settings : Route

    data class Game(
        val launch: GameLaunch,
    ) : Route

    data object Ending : Route

    /** Le coup du jour. */
    data object Daily : Route
}

/** Une entrée de la pile : un écran et son identifiant unique (durée de vie de ses ViewModels). */
data class Entry(
    val id: Long,
    val route: Route,
)
