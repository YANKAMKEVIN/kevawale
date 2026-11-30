package dev.kevin.kevawale.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevawale.presentation.board.BoardLayout
import dev.kevin.kevawale.presentation.board.Box
import dev.kevin.kevawale.ui.theme.KevColors
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Couche statique du plateau (portage de paint.ts) : bois peint verni, double filet d'or,
 * bande de triangles et creux sculptés. Dessinée une fois par taille d'écran (drawWithCache).
 */
internal fun DrawScope.paintBoard(
    l: BoardLayout,
    wood: ImageBitmap?,
) {
    val b = l.board
    val radius = l.radius
    val rr = RoundRect(b.x, b.y, b.x + b.w, b.y + b.h, CornerRadius(radius))
    val shape = Path().apply { addRoundRect(rr) }
    boardBody(l, wood, shape)
    // Biseau et double filet d'or.
    drawPath(shape, Color(0x40FFDCA0), style = Stroke(width = l.cell * BEVEL))
    val inset = l.cell * INSET
    drawRoundRect(
        KevColors.Gold.copy(alpha = 0.7f),
        topLeft = Offset(b.x + inset, b.y + inset),
        size = Size(b.w - inset * 2, b.h - inset * 2),
        cornerRadius = CornerRadius(radius - inset),
        style = Stroke(width = l.cell * FILET),
    )
    // Bande de motifs entre les deux rangées.
    val p0 = l.pits[0]
    val p5 = l.pits[5]
    val p11 = l.pits[11]
    val size = l.cell * BAND
    if (!l.portrait) {
        val y = (p0.y + p11.y) / 2
        triangleBand(p0.x - p0.r, y, p5.x + p5.r, y, size)
    } else {
        val x = (p0.x + p11.x) / 2
        triangleBand(x, p0.y + p0.r, x, p5.y - p5.r, size)
    }
    for (p in l.pits) bowl(p.x, p.y, p.r, p.r, null, l.cell)
    for (s in l.stores) bowl(s.cx, s.cy, s.w / 2, s.h / 2, min(s.w, s.h) / 2, l.cell)
}

/** Ombre portée, bois peint (ou grain de secours), vernis et vignettage. */
private fun DrawScope.boardBody(
    l: BoardLayout,
    wood: ImageBitmap?,
    shape: Path,
) {
    val b = l.board
    val radius = l.radius
    // Ombre portée douce sous le plateau.
    for (k in 1..SHADOW_STEPS) {
        val grow = l.cell * SHADOW_GROW * k
        val off = l.cell * SHADOW_OFFSET
        drawRoundRect(
            Color.Black.copy(alpha = SHADOW_ALPHA / k),
            topLeft = Offset(b.x - grow, b.y - grow + off),
            size = Size(b.w + grow * 2, b.h + grow * 2),
            cornerRadius = CornerRadius(radius + grow),
        )
    }
    drawPath(shape, KevColors.WoodDark)
    clipPath(shape) {
        if (wood != null) {
            drawRect(ShaderBrush(ImageShader(wood, TileMode.Repeated, TileMode.Repeated)), Offset(b.x, b.y), Size(b.w, b.h))
            drawRect(Color(0x40281206), Offset(b.x, b.y), Size(b.w, b.h))
        } else {
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFF3D200F), KevColors.Wood, Color(0xFF2A150A)),
                    Offset(b.x, b.y),
                    Offset(
                        b.x + b.w,
                        b.y + b.h,
                    ),
                ),
            )
        }
        drawRect(
            Brush.linearGradient(
                0f to Color(0x29FFDCAA),
                0.5f to Color(0x05FFDCAA),
                1f to Color(0x40000000),
                start = Offset(b.x, b.y),
                end = Offset(b.x + b.w * SHEEN_X, b.y + b.h),
            ),
            Offset(b.x, b.y),
            Size(b.w, b.h),
        )
        drawRect(
            Brush.radialGradient(
                listOf(Color.Transparent, Color(0x59000000)),
                center = Offset(b.cx, b.cy),
                radius = max(b.w, b.h) * VIGNETTE,
            ),
            Offset(b.x, b.y),
            Size(b.w, b.h),
        )
    }
}

private fun DrawScope.triangleBand(
    x0: Float,
    y0: Float,
    x1: Float,
    y1: Float,
    size: Float,
) {
    val len = hypot(x1 - x0, y1 - y0)
    val n = max(2, floor(len / (size * 1.6f)).toInt())
    val ux = (x1 - x0) / len
    val uy = (y1 - y0) / len
    val nx = -uy
    val ny = ux
    val gold = Path()
    val clay = Path()
    for (i in 0 until n) {
        val t = (i + 0.5f) / n
        val cx = x0 + (x1 - x0) * t
        val cy = y0 + (y1 - y0) * t
        val flip = if (i % 2 == 0) 1 else -1
        val p = if (i % 2 == 0) gold else clay
        p.moveTo(cx - ux * size * 0.6f - nx * size * 0.4f * flip, cy - uy * size * 0.6f - ny * size * 0.4f * flip)
        p.lineTo(cx + ux * size * 0.6f - nx * size * 0.4f * flip, cy + uy * size * 0.6f - ny * size * 0.4f * flip)
        p.lineTo(cx + nx * size * 0.45f * flip, cy + ny * size * 0.45f * flip)
        p.close()
    }
    drawPath(gold, KevColors.Gold.copy(alpha = 0.55f))
    drawPath(clay, KevColors.Terracotta.copy(alpha = 0.45f))
}

/** Un creux sculpté : lèvre claire, fond en dégradé décentré, ombre intérieure, filet d'or. */
private fun DrawScope.bowl(
    x: Float,
    y: Float,
    rx: Float,
    ry: Float,
    corner: Float?,
    cell: Float,
) {
    val box = Box(x - rx, y - ry, rx * 2, ry * 2)
    val path =
        Path().apply {
            if (corner == null) {
                addOval(Rect(box.x, box.y, box.x + box.w, box.y + box.h))
            } else {
                addRoundRect(RoundRect(box.x, box.y, box.x + box.w, box.y + box.h, CornerRadius(corner)))
            }
        }
    // Lèvre : reflet clair décalé vers le bas, puis la lèvre sombre.
    translate(top = cell * LIP_OFFSET) { drawPath(path, Color(0x40FFD296)) }
    drawPath(path, Brush.verticalGradient(listOf(Color(0xE60A0400), Color(0xE6784623)), startY = y - ry, endY = y + ry))
    clipPath(path) {
        drawRect(
            Brush.radialGradient(
                0f to Color(0xFF5A321A),
                0.6f to Color(0xFF2E170B),
                1f to Color(0xFF0E0603),
                center = Offset(x + rx * 0.25f, y + ry * 0.3f),
                radius = max(rx, ry) * 1.05f,
            ),
            Offset(box.x, box.y),
            Size(box.w, box.h),
        )
        // Ombre intérieure en haut : le bord supérieur du creux masque la lumière.
        drawPath(
            path,
            Brush.verticalGradient(listOf(Color(0x8C000000), Color.Transparent), startY = y - ry, endY = y - ry * INNER_SHADOW_END),
        )
    }
    drawPath(path, KevColors.Gold.copy(alpha = 0.55f), style = Stroke(width = cell * BOWL_FILET))
}

private const val SHADOW_STEPS = 4
private const val SHADOW_GROW = 0.04f
private const val SHADOW_OFFSET = 0.18f
private const val SHADOW_ALPHA = 0.28f
private const val SHEEN_X = 0.3f
private const val VIGNETTE = 0.7f
private const val BEVEL = 0.03f
private const val INSET = 0.12f
private const val FILET = 0.022f
private const val BAND = 0.13f
private const val LIP_OFFSET = 0.022f
private const val INNER_SHADOW_END = 0.2f
private const val BOWL_FILET = 0.018f
