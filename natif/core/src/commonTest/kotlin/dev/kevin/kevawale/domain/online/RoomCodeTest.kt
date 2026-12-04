package dev.kevin.kevawale.domain.online

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomCodeTest {
    @Test
    fun `un code a cinq caracteres sans lettre ambigue`() {
        val r = Random(7)
        repeat(500) {
            val code = RoomCode.generate(r)
            assertEquals(RoomCode.LENGTH, code.length)
            assertTrue(code.none { it in "01OIL" }, code)
            assertEquals(code, RoomCode.normalize(code))
        }
    }

    @Test
    fun `ce que tape le joueur est remis au propre`() {
        assertEquals("KQ74M", RoomCode.normalize(" kq7-4m "))
        assertEquals("KQ74M", RoomCode.normalize("kq7 4m"))
    }

    @Test
    fun `un code trop court ou ambigu est refuse`() {
        assertNull(RoomCode.normalize("KQ7"))
        assertNull(RoomCode.normalize("KQ74MM"))
        assertNull(RoomCode.normalize("KQ70M"))
        assertNull(RoomCode.normalize("KQIL5"))
    }

    @Test
    fun `le code se lit en deux morceaux`() {
        assertEquals("KQ7 4M", RoomCode.spaced("KQ74M"))
        assertEquals("AB", RoomCode.spaced("AB"))
    }
}
