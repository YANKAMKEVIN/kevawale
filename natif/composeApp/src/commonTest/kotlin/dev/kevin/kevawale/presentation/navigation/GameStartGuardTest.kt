package dev.kevin.kevawale.presentation.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameStartGuardTest {
    private val started = mutableListOf<GameLaunch>()

    @Test
    fun `sans partie enregistree le lancement part tout de suite`() {
        val guard = GameStartGuard(hasSavedGame = { false }, start = { started += it })
        guard.request(GameLaunch.Duo)
        assertEquals(listOf<GameLaunch>(GameLaunch.Duo), started)
        assertNull(guard.pending.value)
    }

    @Test
    fun `avec une partie enregistree le lancement attend la confirmation`() {
        val guard = GameStartGuard(hasSavedGame = { true }, start = { started += it })
        val launch = GameLaunch.Campaign("ngo")
        guard.request(launch)
        assertEquals(emptyList(), started)
        assertEquals(launch, guard.pending.value)
        guard.confirm()
        assertEquals(listOf<GameLaunch>(launch), started)
        assertNull(guard.pending.value)
        guard.confirm()
        assertEquals(1, started.size)
    }

    @Test
    fun `renoncer garde la partie en cours et ne lance rien`() {
        val guard = GameStartGuard(hasSavedGame = { true }, start = { started += it })
        guard.request(GameLaunch.Duo)
        guard.dismiss()
        assertNull(guard.pending.value)
        guard.confirm()
        assertEquals(emptyList(), started)
    }
}
