package dev.kevin.kevawale.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : palette sombre et chaude, typographie embarquée, Material 3 pour les composants système. */
@Composable
fun KevAwaleTheme(content: @Composable () -> Unit) {
    val scheme =
        darkColorScheme(
            primary = KevColors.Gold,
            onPrimary = KevColors.Ink,
            secondary = KevColors.Terracotta,
            onSecondary = KevColors.Ivory,
            tertiary = KevColors.Indigo,
            background = KevColors.Ebony,
            onBackground = KevColors.Ivory,
            surface = KevColors.Ebony2,
            onSurface = KevColors.Ivory,
            surfaceVariant = KevColors.WoodDark,
            onSurfaceVariant = KevColors.IvoryDim,
            outline = KevColors.GoldDeep,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalKevTypography provides kevTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `KevTheme.type.title`. */
object KevTheme {
    val type: KevTypography
        @Composable @ReadOnlyComposable
        get() = LocalKevTypography.current
}
