package dev.kevin.kevawale.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.online_leave
import dev.kevin.kevawale.resources.pause_quit
import dev.kevin.kevawale.resources.pause_resign
import dev.kevin.kevawale.resources.pause_restart
import dev.kevin.kevawale.resources.pause_resume
import dev.kevin.kevawale.resources.pause_title
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Pause : feuille du système qui monte du bas (glisser pour la refermer = continuer). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PauseSheet(
    canResign: Boolean,
    online: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onResign: () -> Unit,
    onQuit: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onResume,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KevColors.Ndop,
        scrimColor = KevColors.Scrim,
        modifier = Modifier.testTag("pause"),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(stringResource(Res.string.pause_title), style = KevTheme.type.title)
            val w = Modifier.fillMaxWidth().widthIn(max = Dimens.menuMaxWidth)
            AppButton(stringResource(Res.string.pause_resume), onResume, w.testTag("continuer"), ButtonStyle.PRIMARY)
            if (!online) AppButton(stringResource(Res.string.pause_restart), onRestart, w.testTag("recommencer"))
            if (canResign) AppButton(stringResource(Res.string.pause_resign), onResign, w.testTag("abandonner"))
            // En ligne, rien n'est gardé : on quitte le salon et l'ami en est prévenu.
            AppButton(
                stringResource(if (online) Res.string.online_leave else Res.string.pause_quit),
                onQuit,
                w.testTag("quitter"),
                ButtonStyle.GHOST,
            )
        }
    }
}
