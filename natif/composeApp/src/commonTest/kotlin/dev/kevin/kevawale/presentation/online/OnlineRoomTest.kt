package dev.kevin.kevawale.presentation.online

import dev.kevin.kevawale.data.online.InMemoryRooms
import dev.kevin.kevawale.data.online.UnavailableRooms
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.online.Role
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OnlineRoomTest {
    private val rooms = InMemoryRooms()

    @Test
    fun `l'hote ouvre un salon et la partie commence a l'arrivee de l'ami`() =
        runTest(UnconfinedTestDispatcher()) {
            val host = OnlineRoom(rooms, backgroundScope, Random(3))
            val guest = OnlineRoom(rooms, backgroundScope)
            host.create("Kévin")
            val code = assertNotNull(host.state.value.code)
            assertEquals(RoomPhase.WAITING, host.state.value.phase)
            assertEquals(Role.HOST, host.state.value.role)
            guest.join(code, "Awa")
            for (r in listOf(host, guest)) assertEquals(RoomPhase.PLAYING, r.state.value.phase)
            assertEquals("Awa", host.state.value.opponentName)
            assertEquals("Kévin", guest.state.value.opponentName)
            // Chacun se voit au Sud : un seul des deux commence.
            assertTrue(host.state.value.starter != guest.state.value.starter)
        }

    @Test
    fun `un coup joue d'un cote arrive de l'autre - vu depuis son propre bord`() =
        runTest(UnconfinedTestDispatcher()) {
            val (host, guest) = pair()
            val first = if (host.state.value.starter == Player.SOUTH) host else guest
            val second = if (first === host) guest else host
            assertFalse(second.play(2), "pas son tour")
            assertTrue(first.play(2))
            assertEquals(listOf(2), first.state.value.moves)
            assertEquals(listOf(8), second.state.value.moves)
            assertFalse(second.play(8), "case de l'ami")
            assertTrue(second.play(1))
            assertEquals(listOf(2, 7), first.state.value.moves)
        }

    @Test
    fun `abandon et revanche - celui qui n'a pas commence commence`() =
        runTest(UnconfinedTestDispatcher()) {
            val (host, guest) = pair()
            val hostStarted = host.state.value.starter == Player.SOUTH
            guest.resign()
            assertTrue(host.state.value.opponentResigned)
            host.askRematch()
            assertTrue(guest.state.value.opponentWantsRematch)
            assertTrue(host.state.value.iWantRematch)
            guest.askRematch()
            for (r in listOf(host, guest)) {
                assertEquals(1, r.state.value.game)
                assertTrue(
                    r.state.value.moves
                        .isEmpty(),
                )
                assertFalse(r.state.value.opponentResigned)
            }
            assertEquals(!hostStarted, host.state.value.starter == Player.SOUTH)
        }

    @Test
    fun `quitter previent l'ami et ferme le salon`() =
        runTest(UnconfinedTestDispatcher()) {
            val (host, guest) = pair()
            val code = host.state.value.code!!
            guest.leave()
            assertEquals(RoomPhase.IDLE, guest.state.value.phase)
            assertTrue(host.state.value.opponentLeft)
            assertFalse(host.state.value.opponentPresent)
            assertEquals(1, rooms.occupants(code))
        }

    @Test
    fun `un code que personne n'a ouvert - salon introuvable apres le delai`() =
        runTest(UnconfinedTestDispatcher()) {
            val guest = OnlineRoom(rooms, backgroundScope, joinTimeoutMs = 1_000)
            guest.join("ABCDE", "Awa")
            assertEquals(RoomPhase.WAITING, guest.state.value.phase)
            advanceTimeBy(1_001)
            assertEquals(RoomPhase.NOT_FOUND, guest.state.value.phase)
            assertEquals(0, rooms.occupants("ABCDE"))
        }

    @Test
    fun `une coupure puis le retour - l'etat de l'hote est renvoye`() =
        runTest(UnconfinedTestDispatcher()) {
            val (host, guest) = pair()
            val first = if (host.state.value.starter == Player.SOUTH) host else guest
            first.play(0)
            // L'ami revient (nouvelle arrivée dans le salon) : on se présente de nouveau, l'hôte renvoie la partie.
            val again = OnlineRoom(rooms, backgroundScope)
            guest.leave()
            again.join(host.state.value.code!!, "Awa")
            assertEquals(RoomPhase.PLAYING, again.state.value.phase)
            assertEquals(
                host.state.value.moves
                    .map { (it + 6) % 12 },
                again.state.value.moves,
            )
        }

    @Test
    fun `sans service en ligne - rien ne s'ouvre`() =
        runTest(UnconfinedTestDispatcher()) {
            val room = OnlineRoom(UnavailableRooms, backgroundScope)
            assertFalse(room.available)
            room.create("Kévin")
            assertEquals(RoomPhase.FAILED, room.state.value.phase)
        }

    private fun TestScope.pair(): Pair<OnlineRoom, OnlineRoom> {
        val host = OnlineRoom(rooms, backgroundScope, Random(7))
        val guest = OnlineRoom(rooms, backgroundScope)
        host.create("Kévin")
        guest.join(host.state.value.code!!, "Awa")
        return host to guest
    }
}
