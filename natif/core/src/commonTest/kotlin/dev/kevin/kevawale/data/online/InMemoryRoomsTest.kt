package dev.kevin.kevawale.data.online

import app.cash.turbine.test
import dev.kevin.kevawale.domain.online.RoomSignal
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InMemoryRoomsTest {
    @Test
    fun `deux telephones dans le meme salon se voient et se parlent`() =
        runTest {
            val rooms = InMemoryRooms()
            assertTrue(rooms.available)
            val a = rooms.open("KQ74M")
            val b = rooms.open("KQ74M")
            val other = rooms.open("ZZZZZ")
            assertEquals(2, rooms.occupants("KQ74M"))
            a.signals.test {
                assertEquals(RoomSignal.PeerPresent, awaitItem())
                b.send("bonjour")
                other.send("pas pour toi")
                assertEquals(RoomSignal.Message("bonjour"), awaitItem())
                b.close()
                assertEquals(RoomSignal.PeerAbsent, awaitItem())
                expectNoEvents()
            }
            b.signals.test {
                assertEquals(RoomSignal.PeerPresent, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(1, rooms.occupants("KQ74M"))
            a.close()
            a.close()
            assertEquals(0, rooms.occupants("KQ74M"))
        }

    @Test
    fun `une ligne coupee ne fait rien passer`() =
        runTest {
            val rooms = InMemoryRooms()
            val a = rooms.open("AAAAA") as InMemoryRooms.Link
            val b = rooms.open("AAAAA") as InMemoryRooms.Link
            b.signals.test {
                assertEquals(RoomSignal.PeerPresent, awaitItem())
                a.cut = true
                a.send("perdu")
                a.cut = false
                b.cut = true
                a.send("perdu aussi")
                b.cut = false
                a.send("arrivé")
                assertEquals(RoomSignal.Message("arrivé"), awaitItem())
            }
        }
}
