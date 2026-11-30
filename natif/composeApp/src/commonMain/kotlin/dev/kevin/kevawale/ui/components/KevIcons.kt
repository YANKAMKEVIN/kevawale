package dev.kevin.kevawale.ui.components

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import dev.kevin.kevawale.ui.theme.KevColors

/** Icônes vectorielles au trait (mêmes tracés que le jeu web), sans dépendance. */
object KevIcons {
    val Menu: ImageVector by lazy { stroke("menu", "M4 7h16M4 12h16M4 17h16") }
    val Undo: ImageVector by lazy { stroke("undo", "M9 14L4 9l5-5", "M4 9h10a6 6 0 010 12h-3") }
    val Hint: ImageVector by lazy {
        stroke("hint", "M9 18h6M10 21h4", "M12 3a6 6 0 00-3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0012 3z")
    }
    val Back: ImageVector by lazy { stroke("back", "M15 18l-6-6 6-6") }
    val Lock: ImageVector by lazy {
        stroke("lock", "M7 11h10a2 2 0 012 2v6a2 2 0 01-2 2H7a2 2 0 01-2-2v-6a2 2 0 012-2z", "M8 11V7a4 4 0 018 0v4")
    }
    val Star: ImageVector by lazy {
        ImageVector
            .Builder("star", 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = addPathNodes("M12 2.5l2.9 6.1 6.6.8-4.9 4.6 1.3 6.6L12 17.3l-5.9 3.3 1.3-6.6-4.9-4.6 6.6-.8z"),
                fill = SolidColor(KevColors.GoldLight),
            ).build()
    }

    private fun stroke(
        name: String,
        vararg paths: String,
    ): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(KevColors.Ivory),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
}
