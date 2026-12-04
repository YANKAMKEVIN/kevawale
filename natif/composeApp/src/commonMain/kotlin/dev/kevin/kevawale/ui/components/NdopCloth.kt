package dev.kevin.kevawale.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors

// Le pagne ndop : indigo teint en réserve, cousu au fil écru. Ces briques dessinent la matière de tout
// ce qui se touche (bandes, cartes, fenêtres) ; le tableau peint reste le décor dessous.

/**
 * Le motif en réserve : à chaque nœud d'un quadrillage écru, un anneau et un point. [alpha] règle sa
 * présence (plein sur le pan de l'accueil, discret sous le texte d'une fenêtre). Calculé une fois par taille.
 */
fun Modifier.ndopMotif(alpha: Float = 1f): Modifier =
    drawWithCache {
        val cell = Dimens.ndopCell.toPx()
        val line = Dimens.ndopLine.toPx()
        val grid = KevColors.Ecru.copy(alpha = GRID_ALPHA * alpha)
        val ring = KevColors.Ecru.copy(alpha = RING_ALPHA * alpha)
        val dot = KevColors.Ecru.copy(alpha = DOT_ALPHA * alpha)
        onDrawBehind {
            var x = cell - line / 2
            while (x < size.width) {
                drawLine(grid, Offset(x, 0f), Offset(x, size.height), line)
                x += cell
            }
            var y = cell - line / 2
            while (y < size.height) {
                drawLine(grid, Offset(0f, y), Offset(size.width, y), line)
                y += cell
            }
            var cy = cell / 2
            while (cy < size.height + cell) {
                var cx = cell / 2
                while (cx < size.width + cell) {
                    drawCircle(ring, cell * RING_RADIUS, Offset(cx, cy), style = Stroke(line))
                    drawCircle(dot, cell * DOT_RADIUS, Offset(cx, cy))
                    cx += cell
                }
                cy += cell
            }
        }
    }

/**
 * Une pièce de tissu cousue : ombre dure sous la pièce ([raised]), indigo (ou [fill]), couture en
 * pointillé à [Dimens.stitchInset] du bord, et un liseré plein de couleur [accent] quand elle est choisie.
 * La pièce occupe tout l'élément : l'ombre déborde en bas, à l'intérieur de [Dimens.clothDrop].
 */
fun Modifier.ndopPiece(
    fill: Color = KevColors.Ndop,
    shade: Color = KevColors.NdopNight,
    stitch: Color = KevColors.Ecru.copy(alpha = STITCH_ALPHA),
    accent: Color? = null,
    raised: Boolean = true,
    sink: Float = 0f,
): Modifier =
    drawWithCache {
        val drop = if (raised) Dimens.clothDrop.toPx() else 0f
        val corner = CornerRadius(Dimens.clothCorner.toPx())
        val face = Size(size.width, size.height - drop)
        val down = drop * sink
        val inset = Dimens.stitchInset.toPx()
        val dash = Dimens.stitchDash.toPx()
        val stitchStroke = Stroke(Dimens.stitchWidth.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * DASH_GAP)))
        val accentStroke = Stroke(Dimens.accentWidth.toPx())
        onDrawBehind {
            if (raised) drawRoundRect(shade, Offset(0f, drop), face, corner)
            drawRoundRect(fill, Offset(0f, down), face, corner)
            drawRoundRect(
                stitch,
                Offset(inset, inset + down),
                Size(face.width - 2 * inset, face.height - 2 * inset),
                CornerRadius((corner.x - inset).coerceAtLeast(0f)),
                style = stitchStroke,
            )
            if (accent != null) drawRoundRect(accent, Offset(0f, down), face, corner, style = accentStroke)
        }
    }

/**
 * La lisière qui borde le pagne : un ruban terre semé de triangles écrus, entre deux filets écrus.
 * [vertical] : le ruban court de haut en bas (pan posé à droite, téléphone couché). Muette pour les
 * lecteurs d'écran.
 */
@Composable
fun Selvage(
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
) {
    Canvas(modifier.clearAndSetSemantics {}) {
        val edge = Dimens.selvageEdge.toPx()
        drawRect(KevColors.Earth)
        if (vertical) {
            rotateQuarter { w, h -> drawSelvage(w, h, edge) }
        } else {
            drawSelvage(size.width, size.height, edge)
        }
    }
}

/** Les graines brodées au bout d'une bande : [count] petites graines de couleur [color]. */
@Composable
fun SeedRow(
    count: Int,
    modifier: Modifier = Modifier,
    color: Color = KevColors.Seed,
    lift: (Int) -> Float = { 0f },
) {
    Row(
        modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Dimens.seedGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i -> Seed(color, Dimens.seed, lift(i)) }
    }
}

/** Les graines en colonne, au bout d'une bande étroite. */
@Composable
fun SeedColumn(
    count: Int,
    color: Color = KevColors.Seed,
) {
    Column(
        Modifier.clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(Dimens.seedGap),
    ) {
        repeat(count) { Seed(color, Dimens.seed, 0f) }
    }
}

@Composable
private fun Seed(
    color: Color,
    size: Dp,
    lift: Float,
) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        val c = Offset(r, r - lift * r * SEED_HOP)
        drawCircle(color, r, c)
        drawCircle(SEED_SHADE, r * SEED_SHADE_RADIUS, c + Offset(r * SEED_SHADE_SHIFT, r * SEED_SHADE_SHIFT))
        drawCircle(color, r * SEED_SHADE_RADIUS, c - Offset(r * SEED_SHADE_SHIFT, r * SEED_SHADE_SHIFT) / 2f)
    }
}

/** Dessine dans un repère tourné d'un quart de tour : la largeur devient la hauteur. */
private inline fun DrawScope.rotateQuarter(block: DrawScope.(Float, Float) -> Unit) {
    val w = size.width
    val h = size.height
    drawContext.transform.apply {
        translate(w, 0f)
        rotate(QUARTER, Offset.Zero)
    }
    block(h, w)
    drawContext.transform.apply {
        rotate(-QUARTER, Offset.Zero)
        translate(-w, 0f)
    }
}

/** Le ruban couché de [w] × [h] : filets en haut et en bas, triangles entre les deux. */
private fun DrawScope.drawSelvage(
    w: Float,
    h: Float,
    edge: Float,
) {
    drawRect(KevColors.Ecru, Offset.Zero, Size(w, edge))
    drawRect(KevColors.Ecru, Offset(0f, h - edge), Size(w, edge))
    val band = h - 2 * edge
    val step = band
    val tri = Path()
    var x = 0f
    while (x < w) {
        tri.moveTo(x, edge + band)
        tri.lineTo(x + step / 2, edge)
        tri.lineTo(x + step, edge + band)
        tri.close()
        x += step * 2
    }
    drawPath(tri, KevColors.Ecru)
}

private val SEED_SHADE = Color(0x38000000)
private const val GRID_ALPHA = 0.36f
private const val RING_ALPHA = 0.5f
private const val DOT_ALPHA = 0.55f
private const val RING_RADIUS = 0.17f
private const val DOT_RADIUS = 0.05f
private const val STITCH_ALPHA = 0.82f
private const val DASH_GAP = 0.8f
private const val QUARTER = 90f
private const val SEED_HOP = 0.7f
private const val SEED_SHADE_RADIUS = 0.62f
private const val SEED_SHADE_SHIFT = 0.28f
