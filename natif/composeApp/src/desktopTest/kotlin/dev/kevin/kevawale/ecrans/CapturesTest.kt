package dev.kevin.kevawale.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevawale.App
import dev.kevin.kevawale.data.online.UnavailableRooms
import dev.kevin.kevawale.di.appModules
import dev.kevin.kevawale.domain.engagement.DayClock
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.repository.ProgressRepository
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Captures d'écran de l'identité (accueil en portrait et couché, partie, pause, menus), écrites dans
 * build/captures à la densité 2 pour être regardées. Chaque capture vérifie au passage que l'écran n'est pas vide.
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    private val played =
        Progress(
            tutorialSeen = true,
            campaign = mapOf("ngo" to MasterRecord(stars = listOf(true, true, false), wins = 1)),
        )

    @Test
    fun accueil() {
        capture("accueil", progress = played)
        capture("accueil-debut")
        capture("accueil-320", width = NARROW, height = SHORT, progress = played)
        capture("accueil-paysage", width = HEIGHT, height = WIDTH, progress = played)
    }

    @Test
    fun `partie, pause et menus`() {
        capture("partie", progress = played) {
            tap("rapide")
            tap("jouer")
            waitTag("ecran-partie")
            repeat(MOVES) {
                waitUntil(timeoutMillis = TIMEOUT) { (0..5).any { playable(it) } }
                (0..5).first { playable(it) }.let { onNodeWithTag("case-$it").performSemanticsAction(SemanticsActions.OnClick) }
                waitForIdle()
            }
        }
        capture("pause", progress = played) {
            tap("rapide")
            tap("jouer")
            waitTag("ecran-partie")
            tap("menu")
            waitTag("pause")
        }
        capture("a-deux", progress = played) {
            tap("duo")
            waitTag("ecran-a-deux")
        }
        capture("reglages", progress = played) {
            tap("reglages")
            waitTag("effacer")
        }
        capture("route", progress = played) {
            tap("campagne")
            waitTag("maitre-ngo")
        }
    }

    private fun capture(
        name: String,
        width: Int = WIDTH,
        height: Int = HEIGHT,
        progress: Progress? = null,
        steps: ComposeUiTest.() -> Unit = {},
    ) {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, aiCap = 1, version = "1.0", skipIntro = true),
                    UnavailableRooms,
                ) + module { single<DayClock> { DayClock { DAY } } },
            )
        }
        if (progress != null) GlobalContext.get().get<ProgressRepository>().update { progress }
        runDesktopComposeUiTest(width * SCALE, height * SCALE, testTimeout = TEST_TIMEOUT) {
            setContent { Phone(width, height) { App() } }
            waitTag("ecran-titre")
            steps()
            waitForIdle()
            // Une fenêtre (pause) a sa propre racine : on superpose les racines dans l'ordre.
            val roots = onAllNodes(isRoot()).fetchSemanticsNodes().indices.map { onAllNodes(isRoot())[it].captureToImage().toAwtImage() }
            val image = BufferedImage(roots[0].width, roots[0].height, BufferedImage.TYPE_INT_ARGB)
            image.createGraphics().apply {
                roots.forEach { drawImage(it, 0, 0, null) }
                dispose()
            }
            val pixels =
                (0 until image.width step STRIDE).flatMap { x ->
                    (0 until image.height step STRIDE).map { y -> image.getRGB(x, y) }
                }
            assertTrue(pixels.toSet().size > MIN_COLORS, "$name : capture vide")
            val out = File("build/captures/$name.png").apply { parentFile.mkdirs() }
            ImageIO.write(image, "png", out)
        }
        stopKoin()
    }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.playable(pit: Int) = SemanticsActions.OnClick in onNodeWithTag("case-$pit").fetchSemanticsNode().config

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val NARROW = 320
        const val SHORT = 640
        const val SCALE = 2
        const val DAY = 20_800L
        const val TIMEOUT = 20_000L
        const val MOVES = 3
        const val STRIDE = 16
        const val MIN_COLORS = 8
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

/** Un téléphone de [width] × [height] dp, à la densité 2. */
@Composable
private fun Phone(
    width: Int,
    height: Int,
    content: @Composable () -> Unit,
) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalDensity provides Density(2f)) {
        Box(Modifier.size(width.dp, height.dp)) { content() }
    }
}
