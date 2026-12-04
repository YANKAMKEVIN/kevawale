package dev.kevin.kevawale.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette (identique au jeu web). Le décor : ébène, bois, or bruni, terre cuite, ivoire, et le tableau peint.
 * Par-dessus, tout ce qui se touche est un pagne ndop : indigo teint en réserve ([Ndop], [NdopNight]),
 * motif et coutures au fil écru ([Ecru]), lisière terre ([Earth]), graines jaunes ([Seed]) au bout des bandes.
 */
object KevColors {
    /** L'indigo du pagne : fond des bandes, des cartes et des fenêtres. */
    val Ndop = Color(0xFF18226A)

    /** L'indigo de l'envers et des ombres dures sous les bandes. */
    val NdopNight = Color(0xFF0E1548)

    /** Le fil et la réserve du ndop : texte sur indigo, coutures, bande principale. */
    val Ecru = Color(0xFFF2ECDC)

    /** L'écru assombri : tranche de la bande principale. */
    val EcruShade = Color(0xFFB9B19A)

    /** La terre des triangles de la lisière et de l'ombre portée du titre. */
    val Earth = Color(0xFFB5501C)

    /** Les graines brodées au bout des bandes, les étoiles et le choix en cours. */
    val Seed = Color(0xFFF6C445)

    val Ebony = Color(0xFF120A06)
    val Ebony2 = Color(0xFF1D110A)
    val WoodDark = Color(0xFF2C170C)
    val Wood = Color(0xFF4A2814)
    val WoodLight = Color(0xFF7A4A26)
    val Gold = Color(0xFFD4A64A)
    val GoldLight = Color(0xFFF3D98E)
    val GoldDeep = Color(0xFF9C7428)
    val Terracotta = Color(0xFFC45A32)

    /** Terre cuite éclaircie, pour le texte : lisible sur le bois sombre (contraste ≥ 4,5). */
    val TerracottaLight = Color(0xFFE07A50)
    val Indigo = Color(0xFF2B3A67)
    val Ivory = Color(0xFFF5E9CF)
    val IvoryDim = Color(0xB3F5E9CF)

    /** Ivoire discret, mais encore lisible : le plus pâle qu'un texte puisse prendre. */
    val IvoryMuted = Color(0x99F5E9CF)

    /** Décor seulement (filets, étoiles éteintes) : trop pâle pour un texte. */
    val IvoryFaint = Color(0x59F5E9CF)
    val Jade = Color(0xFF78DCAA)
    val Ink = Color(0xFF2A1608)
    val Scrim = Color(0xB3080402)
    val Transparent = Color.Transparent
}
