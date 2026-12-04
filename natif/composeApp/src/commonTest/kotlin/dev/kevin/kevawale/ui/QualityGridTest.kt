package dev.kevin.kevawale.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import dev.kevin.kevawale.presentation.board.BoardLayout
import dev.kevin.kevawale.presentation.game.GameViewModel
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kit.a11y.ColorMath
import dev.kevin.kit.a11y.ColorVision
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * La grille de qualité, vérifiée à chaque changement : contraste des textes, couleurs encore distinctes
 * pour un joueur daltonien, taille minimale de tout ce qui se touche.
 */
class QualityGridTest {
    private fun Color.argb(): Long = toArgb().toLong() and 0xFFFFFFFFL

    /** Contraste d'un texte (éventuellement translucide) posé sur un fond opaque. */
    private fun contrast(
        text: Color,
        background: Color,
    ): Double = ColorMath.contrast(ColorMath.over(text.argb(), background.argb()), background.argb())

    /** Les fonds sur lesquels du texte est posé : nuit d'ébène, cartes et dialogues laqués. */
    private val backgrounds = listOf(KevColors.Ebony, KevColors.Ebony2, KevColors.WoodDark)

    @Test
    fun `tous les textes se lisent sur tous les fonds`() {
        val texts =
            mapOf(
                "ivoire" to KevColors.Ivory,
                "ivoire atténué" to KevColors.IvoryDim,
                "ivoire discret" to KevColors.IvoryMuted,
                "or" to KevColors.Gold,
                "or clair" to KevColors.GoldLight,
                "jade" to KevColors.Jade,
                "terre cuite (texte)" to KevColors.TerracottaLight,
            )
        for ((name, text) in texts) {
            for (bg in backgrounds) {
                val c = contrast(text, bg)
                assertTrue(c >= ColorMath.TEXT_CONTRAST, "$name sur ${bg.argb().toString(HEX)} : contraste $c")
            }
        }
    }

    @Test
    fun `le pagne ndop - tout ce qui est ecrit sur le tissu se lit`() {
        val cloths = listOf(KevColors.Ndop, KevColors.NdopNight)
        val onCloth =
            mapOf(
                "écru" to KevColors.Ecru,
                "note écrue" to KevColors.Ecru.copy(alpha = 0.88f),
                "graine" to KevColors.Seed,
                "jade (fait)" to KevColors.Jade,
                "ivoire atténué" to KevColors.IvoryDim,
            )
        for ((name, text) in onCloth) {
            for (bg in cloths) {
                val c = contrast(text, bg)
                assertTrue(c >= ColorMath.TEXT_CONTRAST, "$name sur ${bg.argb().toString(HEX)} : contraste $c")
            }
        }
        // La bande claire : indigo brodé sur écru ; l'écusson « Nouveau » : indigo sur graine.
        assertTrue(contrast(KevColors.Ndop, KevColors.Ecru) >= ColorMath.TEXT_CONTRAST)
        assertTrue(contrast(KevColors.Ndop, KevColors.Seed) >= ColorMath.TEXT_CONTRAST)
        // Le titre brodé : écru sur ses pièces d'indigo.
        assertTrue(contrast(KevColors.Ecru, KevColors.Ndop) >= ColorMath.TEXT_CONTRAST)
    }

    @Test
    fun `le texte du bouton d'action se lit d'un bout a l'autre du degrade d'or`() {
        for (gold in listOf(KevColors.GoldLight, KevColors.Gold, KevColors.GoldDeep)) {
            val c = contrast(KevColors.Ebony, gold)
            assertTrue(c >= ColorMath.TEXT_CONTRAST, "ébène sur ${gold.argb().toString(HEX)} : contraste $c")
        }
    }

    @Test
    fun `les bandeaux indigo gardent un texte lisible`() {
        val banner = Color(ColorMath.over(KevColors.Indigo.copy(alpha = 0.9f).argb(), KevColors.Ebony.argb()).toInt())
        for (text in listOf(KevColors.Ivory, KevColors.Gold, KevColors.GoldLight)) {
            assertTrue(contrast(text, banner) >= ColorMath.TEXT_CONTRAST)
        }
    }

    @Test
    fun `les couleurs qui portent un sens restent distinctes pour un joueur daltonien`() {
        // Atteint / manqué, joueur / adversaire, action / information : jamais deux teintes confondues.
        val meaningful =
            listOf(
                KevColors.Gold.argb(),
                KevColors.Jade.argb(),
                KevColors.TerracottaLight.argb(),
                KevColors.Indigo.argb(),
                KevColors.Ivory.argb(),
                GameViewModel.GOLD,
                GameViewModel.TERRACOTTA,
            ).distinct()
        assertTrue(ColorMath.minDelta(meaningful, null) >= ColorMath.CONFUSION_DELTA)
        for (vision in ColorVision.entries) {
            val d = ColorMath.minDelta(meaningful, vision)
            assertTrue(d >= ColorMath.CONFUSION_DELTA, "$vision : écart minimal $d")
        }
    }

    @Test
    fun `tout ce qui se touche fait au moins 44 dp - le bouton principal 240 par 52`() {
        val targets = listOf(Dimens.buttonHeight, Dimens.buttonHeightSmall, Dimens.buttonHeightLarge, Dimens.iconButton, Dimens.touchTarget)
        assertTrue(targets.all { it >= MIN_TARGET.dp }, "cibles : $targets")
        assertTrue(Dimens.playMinWidth >= 240.dp && Dimens.buttonHeightLarge >= 52.dp)
    }

    @Test
    fun `les cases du plateau restent touchables sur un petit telephone - debout comme couche`() {
        // Place laissée au plateau (en dp) : petit téléphone 360 × 640 avec le bandeau de leçon, puis couché.
        val boards = listOf(336f to 440f, 336f to 500f, 616f to 220f, 388f to 640f)
        for ((w, h) in boards) {
            val layout = BoardLayout.compute(w, h)
            assertTrue(layout.touchDiameter >= MIN_TARGET, "plateau $w × $h : case touchable de ${layout.touchDiameter} dp")
            // Deux cases voisines ne se disputent pas le même toucher : le centre de chacune lui revient.
            layout.pits.forEachIndexed { i, p -> assertTrue(layout.hitPit(p.x, p.y) == i) }
        }
    }

    private companion object {
        const val MIN_TARGET = 44f
        const val HEX = 16
    }
}
