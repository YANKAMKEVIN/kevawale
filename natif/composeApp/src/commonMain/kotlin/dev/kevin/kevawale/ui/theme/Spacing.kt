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
    val cardRadius = 18.dp
    val dialogRadius = 26.dp
    val edgeSwipe = 24.dp
    val pip = 7.dp
}
