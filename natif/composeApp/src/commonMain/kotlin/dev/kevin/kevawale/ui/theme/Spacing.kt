package dev.kevin.kevawale.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (tokens) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    val buttonHeight = 52.dp
    val buttonHeightLarge = 64.dp
    val touchTarget = 48.dp
    val playMinWidth = 240.dp

    /** En dessous de cette hauteur (téléphone couché), les menus défilent au lieu de se caler. */
    val tallScreen = 560.dp

    /** À partir de cette hauteur, l'écran de partie a la place d'un bandeau de leçon complet. */
    val roomyScreen = 700.dp

    /** Hauteur réservée au bandeau de la première partie (trois lignes de texte). */
    val coachBanner = 92.dp
    val coachBannerCompact = 48.dp

    /** Pied du coup du jour : la place du bouton est réservée, le plateau ne bouge pas quand il apparaît. */
    val dailyFooter = 112.dp
    val buttonHeightSmall = 44.dp
    val iconButton = 46.dp
    val icon = 22.dp
    val avatar = 46.dp
    val portraitLarge = 168.dp
    val portraitCard = 76.dp
    val medal = 96.dp
    val star = 18.dp
    val starBig = 40.dp
    val border = 1.dp
    val contentMaxWidth = 560.dp
    val menuMaxWidth = 340.dp
    val cardRadius = 4.dp
    val dialogRadius = 6.dp

    // Le pagne ndop : motif, coutures, lisière, bandes et graines.
    val ndopCell = 44.dp
    val ndopLine = 1.5.dp
    val clothDrop = 4.dp
    val clothCorner = 4.dp
    val stitchInset = 6.dp
    val stitchDash = 5.dp
    val stitchWidth = 1.5.dp
    val accentWidth = 2.5.dp
    val selvage = 18.dp
    val selvageEdge = 3.dp
    val seed = 9.dp
    val seedGap = 4.dp

    /** La bande principale de l'accueil, celle qu'on touche d'abord. */
    val stripMain = 68.dp
    val strip = 56.dp
    val stripShort = 48.dp

    /** Les pièces d'indigo derrière le titre brodé. */
    val titlePieceGap = 2.dp

    /** Décalage de l'ombre dure, couleur terre, du titre brodé. */
    val titleShadow = 3.dp

    /** Le pan de pagne couché à droite (téléphone couché), au plus. */
    val clothPanel = 420.dp

    /** Portée de l'ombre que le pagne jette sur le tableau. */
    val clothShadow = 30.dp

    /** En dessous de cette largeur, le titre brodé se fait un peu plus petit. */
    val narrowScreen = 360.dp

    /** Largeur de rangée à partir de laquelle deux bandes côte à côte gardent leurs graines. */
    val seededRow = 320.dp
    val edgeSwipe = 24.dp
    val pip = 7.dp
}
