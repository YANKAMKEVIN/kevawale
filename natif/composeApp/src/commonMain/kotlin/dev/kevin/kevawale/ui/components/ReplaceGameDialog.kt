package dev.kevin.kevawale.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.replace_body
import dev.kevin.kevawale.resources.replace_cancel
import dev.kevin.kevawale.resources.replace_confirm
import dev.kevin.kevawale.resources.replace_title
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** Demande avant de lancer une partie qui effacerait celle en cours (une seule partie est enregistrée). */
@Composable
fun ReplaceGameDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(Dimens.dialogRadius)
        Column(
            modifier =
                Modifier
                    .testTag("confirmer-nouvelle-partie")
                    .widthIn(max = Dimens.menuMaxWidth + Spacing.xxl)
                    .background(KevColors.Ebony2, shape)
                    .border(Dimens.border, KevColors.Gold.copy(alpha = BORDER_ALPHA), shape)
                    .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                stringResource(Res.string.replace_title),
                style = KevTheme.type.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(Res.string.replace_body), style = KevTheme.type.body, textAlign = TextAlign.Center)
            val w = Modifier.fillMaxWidth()
            AppButton(stringResource(Res.string.replace_confirm), onConfirm, w.testTag("nouvelle-partie"), ButtonStyle.PRIMARY)
            AppButton(stringResource(Res.string.replace_cancel), onDismiss, w.testTag("garder-partie"), ButtonStyle.GHOST)
        }
    }
}

private const val BORDER_ALPHA = 0.5f

@Preview
@Composable
private fun ReplaceGameDialogPreview() {
    KevAwaleTheme { ReplaceGameDialog(onConfirm = {}, onDismiss = {}) }
}
