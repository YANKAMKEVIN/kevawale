package dev.kevin.kevawale.presentation

import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.feedback.Sounds
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppControllerTest {
    private val repo = FakeProgressRepository()
    private val sounds = RecordingSounds()
    private val controller = AppController(ObserveProgressUseCase(repo), feedbackFor(repo, sounds), sounds)

    @Test
    fun `charge toute la banque de sons - un fichier manquant n'empeche rien`() =
        runTest {
            controller.loadSounds { path ->
                if (path.endsWith("${Sounds.VICTORY}.wav")) error("absent") else path.encodeToByteArray()
            }
            assertTrue(controller.isLoaded)
            assertEquals(Sounds.ALL.size - 1, sounds.loaded.size)
            assertEquals("files/sons/prise.wav", sounds.loaded[Sounds.PICK]?.decodeToString())
        }

    @Test
    fun `la musique suit le reglage de volume et se coupe a zero`() =
        runTest(UnconfinedTestDispatcher()) {
            val job = launch { controller.followMusic() }
            assertEquals(Sounds.MUSIC, sounds.looping?.first)
            repo.update { it.copy(settings = it.settings.copy(music = 0.0)) }
            assertNull(sounds.looping)
            repo.update { it.copy(settings = it.settings.copy(music = 0.3)) }
            assertEquals(0.3f, sounds.looping?.second)
            job.cancel()
        }

    @Test
    fun `l'arriere-plan suspend le son`() {
        controller.onBackground(true)
        assertTrue(sounds.suspended)
        controller.onBackground(false)
        assertEquals(false, sounds.suspended)
        controller.uiTap()
        assertEquals(Sounds.UI, sounds.played.last())
    }

    @Test
    fun `au premier lancement - un nouveau venu joue tout de suite sa premiere partie`() {
        val nav = AppNavigator()
        controller.openFirstGame(nav, AppConfig())
        assertEquals(Route.Game(GameLaunch.FirstGame), nav.current)
        // Une seule fois par lancement : revenu à l'accueil, il y reste.
        nav.home()
        controller.openFirstGame(nav, AppConfig())
        assertEquals(Route.Title, nav.current)
    }

    @Test
    fun `un joueur qui a deja joue - ou un parcours automatise - arrive sur l'accueil`() {
        val nav = AppNavigator()
        controller.openFirstGame(nav, AppConfig(skipIntro = true))
        assertEquals(Route.Title, nav.current)

        val known = FakeProgressRepository(Progress(tutorialSeen = true))
        val other = AppController(ObserveProgressUseCase(known), feedbackFor(known, sounds), sounds)
        other.openFirstGame(nav, AppConfig())
        assertEquals(Route.Title, nav.current)
    }
}
