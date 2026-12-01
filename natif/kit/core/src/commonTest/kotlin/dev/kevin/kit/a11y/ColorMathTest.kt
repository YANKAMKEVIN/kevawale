package dev.kevin.kit.a11y

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ColorMathTest {
    private val white = 0xFFFFFFFFL
    private val black = 0xFF000000L
    private val red = 0xFFE53935L
    private val green = 0xFF43A047L
    private val blue = 0xFF1E88E5L

    @Test
    fun `le noir sur blanc a le contraste maximal de 21`() {
        assertTrue(abs(ColorMath.contrast(black, white) - 21.0) < 0.01)
        assertTrue(abs(ColorMath.contrast(white, black) - 21.0) < 0.01)
        assertEquals(1.0, ColorMath.contrast(red, red))
    }

    @Test
    fun `le contraste suit les valeurs de reference WCAG`() {
        // Gris #767676 sur blanc : 4,54, la limite classique du texte courant.
        val grey = ColorMath.contrast(0xFF767676L, white)
        assertTrue(grey > 4.5 && grey < 4.6, "contraste $grey")
        assertTrue(ColorMath.contrast(0xFF777777L, white) < ColorMath.TEXT_CONTRAST)
    }

    @Test
    fun `une couleur transparente se compose sur son fond`() {
        assertEquals(white, ColorMath.over(0x00123456L, white))
        assertEquals(0xFF123456L, ColorMath.over(0xFF123456L, white))
        assertEquals(0xFF7F7F7FL, ColorMath.over(0x80000000L, white))
        val half = ColorMath.over(0x80FFFFFFL, black)
        assertEquals(0xFF808080L, half)
    }

    @Test
    fun `le rouge et le vert se confondent pour un daltonien mais pas en vision ordinaire`() {
        assertTrue(ColorMath.deltaE(red, green) > 60)
        val seen = ColorMath.deltaE(ColorMath.simulate(red, ColorVision.DEUTERANOPIA), ColorMath.simulate(green, ColorVision.DEUTERANOPIA))
        assertTrue(seen < ColorMath.deltaE(red, green) / 2, "écart vu $seen")
    }

    @Test
    fun `le bleu et le jaune restent distincts en protanopie et se rapprochent en tritanopie`() {
        val yellow = 0xFFFDD835L
        val protan = ColorMath.minDelta(listOf(blue, yellow), ColorVision.PROTANOPIA)
        assertTrue(protan > ColorMath.CONFUSION_DELTA * 3, "écart $protan")
        assertTrue(ColorMath.minDelta(listOf(blue, yellow), ColorVision.TRITANOPIA) < ColorMath.minDelta(listOf(blue, yellow), null))
    }

    @Test
    fun `les gris ne changent pas quelle que soit la vision`() {
        for (v in ColorVision.entries) {
            for (grey in listOf(black, 0xFF808080L, white)) {
                assertTrue(ColorMath.deltaE(grey, ColorMath.simulate(grey, v)) < 1.5, "$v ${grey.toString(16)}")
            }
        }
    }

    @Test
    fun `l'ecart minimal d'une palette est celui de sa paire la plus proche`() {
        val palette = listOf(red, 0xFFE53A36L, blue)
        assertTrue(ColorMath.minDelta(palette, null) < 2)
        assertEquals(Double.MAX_VALUE, ColorMath.minDelta(listOf(red), null))
        assertTrue(abs(ColorMath.deltaE(black, white) - 100.0) < 0.5)
    }
}
