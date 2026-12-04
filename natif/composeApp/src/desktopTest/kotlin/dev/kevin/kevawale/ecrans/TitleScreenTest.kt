package dev.kevin.kevawale.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kevin.kevawale.domain.campaign.TitleCloth
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.SavedMatch
import dev.kevin.kevawale.presentation.title.TitleEvent
import dev.kevin.kevawale.presentation.title.TitleUiState
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.title.TitleScreenContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** L'accueil en pagne ndop : ce que disent les bandes, où elles mènent, et qu'elles tiennent dans l'écran. */
@OptIn(ExperimentalTestApi::class)
class TitleScreenTest {
    private val played = Progress(tutorialSeen = true, campaign = mapOf("ngo" to MasterRecord(stars = listOf(true, true, false), wins = 1)))

    private fun show(
        progress: Progress,
        width: Int = 360,
        height: Int = 800,
        events: MutableList<TitleEvent> = mutableListOf(),
        check: ComposeUiTest.() -> Unit,
    ) = runDesktopComposeUiTest(width, height) {
        setContent {
            KevAwaleTheme {
                Box(Modifier.size(width.dp, height.dp)) {
                    TitleScreenContent(TitleUiState(version = "test", cloth = TitleCloth.of(progress)), { events += it })
                }
            }
        }
        waitForIdle()
        check()
    }

    private fun ComposeUiTest.has(
        tag: String,
        text: String,
    ) = onAllNodes(hasTestTag(tag) and hasText(text, substring = true), useUnmergedTree = false).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `premier lancement - semer, et la note nomme le premier Maitre`() =
        show(Progress()) {
            assertTrue(has("jouer", "Semer"))
            assertTrue(has("jouer", "Première partie · Mama Ngo"))
            assertTrue(onAllNodes(isHeading() and hasContentDescription("Kevawalé")).fetchSemanticsNodes().size == 1)
        }

    @Test
    fun `la bande claire nomme l'etape, la Route compte les etoiles`() =
        show(played) {
            assertTrue(has("jouer", "étape 2"))
            assertTrue(has("campagne", "La Route des Maîtres"))
            assertTrue(has("campagne", "Étape 2 sur 8 · 2 ★"))
            assertTrue(has("rapide", "Partie rapide"))
            assertTrue(has("duo", "À deux sur la natte"))
        }

    @Test
    fun `une partie gardee - la bande claire dit reprendre`() =
        show(played.copy(current = SavedMatch(MatchMode.QUICK, null, 1, Player.SOUTH, listOf(2), false))) {
            assertTrue(has("reprendre", "Reprendre"))
            assertTrue(onAllNodes(hasTestTag("jouer")).fetchSemanticsNodes().isEmpty())
        }

    @Test
    fun `chaque bande mene ou elle le dit`() {
        val events = mutableListOf<TitleEvent>()
        show(played, events = events) {
            for (tag in listOf(
                "jouer",
                "campagne",
                "rapide",
                "duo",
                "coup-du-jour",
                "regles",
                "reglages",
            )) {
                onNodeWithTag(tag).performClick()
            }
        }
        assertEquals(
            listOf(
                TitleEvent.PlayClicked,
                TitleEvent.CampaignClicked,
                TitleEvent.QuickClicked,
                TitleEvent.DuoClicked,
                TitleEvent.DailyClicked,
                TitleEvent.RulesClicked,
                TitleEvent.SettingsClicked,
            ),
            events,
        )
    }

    @Test
    fun `tout tient a 320 dp et en paysage, sans cible de moins de 44 dp`() {
        for ((w, h) in listOf(320 to 640, 360 to 640, 800 to 360, 915 to 412)) {
            show(played, w, h) {
                val targets = onAllNodes(hasClickAction()).fetchSemanticsNodes()
                assertTrue(targets.size >= 7, "$w × $h : cibles trouvées ${targets.size}")
                for (node in targets) {
                    val b = node.boundsInRoot
                    val tag = node.config.getOrNull(SemanticsProperties.TestTag)
                    assertTrue(b.width >= 44f && b.height >= 44f, "$w × $h : $tag trop petit ($b)")
                    assertTrue(b.left >= 0f && b.right <= w, "$w × $h : $tag déborde ($b)")
                }
            }
        }
    }
}
