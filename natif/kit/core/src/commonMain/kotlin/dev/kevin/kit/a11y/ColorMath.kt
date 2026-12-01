package dev.kevin.kit.a11y

import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/** Les trois formes courantes de daltonisme (environ 8 % des hommes). */
enum class ColorVision { PROTANOPIA, DEUTERANOPIA, TRITANOPIA }

/**
 * Calculs de lisibilité communs à tous les jeux, sur des couleurs ARGB (`0xAARRGGBB`) :
 * contraste WCAG d'un texte sur son fond, simulation du daltonisme, écart perçu entre deux couleurs.
 * Sert aux tests automatiques de la grille de qualité (texte lisible, information jamais portée
 * par une couleur qu'un daltonien confondrait avec une autre).
 */
object ColorMath {
    /** Contraste recommandé pour un texte courant (WCAG AA). */
    const val TEXT_CONTRAST = 4.5

    /** Contraste recommandé pour un grand texte gras, une icône ou un contour (WCAG AA). */
    const val LARGE_CONTRAST = 3.0

    /** En dessous de cet écart (ΔE), deux couleurs se confondent. */
    const val CONFUSION_DELTA = 10.0

    /** Luminance relative WCAG (0 = noir, 1 = blanc). La transparence est ignorée. */
    fun luminance(argb: Long): Double {
        val (r, g, b) = linear(argb)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /** Rapport de contraste WCAG entre deux couleurs opaques, de 1 (identiques) à 21 (noir sur blanc). */
    fun contrast(
        a: Long,
        b: Long,
    ): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    /** Couleur obtenue en posant `top` (avec sa transparence) sur un fond opaque. */
    fun over(
        top: Long,
        background: Long,
    ): Long {
        val alpha = ((top shr 24) and 0xFF) / 255.0
        var out = 0xFF000000L
        for (shift in intArrayOf(16, 8, 0)) {
            val t = (top shr shift) and 0xFF
            val u = (background shr shift) and 0xFF
            val c = (t * alpha + u * (1 - alpha) + 0.5).toLong().coerceIn(0, 255)
            out = out or (c shl shift)
        }
        return out
    }

    /** La couleur telle que la voit une personne daltonienne (matrices de Viénot, Brettel et Mollon). */
    fun simulate(
        argb: Long,
        vision: ColorVision,
    ): Long {
        val (r, g, b) = linear(argb)
        val m = MATRICES.getValue(vision)
        val out = DoubleArray(3) { i -> (m[i][0] * r + m[i][1] * g + m[i][2] * b).coerceIn(0.0, 1.0) }
        return 0xFF000000L or (encode(out[0]) shl 16) or (encode(out[1]) shl 8) or encode(out[2])
    }

    /** Écart perçu entre deux couleurs (ΔE CIE76 dans l'espace Lab) : 0 = identiques, 100 = noir et blanc. */
    fun deltaE(
        a: Long,
        b: Long,
    ): Double {
        val x = lab(a)
        val y = lab(b)
        return sqrt((x[0] - y[0]).pow(2) + (x[1] - y[1]).pow(2) + (x[2] - y[2]).pow(2))
    }

    /** Plus petit écart entre deux couleurs de la liste, pour une vision donnée (`null` : vision ordinaire). */
    fun minDelta(
        colors: List<Long>,
        vision: ColorVision?,
    ): Double {
        val seen = if (vision == null) colors else colors.map { simulate(it, vision) }
        var best = Double.MAX_VALUE
        for (i in seen.indices) for (j in i + 1 until seen.size) best = min(best, deltaE(seen[i], seen[j]))
        return best
    }

    private fun linear(argb: Long): Triple<Double, Double, Double> =
        Triple(decode((argb shr 16) and 0xFF), decode((argb shr 8) and 0xFF), decode(argb and 0xFF))

    private fun decode(channel: Long): Double {
        val c = channel / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun encode(v: Double): Long {
        val c = if (v <= 0.0031308) v * 12.92 else 1.055 * v.pow(1 / 2.4) - 0.055
        return (c * 255 + 0.5).toLong().coerceIn(0, 255)
    }

    private fun lab(argb: Long): DoubleArray {
        val (r, g, b) = linear(argb)
        val x = pivot((0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047)
        val y = pivot(0.2126 * r + 0.7152 * g + 0.0722 * b)
        val z = pivot((0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883)
        return doubleArrayOf(116 * y - 16, 500 * (x - y), 200 * (y - z))
    }

    private fun pivot(t: Double): Double = if (abs(t) > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116

    private val MATRICES: Map<ColorVision, Array<DoubleArray>> =
        mapOf(
            ColorVision.PROTANOPIA to
                arrayOf(
                    doubleArrayOf(0.11238, 0.88762, 0.0),
                    doubleArrayOf(0.11238, 0.88762, 0.0),
                    doubleArrayOf(0.00401, -0.00401, 1.0),
                ),
            ColorVision.DEUTERANOPIA to
                arrayOf(
                    doubleArrayOf(0.29275, 0.70725, 0.0),
                    doubleArrayOf(0.29275, 0.70725, 0.0),
                    doubleArrayOf(-0.02234, 0.02234, 1.0),
                ),
            ColorVision.TRITANOPIA to
                arrayOf(
                    doubleArrayOf(1.0, 0.14461, -0.14461),
                    doubleArrayOf(0.0, 0.85924, 0.14076),
                    doubleArrayOf(0.0, 0.85924, 0.14076),
                ),
        )
}
