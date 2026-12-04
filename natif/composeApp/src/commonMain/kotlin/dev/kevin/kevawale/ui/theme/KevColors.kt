package dev.kevin.kevawale.ui.theme

import androidx.compose.ui.graphics.Color

/** Palette de la direction artistique (identique au jeu web) : ébène, bois, or bruni, terre cuite, indigo, ivoire. */
object KevColors {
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
