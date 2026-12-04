package dev.kevin.kevawale.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevTheme

/** Les trois rangs de bouton du jeu. */
enum class ButtonStyle { PRIMARY, NORMAL, GHOST }

/**
 * Bouton du jeu : une bande de pagne cousue ([Strip]), libellé centré. PRIMARY : bande écrue, libellé
 * brodé indigo ; NORMAL : indigo ; GHOST : indigo de l'envers, plus sourd.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.NORMAL,
    enabled: Boolean = true,
    small: Boolean = false,
) {
    val tone =
        when (style) {
            ButtonStyle.PRIMARY -> StripTone.MAIN
            ButtonStyle.NORMAL -> StripTone.CLOTH
            ButtonStyle.GHOST -> StripTone.DEEP
        }
    Strip(
        text,
        onClick,
        modifier,
        tone = tone,
        minHeight = if (small) Dimens.buttonHeightSmall else Dimens.buttonHeight,
        centered = true,
        enabled = enabled,
        nameStyle =
            if (style == ButtonStyle.PRIMARY &&
                !small
            ) {
                KevTheme.type.strip.copy(fontSize = KevTheme.type.title.fontSize * PRIMARY_SCALE)
            } else {
                null
            },
    )
}

/** Le libellé brodé d'un bouton principal, un peu plus petit que celui de la bande d'accueil. */
private const val PRIMARY_SCALE = 0.75f
