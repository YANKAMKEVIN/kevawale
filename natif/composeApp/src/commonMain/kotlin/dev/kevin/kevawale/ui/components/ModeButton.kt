package dev.kevin.kevawale.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.kevin.kevawale.ui.theme.Dimens

/**
 * Petit bouton d'un choix secondaire : une bande courte, libellé centré, toujours une cible d'au moins
 * 48 dp de haut. [ghost] : tissu de l'envers, plus sourd.
 */
@Composable
fun ModeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ghost: Boolean = false,
    note: String? = null,
) {
    Strip(
        text,
        onClick,
        modifier,
        note = note,
        tone = if (ghost) StripTone.DEEP else StripTone.CLOTH,
        minHeight = Dimens.stripShort,
        centered = true,
    )
}
