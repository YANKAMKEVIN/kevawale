package dev.kevin.kevawale.android

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : première partie guidée dès le lancement, accueil, coup du jour,
 * Route des Maîtres, défi de Mama Ngo joué au doigt en
 * suivant les conseils, résultat, Maître suivant, puis retour système (pause) et reprise. Captures d'écran
 * à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevawale", 0)
            .edit()
            .clear()
            .commit()
        val intent =
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_FAST, true)
                .putExtra(MainActivity.EXTRA_AI_CAP, 1)
        scenario = ActivityScenario.launch(intent)
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.legal(i: Int) = SemanticsActions.OnClick in onNodeWithTag("case-$i").fetchSemanticsNode().config

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    /** Premier lancement : pas de titre, la première partie guidée tout de suite, une seule case éclairée. */
    private fun firstGame() {
        rule.waitTag("ecran-partie")
        rule.waitTag("coach-sow")
        capture("00-premiere-partie")
        val lit = (0..5).single { rule.legal(it) }
        rule.onNodeWithTag("case-${(lit + 1) % PITS_PER_SIDE}").performClick()
        rule.waitTag("bandeau")
        rule.onNodeWithTag("case-$lit").performClick()
        rule.waitUntil(TIMEOUT) { rule.exists("coach-capture") || rule.exists("coach-goal") }
        capture("00-premiere-partie-lecon-suivante")
        rule.onNodeWithTag("menu").performClick()
        rule.waitTag("quitter")
        rule.onNodeWithTag("quitter").performClick()
    }

    /** Le coup du jour, ouvert depuis l'accueil. */
    private fun dailyPuzzle() {
        rule.onNodeWithTag("coup-du-jour").performClick()
        rule.waitTag("ecran-coup-du-jour")
        capture("01-coup-du-jour")
        rule.onNodeWithTag("case-8").performClick()
        rule.waitTag("coup-blocked")
        rule.onNodeWithTag("retour").performClick()
        rule.waitTag("ecran-titre")
    }

    @Test
    fun routeDesMaitres() {
        firstGame()
        rule.waitTag("ecran-titre")
        rule.waitTag("reprendre")
        capture("01-titre")
        dailyPuzzle()
        rule.onNodeWithTag("campagne").performClick()
        rule.waitTag("maitre-ngo")
        capture("02-route")
        rule.onNodeWithTag("maitre-ngo").performClick()
        rule.waitTag("defier")
        capture("03-mama-ngo")
        rule.onNodeWithTag("defier").performClick()
        // La première partie est restée en cours : on confirme qu'on la remplace.
        rule.waitTag("confirmer-nouvelle-partie")
        rule.onNodeWithTag("nouvelle-partie").performClick()
        rule.waitTag("conseil")
        capture("04-partie")

        // Retour système : la pause s'ouvre, « Continuer » la referme.
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("continuer")
        capture("05-pause")
        rule.onNodeWithTag("continuer").performClick()
        rule.waitUntil(TIMEOUT) { !rule.exists("continuer") }

        var moves = 0
        while (!rule.exists("resultat") && moves < MAX_MOVES) {
            rule.waitUntil(TIMEOUT) { rule.exists("resultat") || (0..5).any { rule.legal(it) } }
            if (rule.exists("resultat")) break
            rule.onNodeWithTag("conseil").performClick()
            rule.waitUntil(TIMEOUT) { (0..5).any { rule.legal(it) } }
            val pit = (0..5).firstOrNull { advised(it) } ?: (0..5).first { rule.legal(it) }
            rule.onNodeWithTag("case-$pit").performSemanticsAction(SemanticsActions.OnClick)
            moves++
            if (moves == MID_GAME) capture("06-milieu-de-partie")
        }
        rule.waitTag("resultat")
        capture("07-resultat")
        if (rule.exists("suivant")) {
            rule.onNodeWithTag("suivant").performClick()
            rule.waitTag("ecran-maitre")
            capture("08-maitre-suivant")
        }
    }

    private fun advised(i: Int): Boolean {
        val config = rule.onNodeWithTag("case-$i").fetchSemanticsNode().config
        return config.getOrElseNullable(SemanticsProperties.StateDescription) { null }?.contains(ADVISED) == true
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val MAX_MOVES = 200
        const val MID_GAME = 8
        const val PITS_PER_SIDE = 6
        const val PNG_QUALITY = 100
        const val ADVISED = "conseillée"
    }
}
