package dev.kevin.kevawale.presentation

import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.feedback.GameFeedback
import dev.kevin.kevawale.presentation.feedback.Sounds
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Vie de l'appli hors écrans : charge la banque de sons, suit le volume de la musique,
 * coupe le son quand l'appli passe en arrière-plan.
 */
class AppController(
    private val observeProgress: ObserveProgressUseCase,
    private val feedback: GameFeedback,
    private val sounds: SoundPlayer,
) {
    var isLoaded: Boolean = false
        private set

    private var introChecked = false

    /** Charge les sons (un fichier illisible est ignoré : le jeu reste jouable en silence). */
    suspend fun loadSounds(read: suspend (path: String) -> ByteArray) {
        val bank = LinkedHashMap<String, ByteArray>()
        for (name in Sounds.ALL) {
            try {
                bank[name] = read(soundPath(name))
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                println("Son introuvable : $name (${e.message})")
            }
        }
        sounds.load(bank)
        isLoaded = true
    }

    /** Lance la musique et la suit au gré des réglages (suspend tant que l'appli vit). */
    suspend fun followMusic() {
        observeProgress()
            .map { it.settings.music }
            .distinctUntilChanged()
            .collect { feedback.music() }
    }

    /**
     * Premier lancement : pas d'écran titre, on joue tout de suite la première partie guidée.
     * Ne s'applique qu'une fois par lancement, et jamais à un joueur qui a déjà une progression.
     */
    fun openFirstGame(
        navigator: AppNavigator,
        config: AppConfig,
    ) {
        if (introChecked) return
        introChecked = true
        if (!config.skipIntro && Campaign.isNewcomer(observeProgress().value)) navigator.open(Route.Game(GameLaunch.FirstGame))
    }

    fun onBackground(background: Boolean) = feedback.suspend(background)

    fun uiTap() = feedback.ui()

    companion object {
        fun soundPath(name: String) = "files/sons/$name.wav"
    }
}
