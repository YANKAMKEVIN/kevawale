package dev.kevin.kevawale.data.online.realtime

import dev.kevin.kevawale.domain.online.RoomLink
import dev.kevin.kevawale.domain.online.RoomSignal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RealtimeRoomsTest {
    private val service = FakeRealtime()

    private fun TestScope.rooms(seed: Int) = RealtimeRooms("https://abcd.supabase.co", "cle", service, backgroundScope, Random(seed))

    private fun TestScope.listen(link: RoomLink): MutableList<RoomSignal> {
        val seen = mutableListOf<RoomSignal>()
        backgroundScope.launch { link.signals.collect { seen += it } }
        return seen
    }

    @Test
    fun `sans adresse ou sans cle - pas de jeu en ligne`() =
        runTest {
            assertFalse(RealtimeRooms("", "cle", service, backgroundScope).available)
            assertFalse(RealtimeRooms("https://abcd.supabase.co", " ", service, backgroundScope).available)
            assertTrue(rooms(1).available)
        }

    @Test
    fun `deux telephones se trouvent par le code et s'ecrivent`() =
        runTest(UnconfinedTestDispatcher()) {
            val host = rooms(1).open("KQ74M")
            val hostSeen = listen(host)
            assertEquals("wss://abcd.supabase.co/realtime/v1/websocket?apikey=cle&vsn=1.0.0", service.urls.single())
            assertTrue(hostSeen.isEmpty(), "seul dans le salon")

            val guest = rooms(2).open("KQ74M")
            val guestSeen = listen(guest)
            assertEquals(listOf<RoomSignal>(RoomSignal.PeerPresent), hostSeen)
            assertEquals(listOf<RoomSignal>(RoomSignal.PeerPresent), guestSeen)

            guest.send("kev1|hello|g|Awa")
            host.send("kev1|sync|0|1||")
            assertEquals(RoomSignal.Message("kev1|hello|g|Awa"), hostSeen.last())
            assertEquals(RoomSignal.Message("kev1|sync|0|1||"), guestSeen.last())

            // Un autre code, un autre salon : rien ne passe.
            val stranger = rooms(3).open("ZZZZZ")
            val strangerSeen = listen(stranger)
            host.send("kev1|bye|h")
            assertTrue(strangerSeen.isEmpty())

            guest.close()
            assertEquals(RoomSignal.PeerAbsent, hostSeen.last())
            assertEquals(1, service.membersOf("realtime:kevawale:KQ74M").size, "seul l'hôte reste")
        }

    @Test
    fun `coupure - hors ligne puis retour tout seul - l'ami est retrouve`() =
        runTest(UnconfinedTestDispatcher()) {
            val host = rooms(1).open("KQ74M")
            val guest = rooms(2).open("KQ74M")
            val hostSeen = listen(host)
            listen(guest)
            hostSeen.clear()

            service.down = true
            service.cutAll()
            assertTrue(RoomSignal.Offline in hostSeen)
            assertTrue(RoomSignal.PeerAbsent in hostSeen)
            hostSeen.clear()

            // Le service revient : chaque téléphone rappelle de lui-même après une courte attente.
            advanceTimeBy(RealtimeRooms.MIN_BACKOFF_MS * 4)
            assertTrue(hostSeen.isEmpty(), "toujours injoignable")
            service.down = false
            advanceTimeBy(RealtimeRooms.MAX_BACKOFF_MS + 1)
            assertTrue(RoomSignal.Online in hostSeen, "$hostSeen")
            assertTrue(RoomSignal.PeerPresent in hostSeen, "$hostSeen")

            // Ce qui est envoyé après le retour arrive.
            guest.send("kev1|hello|g|Awa")
            assertEquals(RoomSignal.Message("kev1|hello|g|Awa"), hostSeen.last())
        }

    @Test
    fun `la ligne reste ouverte - un battement de coeur regulier`() =
        runTest(UnconfinedTestDispatcher()) {
            val host = rooms(1).open("KQ74M")
            val seen = listen(host)
            advanceTimeBy(RealtimeProtocol.HEARTBEAT_MS * 3 + 1)
            assertTrue(seen.isEmpty(), "aucune coupure : $seen")
            assertEquals(1, service.urls.size)
        }
}
