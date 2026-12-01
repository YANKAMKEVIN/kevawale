package dev.kevin.kevawale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevawale.di.appModules
import dev.kevin.kevawale.domain.repository.ProgressRepository
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau) : menus, Route des Maîtres, partie jouée au doigt
 * jusqu'au résultat, pause, retour au titre et reprise. Mode rapide, IA plafonnée.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, aiCap = 1, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private fun ComposeUiTest.waitTag(
        tag: String,
        timeout: Long = TIMEOUT,
    ) = waitUntil(timeoutMillis = timeout) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.playable(pit: Int) = SemanticsActions.OnClick in onNodeWithTag("case-$pit").fetchSemanticsNode().config

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** Joue au doigt la première case jouable ; vrai si un coup a été joué. */
    private fun ComposeUiTest.playOne(rows: IntRange): Boolean {
        for (i in rows) {
            val node = onNodeWithTag("case-$i")
            if (SemanticsActions.OnClick in node.fetchSemanticsNode().config) {
                node.performSemanticsAction(SemanticsActions.OnClick)
                return true
            }
        }
        return false
    }

    private fun ComposeUiTest.playUntilResult(rows: IntRange) {
        var moves = 0
        while (!exists("resultat") && moves < MAX_MOVES) {
            waitUntil(timeoutMillis = TIMEOUT) {
                exists("resultat") ||
                    rows.any { playable(it) }
            }
            if (playOne(rows)) moves++
            waitForIdle()
        }
        waitTag("resultat")
    }

    @Test
    fun `du titre a la fin d'une partie rapide, puis reprise d'une partie en cours`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("ecran-titre")
            onNodeWithTag("regles").performClick()
            waitTag("ecran-regles")
            onNodeWithTag("retour").performClick()
            waitTag("ecran-titre")

            // Route des Maîtres : seul le premier Maître est ouvert.
            onNodeWithTag("campagne").performClick()
            waitTag("maitre-ngo")
            onNodeWithTag("maitre-ekane").performClick()
            assertTrue(exists("ecran-campagne"))
            onNodeWithTag("maitre-ngo").performClick()
            waitTag("defier")
            onNodeWithTag("defier").performClick()
            waitTag("ecran-partie")
            waitTag("bandeau")

            // Quelques coups, puis on quitte : la partie est gardée.
            repeat(3) {
                waitUntil(timeoutMillis = TIMEOUT) { (0..5).any { playable(it) } }
                playOne(0..5)
                waitForIdle()
            }
            onNodeWithTag("menu").performClick()
            waitTag("quitter")
            onNodeWithTag("quitter").performClick()
            waitTag("reprendre")
            val saved =
                assertNotNull(
                    GlobalContext
                        .get()
                        .get<ProgressRepository>()
                        .progress.value.current,
                )
            assertTrue(saved.moves.size >= 6)

            // Une nouvelle partie demande confirmation avant d'effacer celle en cours.
            onNodeWithTag("duo").performClick()
            waitTag("confirmer-nouvelle-partie")
            onNodeWithTag("garder-partie").performClick()
            waitUntil(timeoutMillis = TIMEOUT) { !exists("confirmer-nouvelle-partie") }
            assertTrue(exists("ecran-titre"))

            // Reprise, puis partie jouée jusqu'au bout.
            onNodeWithTag("reprendre").performClick()
            waitTag("ecran-partie")
            playUntilResult(0..5)
            assertTrue(exists("verdict"))
            onNodeWithTag("menu-principal").performClick()
            waitTag("ecran-titre")
            assertEquals(
                null,
                GlobalContext
                    .get()
                    .get<ProgressRepository>()
                    .progress.value.current,
            )
            assertEquals(false, exists("reprendre"))
        }

    @Test
    fun `une partie a deux se joue des deux cotes du plateau`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("ecran-titre")
            onNodeWithTag("duo").performClick()
            waitTag("ecran-partie")
            playUntilResult(0..11)
            assertEquals(
                1L,
                GlobalContext
                    .get()
                    .get<ProgressRepository>()
                    .progress.value.duo,
            )
        }

    private companion object {
        const val TIMEOUT = 20_000L
        const val MAX_MOVES = 300
        val TEST_TIMEOUT = 5.minutes
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

@Composable
private fun TestHost(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, content = content)
}
