package dev.kevin.kevawale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevawale.data.online.InMemoryRooms
import dev.kevin.kevawale.data.online.UnavailableRooms
import dev.kevin.kevawale.di.appModules
import dev.kevin.kevawale.domain.engagement.DailyPuzzles
import dev.kevin.kevawale.domain.engagement.DayClock
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.online.RoomTransport
import dev.kevin.kevawale.domain.repository.ProgressRepository
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.online.OnlineRoom
import dev.kevin.kevawale.presentation.online.RoomPhase
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Parcours de l'interface complète (bureau) : menus, Route des Maîtres, partie jouée au doigt
 * jusqu'au résultat, pause, retour au titre et reprise ; premier lancement, coup du jour et mise en
 * page de l'accueil. Mode rapide, IA plafonnée.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() = startApp(skipIntro = true)

    /** Lance le jeu sur une sauvegarde vierge, à une date fixe (le coup du jour est donc connu). */
    private fun startApp(
        skipIntro: Boolean,
        rooms: RoomTransport = UnavailableRooms,
    ) {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, aiCap = 1, version = "test", skipIntro = skipIntro),
                    rooms,
                ) + module { single<DayClock> { DayClock { DAY } } },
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
            waitTag("ecran-a-deux")
            onNodeWithTag("sur-ce-telephone").performClick()
            waitTag("confirmer-nouvelle-partie")
            onNodeWithTag("garder-partie").performClick()
            waitUntil(timeoutMillis = TIMEOUT) { !exists("confirmer-nouvelle-partie") }
            assertTrue(exists("ecran-a-deux"))
            onNodeWithTag("retour").performClick()
            waitTag("ecran-titre")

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
            waitTag("sur-ce-telephone")
            onNodeWithTag("sur-ce-telephone").performClick()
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

    @Test
    fun `en ligne - creer un salon, l'ami le rejoint, la partie se joue et la revanche est proposee`() {
        val rooms = InMemoryRooms()
        startApp(skipIntro = true, rooms = rooms)
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("ecran-titre")
            onNodeWithTag("duo").performClick()
            waitTag("creer-salon")
            onNodeWithTag("nom").performTextInput("Kévin")
            onNodeWithTag("creer-salon").performClick()
            waitTag("code-salon")
            val code =
                onNodeWithTag("code-salon")
                    .fetchSemanticsNode()
                    .config[SemanticsProperties.Text]
                    .joinToString("")
                    .filter { it != ' ' }

            // L'ami, sur « son » téléphone : un salon de plus sur le même service en mémoire.
            val friend = OnlineRoom(rooms, CoroutineScope(Dispatchers.Main))
            runOnUiThread { friend.join(code, "Awa") }
            waitTag("ecran-partie")
            waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasText("Awa")).fetchSemanticsNodes().isNotEmpty() }

            var moves = 0
            while (!exists("resultat") && moves < MAX_MOVES) {
                waitUntil(timeoutMillis = TIMEOUT) { exists("resultat") || (0..5).any { playable(it) } || friendCanPlay(friend) }
                if (playOne(0..5) || runOnUiThread { (0..5).any { friend.play(it) } }) moves++
                waitForIdle()
            }
            waitTag("resultat")
            onNodeWithTag("rejouer").performClick()
            waitTag("revanche-attente")
            assertTrue(friend.state.value.opponentWantsRematch)
            onNodeWithTag("menu-principal").performClick()
            waitTag("ecran-titre")
            waitUntil(timeoutMillis = TIMEOUT) { friend.state.value.opponentLeft }
            assertEquals(
                1,
                GlobalContext
                    .get()
                    .get<ProgressRepository>()
                    .progress.value.online
                    .let { it.wins + it.losses + it.draws },
            )
        }
    }

    /** L'ami a-t-il un coup à jouer (c'est son tour, partie en cours) ? */
    private fun friendCanPlay(friend: OnlineRoom): Boolean {
        val s = friend.state.value
        val turn = if (s.moves.size % 2 == 0) s.starter else s.starter.other
        return s.phase == RoomPhase.PLAYING && turn == Player.SOUTH && !s.opponentResigned
    }

    @Test
    fun `premier lancement - on joue tout de suite et les regles s'apprennent en jouant`() {
        startApp(skipIntro = false)
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            val launched = TimeSource.Monotonic.markNow()
            setContent { TestHost { App() } }
            // Aucun écran avant de jouer : ni titre, ni menu, ni profil.
            waitTag("ecran-partie")
            waitTag("coach-sow")
            val lit = (0..5).single { playable(it) }

            // Une autre case : le toucher n'est pas perdu, le jeu renvoie vers la case éclairée.
            onNodeWithTag("case-${(lit + 1) % 6}").performClick()
            waitTag("bandeau")
            assertEquals(0, savedMoves())

            onNodeWithTag("case-$lit").performClick()
            waitUntil(timeoutMillis = TIMEOUT) { savedMoves() >= 1 }
            assertTrue(launched.elapsedNow() < 10.seconds, "premier geste en ${launched.elapsedNow()}")
            waitUntil(timeoutMillis = TIMEOUT) { exists("coach-capture") || exists("coach-goal") || exists("resultat") }

            playUntilResult(0..5)
            assertTrue(exists("exploit") || exists("defaite-expliquee") || exists("verdict"))
            onNodeWithTag("menu-principal").performClick()

            // L'accueil : un seul gros bouton, le coup du jour, et plus jamais la première partie d'office.
            waitTag("ecran-titre")
            assertTrue(exists("jouer"))
            assertTrue(exists("coup-du-jour"))
            assertTrue(progress().tutorialSeen)
        }
    }

    @Test
    fun `le coup du jour - un mauvais essai est explique - le bon prolonge la serie`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            val puzzle = DailyPuzzles.forDay(DAY)
            setContent { TestHost { App() } }
            waitTag("ecran-titre")
            onNodeWithTag("coup-du-jour-etat", useUnmergedTree = true).assertTextEquals("Nouveau")
            onNodeWithTag("coup-du-jour").performClick()
            waitTag("ecran-coup-du-jour")
            assertTrue(exists("coup-searching"))

            val wrong = (0..5).first { playable(it) && it != puzzle.solution }
            onNodeWithTag("case-$wrong").performClick()
            waitTag("coup-wrong")
            onNodeWithTag("case-8").performClick()
            waitTag("coup-blocked")

            onNodeWithTag("case-${puzzle.solution}").performClick()
            waitTag("coup-solved")
            onNodeWithTag("serie").assertTextEquals("Série : 1 jour · Prochain palier : 3 jours")
            onNodeWithTag("coup-termine").performClick()

            waitTag("ecran-titre")
            onNodeWithTag("coup-du-jour-etat", useUnmergedTree = true).assertTextEquals("✓ Fait")
            // Déjà trouvé : l'écran le rappelle, sans rien à rejouer.
            onNodeWithTag("coup-du-jour").performClick()
            waitTag("coup-solved")
            assertFalse((0..5).any { playable(it) })
        }

    @Test
    fun `l'accueil tient en un gros bouton a portee de pouce - toutes les cibles font 44 dp`() {
        for ((width, height) in listOf(360 to 640, 360 to 760, 412 to 915)) {
            startApp(skipIntro = true)
            runDesktopComposeUiTest(width, height, testTimeout = TEST_TIMEOUT) {
                setContent { TestHost { App() } }
                waitTag("ecran-titre")
                waitForIdle()
                val play = onNodeWithTag("jouer").fetchSemanticsNode().boundsInRoot
                val line = play.center.y / height
                // Zone du pouce : 72 à 79 % de la hauteur (un rien plus haut toléré sur les très petits écrans).
                val zone = if (height < 700) 0.70f..0.79f else 0.72f..0.79f
                assertTrue(line in zone, "$width × $height : gros bouton à ${line * 100} % de la hauteur")
                assertTrue(play.width >= 240f && play.height >= 52f, "gros bouton de ${play.width} × ${play.height} dp")
                // Rien ne déborde de l'écran, et tout ce qui se touche fait au moins 44 dp.
                val targets = onAllNodes(hasClickAction()).fetchSemanticsNodes()
                assertTrue(targets.size >= 7, "cibles trouvées : ${targets.size}")
                for (node in targets) {
                    val b = node.boundsInRoot
                    assertTrue(b.width >= 44f && b.height >= 44f, "cible trop petite : ${b.width} × ${b.height}")
                    assertTrue(b.top >= 0f && b.bottom <= height && b.left >= 0f && b.right <= width, "cible hors écran : $b")
                }
            }
        }
    }

    private fun progress() =
        GlobalContext
            .get()
            .get<ProgressRepository>()
            .progress.value

    private fun savedMoves(): Int = progress().current?.moves?.size ?: 0

    private companion object {
        /** Le 13 décembre 2026 : coup du jour n° 13. */
        const val DAY = 20_800L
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
