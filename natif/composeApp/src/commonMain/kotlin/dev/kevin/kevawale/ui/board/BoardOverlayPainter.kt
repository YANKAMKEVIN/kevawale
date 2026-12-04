package dev.kevin.kevawale.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevawale.domain.model.MovePreview
import dev.kevin.kevawale.presentation.board.BoardLayout
import dev.kevin.kevawale.presentation.board.BoardScene
import dev.kevin.kevawale.presentation.game.BoardUiState
import dev.kevin.kevawale.ui.theme.KevColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Teintes des graines : [reflet, teinte, ombre] (comme le jeu web). */
private val SEED_COLORS =
    listOf(
        listOf(Color(0xFFFFE2A8), Color(0xFFC8862E), Color(0xFF5A3510)),
        listOf(Color(0xFFFFF0BF), Color(0xFFD9A441), Color(0xFF6B4A12)),
        listOf(Color(0xFFF2B98A), Color(0xFF8A4B24), Color(0xFF3A1A08)),
        listOf(Color(0xFFD8D0C4), Color(0xFF6E655B), Color(0xFF2A2520)),
        listOf(Color(0xFFFFF6D2), Color(0xFFE3BD5F), Color(0xFF7A5A18)),
    )

/** Pinceaux des graines, centrés sur l'origine : créés une fois par taille, réutilisés à chaque image. */
internal class SeedBrushes(
    val seedR: Float,
) {
    val rx = seedR * 1.12f
    val ry = seedR * 0.9f
    val bodies: List<Brush> =
        SEED_COLORS.map { (hi, base, lo) ->
            Brush.radialGradient(0f to hi, 0.35f to base, 1f to lo, center = Offset(-rx * 0.35f, -ry * 0.45f), radius = rx * 1.1f)
        }
}

/** Tout ce qui bouge sur le plateau, dessiné à chaque image. */
internal class OverlayInput(
    val board: BoardUiState,
    val pressed: Int,
    val now: Long,
    val showHint: Boolean,
)

internal fun DrawScope.paintOverlay(
    l: BoardLayout,
    scene: BoardScene,
    input: OverlayInput,
    brushes: SeedBrushes,
    text: TextMeasurer,
) {
    highlights(l, scene, input)
    seeds(l, scene, input.now, brushes)
    labels(l, scene, text)
    particles(scene)
}

private fun DrawScope.ring(
    x: Float,
    y: Float,
    r: Float,
    color: Color,
    width: Float,
    dashed: Boolean = false,
) {
    drawCircle(
        color,
        r,
        Offset(x, y),
        style =
            Stroke(
                width = width,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(width * DASH_ON, width * DASH_OFF)) else null,
            ),
    )
}

private fun DrawScope.highlights(
    l: BoardLayout,
    scene: BoardScene,
    input: OverlayInput,
) {
    val b = input.board
    val now = input.now
    val pulse = 0.5f + 0.5f * sin(now / PULSE_MS).toFloat()
    val w = l.cell * LINE
    // Leçon : la case à toucher reste éclairée, toutes les autres s'éteignent.
    b.spotlight?.let { lit ->
        l.pits.forEachIndexed { i, p -> if (i != lit) drawCircle(KevColors.Ebony.copy(alpha = DIM_ALPHA), p.r, Offset(p.x, p.y)) }
    }
    // Cases jouables : halo doré qui respire.
    for (i in b.legal) {
        val p = l.pits[i]
        ring(p.x, p.y, p.r + w * 2, KevColors.GoldLight.copy(alpha = 0.25f + pulse * 0.25f), w)
    }
    // Dernier coup : origine marquée et case d'arrivée en pointillés.
    if (!scene.isAnimating) {
        b.lastFrom?.let { drawCircle(KevColors.Ivory.copy(alpha = 0.7f), l.cell * DOT, Offset(l.pits[it].x, l.pits[it].y)) }
        b.lastLanding?.takeIf { it < l.pits.size }?.let {
            val q = l.pits[it]
            ring(q.x, q.y, q.r + w * 3.5f, KevColors.Ivory.copy(alpha = 0.35f), w * 0.75f, dashed = true)
        }
    }
    // Appui : case choisie et aperçu du coup (arrivée, captures).
    val sel = input.pressed
    if (sel >= 0 && sel in b.legal) {
        val p = l.pits[sel]
        drawCircle(KevColors.GoldLight.copy(alpha = 0.12f), p.r, Offset(p.x, p.y))
        ring(p.x, p.y, p.r + w * 2, KevColors.GoldLight, w * 1.5f)
        val pv: MovePreview? = if (b.previewEnabled) b.previews[sel] else null
        if (pv != null) {
            val q = l.pits[pv.last]
            ring(q.x, q.y, q.r + w * 3, KevColors.Ivory.copy(alpha = 0.9f), w, dashed = true)
            for (c in pv.captured) {
                val cp = l.pits[c]
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0x00C45A32), Color(0xFFE6783C).copy(alpha = 0.35f + pulse * 0.3f)),
                        center = Offset(cp.x, cp.y),
                        radius = cp.r * CAPTURE_GLOW,
                    ),
                    cp.r * CAPTURE_GLOW,
                    Offset(cp.x, cp.y),
                )
            }
        }
    }
    // Conseil : onde de jade qui s'élargit.
    if (input.showHint) {
        b.hint?.let {
            val p = l.pits[it]
            val k = (now % HINT_PERIOD).toFloat() / HINT_PERIOD
            ring(p.x, p.y, p.r + w * 2 + k * l.cell * HINT_SPREAD, KevColors.Jade.copy(alpha = 1f - k), w * 1.5f)
        }
    }
    // Éclat sur une case capturée.
    for ((pit, t0) in scene.flashes) {
        val k = ((now - t0).toFloat() / FLASH_MS).coerceIn(0f, 1f)
        val p = l.pits[pit]
        drawCircle(KevColors.GoldLight.copy(alpha = 0.5f * (1 - k)), p.r * (1 + k * 0.4f), Offset(p.x, p.y))
    }
}

private fun DrawScope.seeds(
    l: BoardLayout,
    scene: BoardScene,
    now: Long,
    brushes: SeedBrushes,
) {
    val field = scene.seedField
    val placed = field.seeds.map { it to field.position(l, it, now) }.sortedBy { it.second.z }
    val r = l.seedR
    for ((s, p) in placed) {
        val lift = p.z / l.cell
        // Ombre au sol, plus diffuse quand la graine vole.
        val shadowA = max(0.05f, 0.45f - min(0.3f, p.z / (l.cell * 1.5f)))
        drawOval(
            Color.Black.copy(alpha = shadowA),
            topLeft = Offset(p.x + r * 0.25f - r * (1 + lift), p.y + r * 0.45f - r * 0.6f * (1 + lift)),
            size = Size(r * 2 * (1 + lift), r * 1.2f * (1 + lift)),
        )
        val scale = 1 + p.z / (l.cell * 2.5f)
        translate(p.x, p.y - p.z) {
            rotateRad(s.rot, Offset.Zero) {
                val rx = brushes.rx * scale
                val ry = brushes.ry * scale
                drawOval(brushes.bodies[s.variant], topLeft = Offset(-rx, -ry), size = Size(rx * 2, ry * 2))
                // Hile de la graine et reflet spéculaire.
                drawOval(Color(0x591E0F05), topLeft = Offset(rx * 0.43f, ry * -0.12f), size = Size(rx * 0.24f, ry * 0.44f))
                drawOval(Color(0xBFFFFFFF), topLeft = Offset(-rx * 0.63f, -ry * 0.58f), size = Size(rx * 0.56f, ry * 0.32f))
            }
        }
    }
}

private fun DrawScope.labels(
    l: BoardLayout,
    scene: BoardScene,
    text: TextMeasurer,
) {
    val fs = max(11f * density, l.cell * LABEL)
    val small = TextStyle(fontSize = (fs / fontScale / density).sp, fontWeight = FontWeight.Bold)
    l.labels.forEachIndexed { i, pos ->
        val n = scene.seedField.count(i)
        val w = fs * if (n >= 10) 1.9f else 1.5f
        drawRoundRect(
            Color(0x8C0F0804),
            topLeft = Offset(pos.x - w / 2, pos.y - fs * 0.7f),
            size = Size(w, fs * 1.4f),
            cornerRadius = CornerRadius(fs * 0.7f),
        )
        val m = text.measure(n.toString(), small.copy(color = if (n == 0) KevColors.IvoryFaint else KevColors.Ivory))
        drawText(m, topLeft = Offset(pos.x - m.size.width / 2f, pos.y - m.size.height / 2f))
    }
    // Totaux des greniers : médaillon d'or posé sur le rebord extérieur.
    val big = max(16f * density, l.cell * STORE_LABEL)
    val bigStyle = TextStyle(fontSize = (big / fontScale / density).sp, fontWeight = FontWeight.ExtraBold, color = KevColors.Ink)
    l.stores.forEachIndexed { i, s ->
        val n = scene.seedField.count(12 + i)
        val cx = s.cx
        val cy = if (i == 0) s.y + s.h + big * 0.12f else s.y - big * 0.12f
        val rad = big * 0.95f
        drawCircle(Color(0x73000000), rad, Offset(cx, cy + 2 * density))
        drawCircle(
            Brush.verticalGradient(
                0f to Color(0xFFF6DC94),
                0.55f to KevColors.Gold,
                1f to Color(0xFF8F6420),
                startY = cy - rad,
                endY =
                    cy + rad,
            ),
            rad,
            Offset(cx, cy),
        )
        drawCircle(Color(0xCCFFF0C8), rad, Offset(cx, cy), style = Stroke(width = 1.2f * density))
        val m = text.measure(n.toString(), bigStyle)
        drawText(m, topLeft = Offset(cx - m.size.width / 2f, cy - m.size.height / 2f))
    }
}

private fun DrawScope.particles(scene: BoardScene) {
    for (p in scene.particles) {
        val k = p.remaining
        if (k > 0f) drawCircle(KevColors.GoldLight.copy(alpha = k), p.size * k + 0.5f * density, Offset(p.x, p.y))
    }
}

private const val PULSE_MS = 420.0
private const val LINE = 0.03f
private const val DOT = 0.05f
private const val DASH_ON = 3f
private const val DASH_OFF = 3.5f
private const val CAPTURE_GLOW = 1.3f
private const val HINT_PERIOD = 900L
private const val HINT_SPREAD = 0.25f
private const val FLASH_MS = 600f
private const val LABEL = 0.2f
private const val STORE_LABEL = 0.3f
private const val DIM_ALPHA = 0.5f
