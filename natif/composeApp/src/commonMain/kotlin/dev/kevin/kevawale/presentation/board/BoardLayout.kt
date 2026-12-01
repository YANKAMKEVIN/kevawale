package dev.kevin.kevawale.presentation.board

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Circle(
    val x: Float,
    val y: Float,
    val r: Float,
)

data class Box(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    val cx: Float get() = x + w / 2
    val cy: Float get() = y + h / 2
}

data class Point(
    val x: Float,
    val y: Float,
)

/**
 * Géométrie du plateau selon la taille de l'écran (pure et testée), reprise du jeu web :
 * - paysage : deux rangées horizontales, greniers à gauche (Nord) et à droite (Sud) ;
 * - portrait : deux colonnes (Sud à droite, sème vers le haut), greniers en haut (Nord) et en bas (Sud).
 */
data class BoardLayout(
    val w: Float,
    val h: Float,
    val portrait: Boolean,
    val cell: Float,
    val board: Box,
    val radius: Float,
    val pits: List<Circle>,
    /** stores[0] : grenier Sud (joueur), stores[1] : grenier Nord. */
    val stores: List<Box>,
    val seedR: Float,
    /** Position des étiquettes de compte, une par case. */
    val labels: List<Point>,
) {
    /** Diamètre réellement touchable de la plus petite case (tolérance du doigt comprise), en pixels. */
    val touchDiameter: Float get() = pits.minOf { it.r } * 2 * HIT_TOLERANCE

    /** Case touchée par un point (tolérance généreuse pour le doigt), ou -1. */
    fun hitPit(
        x: Float,
        y: Float,
    ): Int {
        var best = -1
        var bestD = Float.MAX_VALUE
        pits.forEachIndexed { i, p ->
            val d = hypot(x - p.x, y - p.y)
            if (d <= p.r * HIT_TOLERANCE && d < bestD) {
                best = i
                bestD = d
            }
        }
        return best
    }

    companion object {
        private const val HIT_TOLERANCE = 1.25f

        fun compute(
            w: Float,
            h: Float,
            insetTop: Float = 0f,
            insetBottom: Float = 0f,
        ): BoardLayout {
            val availH = max(100f, h - insetTop - insetBottom)
            val cy = insetTop + availH / 2
            val cx = w / 2
            val portrait = w < availH * 0.95f
            val pits = ArrayList<Circle>(12)
            val labels = ArrayList<Point>(12)
            return if (!portrait) {
                val cell = min(w * 0.96f / 8.5f, availH * 0.94f / 3.1f)
                val r = cell * 0.41f
                for (i in 0 until 6) {
                    pits += Circle(cx + (i - 2.5f) * cell, cy + cell * 0.6f, r)
                    labels += Point(cx + (i - 2.5f) * cell, cy + cell * 0.6f + r + cell * 0.2f)
                }
                for (k in 0 until 6) {
                    pits += Circle(cx + (2.5f - k) * cell, cy - cell * 0.6f, r)
                    labels += Point(cx + (2.5f - k) * cell, cy - cell * 0.6f - r - cell * 0.2f)
                }
                val sw = cell * 0.95f
                val sh = cell * 2.05f
                val stores =
                    listOf(Box(cx + 3.62f * cell - sw / 2, cy - sh / 2, sw, sh), Box(cx - 3.62f * cell - sw / 2, cy - sh / 2, sw, sh))
                val bw = cell * 8.4f
                val bh = cell * 2.95f
                BoardLayout(w, h, false, cell, Box(cx - bw / 2, cy - bh / 2, bw, bh), cell * 0.55f, pits, stores, cell * 0.095f, labels)
            } else {
                val cell = min(w * 0.94f / 3.1f, availH * 0.96f / 8.5f)
                val r = cell * 0.41f
                for (i in 0 until 6) {
                    pits += Circle(cx + cell * 0.6f, cy + (2.5f - i) * cell, r)
                    labels += Point(cx + cell * 0.6f + r + cell * 0.2f, cy + (2.5f - i) * cell)
                }
                for (k in 0 until 6) {
                    pits += Circle(cx - cell * 0.6f, cy + (k - 2.5f) * cell, r)
                    labels += Point(cx - cell * 0.6f - r - cell * 0.2f, cy + (k - 2.5f) * cell)
                }
                val sw = cell * 2.05f
                val sh = cell * 0.95f
                val stores =
                    listOf(Box(cx - sw / 2, cy + 3.62f * cell - sh / 2, sw, sh), Box(cx - sw / 2, cy - 3.62f * cell - sh / 2, sw, sh))
                val bw = cell * 2.95f
                val bh = cell * 8.4f
                BoardLayout(w, h, true, cell, Box(cx - bw / 2, cy - bh / 2, bw, bh), cell * 0.55f, pits, stores, cell * 0.095f, labels)
            }
        }

        private val GOLDEN = (PI * (3 - sqrt(5.0))).toFloat()

        /** Position de la k-ième graine dans une case (phyllotaxie : stable quand on en ajoute). */
        fun slotInPit(
            c: Circle,
            k: Int,
            seedR: Float,
        ): Point {
            val step = seedR * 1.25f
            val maxR = max(1f, c.r - seedR * 1.3f)
            var rad = step * sqrt(k + 0.35f)
            val ring = floor(rad / maxR).toInt()
            if (ring > 0) rad = (rad % maxR) * 0.9f + seedR * 0.4f
            val a = k * GOLDEN + ring * 0.9f
            return Point(c.x + cos(a) * rad, c.y + sin(a) * rad)
        }

        /** Position de la k-ième graine dans un grenier (répartition pseudo-aléatoire stable). */
        fun slotInStore(
            r: Box,
            k: Int,
            seedR: Float,
        ): Point {
            val pad = seedR * 2
            val h1 = sin(k * 12.9898 + 4.1) * 43758.5453
            val h2 = sin(k * 78.233 + 1.7) * 12345.6789
            val fx = (h1 - floor(h1)).toFloat()
            val fy = (h2 - floor(h2)).toFloat()
            return Point(r.x + pad + fx * (r.w - pad * 2), r.y + pad + fy * (r.h - pad * 2))
        }
    }
}
