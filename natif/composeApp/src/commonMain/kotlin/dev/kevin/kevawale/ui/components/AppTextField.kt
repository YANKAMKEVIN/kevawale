package dev.kevin.kevawale.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing

/** Champ de saisie laqué, filet d'or, assorti aux boutons : une étiquette au-dessus, une indication tant qu'il est vide. */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    /** Posé sur le champ lui-même (étiquette de test, saisie). */
    fieldModifier: Modifier = Modifier,
    placeholder: String = "",
    style: TextStyle = KevTheme.type.body,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onDone: () -> Unit = {},
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    val centered = style.textAlign == TextAlign.Center
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(label, style = KevTheme.type.label)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = style.copy(color = KevColors.Ivory),
            cursorBrush = SolidColor(KevColors.GoldLight),
            keyboardOptions = keyboardOptions,
            keyboardActions = KeyboardActions(onDone = { onDone() }, onGo = { onDone() }),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }.then(fieldModifier),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.buttonHeight)
                        .background(KevColors.Ebony2, shape)
                        .border(Dimens.border, KevColors.Gold.copy(alpha = BORDER_ALPHA), shape)
                        .padding(horizontal = Spacing.l, vertical = Spacing.s),
                    contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text(placeholder, style = style.copy(color = KevColors.IvoryFaint))
                    inner()
                }
            },
        )
    }
}

private const val BORDER_ALPHA = 0.5f
