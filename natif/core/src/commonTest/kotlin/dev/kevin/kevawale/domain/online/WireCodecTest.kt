package dev.kevin.kevawale.domain.online

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class WireCodecTest {
    private val all =
        listOf(
            Wire.Hello(Role.HOST, "Kevin"),
            Wire.Hello(Role.GUEST, ""),
            Wire.Sync(2, false, listOf(3, 9, 0, 11), Role.GUEST),
            Wire.Sync(0, true, emptyList(), null),
            Wire.Move(1, 14, 5),
            Wire.Resign(3, Role.HOST),
            Wire.Rematch(3, Role.GUEST),
            Wire.Bye(Role.GUEST),
        )

    @Test
    fun `chaque message survit a l'aller-retour`() {
        all.forEach { w -> assertEquals(WireCodec.Decoded.Ok(w), WireCodec.decode(WireCodec.encode(w))) }
    }

    @Test
    fun `un prenom ne peut pas casser le format`() {
        val text = WireCodec.encode(Wire.Hello(Role.HOST, "A|b\nc  très long prénom qui dépasse"))
        val w = (WireCodec.decode(text) as WireCodec.Decoded.Ok).wire as Wire.Hello
        assertEquals("Abc  très long prénom qu", w.name)
    }

    @Test
    fun `une autre version est reconnue - le reste est ignore`() {
        assertEquals(WireCodec.Decoded.OtherVersion("kev2"), WireCodec.decode("kev2|move|0|0|1"))
        listOf("", "bonjour", "kev1", "kev1|move|0|0|12", "kev1|move|-1|0|1", "kev1|hello|x|a", "kev1|inconnu|1", "kev1|sync|0|1|1,2,x|-")
            .forEach { assertIs<WireCodec.Decoded.Garbled>(WireCodec.decode(it), it) }
    }
}
