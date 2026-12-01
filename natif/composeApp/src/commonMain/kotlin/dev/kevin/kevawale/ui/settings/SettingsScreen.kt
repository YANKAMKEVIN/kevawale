package dev.kevin.kevawale.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.model.AnimSpeed
import dev.kevin.kevawale.presentation.settings.SettingsEvent
import dev.kevin.kevawale.presentation.settings.SettingsUiState
import dev.kevin.kevawale.presentation.settings.SettingsViewModel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.settings_haptics
import dev.kevin.kevawale.resources.settings_music
import dev.kevin.kevawale.resources.settings_off
import dev.kevin.kevawale.resources.settings_on
import dev.kevin.kevawale.resources.settings_preview
import dev.kevin.kevawale.resources.settings_reset
import dev.kevin.kevawale.resources.settings_reset_confirm
import dev.kevin.kevawale.resources.settings_sfx
import dev.kevin.kevawale.resources.settings_speed
import dev.kevin.kevawale.resources.settings_title
import dev.kevin.kevawale.resources.settings_volume_value
import dev.kevin.kevawale.resources.speed_brisk
import dev.kevin.kevawale.resources.speed_calm
import dev.kevin.kevawale.resources.speed_normal
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.LocalUiFeedback
import dev.kevin.kevawale.ui.components.MenuScaffold
import dev.kevin.kevawale.ui.components.Segmented
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreenContent(state, viewModel::onEvent)
}

@Composable
fun SettingsScreenContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    MenuScaffold(
        title = stringResource(Res.string.settings_title),
        onBack = { onEvent(SettingsEvent.BackClicked) },
        tag = "ecran-reglages",
    ) {
        Volume(stringResource(Res.string.settings_music), state.music, "musique") { onEvent(SettingsEvent.MusicChanged(it)) }
        Volume(stringResource(Res.string.settings_sfx), state.sfx, "effets") { onEvent(SettingsEvent.SfxChanged(it)) }
        Toggle(stringResource(Res.string.settings_haptics), state.haptics, "vibrations") { onEvent(SettingsEvent.HapticsToggled) }
        Toggle(stringResource(Res.string.settings_preview), state.preview, "apercu") { onEvent(SettingsEvent.PreviewToggled) }
        Text(stringResource(Res.string.settings_speed), style = KevTheme.type.label, modifier = Modifier.fillMaxWidth())
        Segmented(
            options =
                listOf(
                    stringResource(Res.string.speed_calm) to AnimSpeed.CALM,
                    stringResource(Res.string.speed_normal) to AnimSpeed.NORMAL,
                    stringResource(Res.string.speed_brisk) to AnimSpeed.BRISK,
                ),
            selected = state.speed,
            onSelect = { onEvent(SettingsEvent.SpeedSelected(it)) },
            tagPrefix = "vitesse",
        )
        AppButton(
            stringResource(if (state.isResetArmed) Res.string.settings_reset_confirm else Res.string.settings_reset),
            { onEvent(SettingsEvent.ResetClicked) },
            Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("effacer"),
            if (state.isResetArmed) ButtonStyle.PRIMARY else ButtonStyle.GHOST,
            small = true,
        )
    }
}

@Composable
private fun Volume(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit,
) {
    val percent = stringResource(Res.string.settings_volume_value, (value * PERCENT).roundToInt())
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = KevTheme.type.body, modifier = Modifier.clearAndSetSemantics {})
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            steps = STEPS,
            colors =
                SliderDefaults.colors(
                    thumbColor = KevColors.GoldLight,
                    activeTrackColor = KevColors.Gold,
                    inactiveTrackColor = KevColors.WoodLight,
                    activeTickColor = KevColors.Transparent,
                    inactiveTickColor = KevColors.Transparent,
                ),
            modifier =
                Modifier.testTag("curseur-$tag").semantics {
                    contentDescription = label
                    stateDescription = percent
                },
        )
    }
}

@Composable
private fun Toggle(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val state = stringResource(if (checked) Res.string.settings_on else Res.string.settings_off)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(checked, role = Role.Switch) {
                    feedback()
                    onToggle()
                }.semantics { stateDescription = state }
                .testTag("interrupteur-$tag"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(label, style = KevTheme.type.body, modifier = Modifier.weight(1f))
        Switch(
            modifier = Modifier.clearAndSetSemantics {},
            checked = checked,
            onCheckedChange = null,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = KevColors.Ink,
                    checkedTrackColor = KevColors.Gold,
                    uncheckedThumbColor = KevColors.IvoryDim,
                    uncheckedTrackColor = KevColors.WoodDark,
                    uncheckedBorderColor = KevColors.GoldDeep,
                ),
        )
    }
}

private const val STEPS = 19
private const val PERCENT = 100

@Preview
@Composable
private fun SettingsScreenPreview() {
    KevAwaleTheme { SettingsScreenContent(SettingsUiState(isResetArmed = true), onEvent = {}) }
}
