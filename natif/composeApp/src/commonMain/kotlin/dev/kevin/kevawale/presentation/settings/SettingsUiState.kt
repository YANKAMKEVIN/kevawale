package dev.kevin.kevawale.presentation.settings

import dev.kevin.kevawale.domain.model.AnimSpeed

data class SettingsUiState(
    val music: Float = 0.5f,
    val sfx: Float = 0.8f,
    val haptics: Boolean = true,
    val preview: Boolean = true,
    val speed: AnimSpeed = AnimSpeed.NORMAL,
    /** Premier appui sur « Effacer » : le bouton demande confirmation. */
    val isResetArmed: Boolean = false,
)

sealed interface SettingsEvent {
    data class MusicChanged(
        val value: Float,
    ) : SettingsEvent

    data class SfxChanged(
        val value: Float,
    ) : SettingsEvent

    data object HapticsToggled : SettingsEvent

    data object PreviewToggled : SettingsEvent

    data class SpeedSelected(
        val speed: AnimSpeed,
    ) : SettingsEvent

    data object ResetClicked : SettingsEvent

    data object BackClicked : SettingsEvent
}
