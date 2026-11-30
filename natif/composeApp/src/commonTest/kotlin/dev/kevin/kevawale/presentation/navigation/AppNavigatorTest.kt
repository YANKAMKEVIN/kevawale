package dev.kevin.kevawale.presentation.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AppNavigatorTest {
    @Test
    fun `chaque ecran ouvert recoit un identifiant unique`() {
        val nav = AppNavigator()
        nav.open(Route.Campaign)
        nav.open(Route.MasterIntro("ngo"))
        nav.replace(Route.Game(GameLaunch.Campaign("ngo")))
        val ids = nav.entries.value.map { it.id }
        assertEquals(ids.toSet().size, ids.size)
        assertEquals(Route.Game(GameLaunch.Campaign("ngo")), nav.current)
        assertFalse(nav.lastWasPop)
        nav.replace(Route.Game(GameLaunch.Campaign("ngo")))
        assertNotEquals(
            ids.last(),
            nav.entries.value
                .last()
                .id,
            "rejouer recrée l'écran (nouvelle partie)",
        )
    }

    @Test
    fun `le retour depile et s'arrete au titre`() {
        val nav = AppNavigator()
        assertFalse(nav.canGoBack)
        assertFalse(nav.back())
        nav.open(Route.Settings)
        assertTrue(nav.back())
        assertTrue(nav.lastWasPop)
        assertEquals(Route.Title, nav.current)
        nav.open(Route.Quick)
        nav.open(Route.Rules)
        nav.home(Route.Campaign)
        assertEquals(listOf(Route.Title, Route.Campaign), nav.entries.value.map { it.route })
    }
}
