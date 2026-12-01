package dev.kevin.kevawale.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevawale.presentation.game.ToastMessage
import dev.kevin.kevawale.presentation.game.ToastUiState
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.toast_capture
import dev.kevin.kevawale.resources.toast_capture_by
import dev.kevin.kevawale.resources.toast_empty_pit
import dev.kevin.kevawale.resources.toast_famine
import dev.kevin.kevawale.resources.toast_follow_coach
import dev.kevin.kevawale.resources.toast_grand_slam
import dev.kevin.kevawale.resources.toast_must_feed
import dev.kevin.kevawale.resources.toast_not_your_pit
import dev.kevin.kevawale.resources.toast_not_your_turn
import dev.kevin.kevawale.resources.toast_stalled
import dev.kevin.kevawale.ui.text.playerName
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Bandeau éphémère : captures en or, informations en indigo. Chaque nouveau message rejoue l'apparition. */
@Composable
fun GameToast(
    toast: ToastUiState?,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(toast) }
    LaunchedEffect(toast?.id) {
        if (toast == null) return@LaunchedEffect
        shown = toast
        visible = true
        delay(if (toast.message is ToastMessage.Lesson) LESSON_MS else TOAST_MS)
        visible = false
    }
    AnimatedVisibility(
        visible && shown != null,
        modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit =
            fadeOut() + scaleOut(targetScale = 0.95f),
    ) {
        val t = shown ?: return@AnimatedVisibility
        val bg = if (t.isInfo) KevColors.Indigo.copy(alpha = 0.92f) else Color(0xF23C2010)
        Text(
            text = toastText(t.message),
            style = KevTheme.type.button.copy(color = if (t.isInfo) KevColors.Ivory else KevColors.GoldLight),
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .widthIn(max = Dimens.contentMaxWidth)
                    .padding(horizontal = Spacing.xl)
                    .clip(CircleShape)
                    .background(bg)
                    .border(Dimens.border, KevColors.Gold.copy(alpha = 0.6f), CircleShape)
                    .padding(horizontal = Spacing.xl, vertical = Spacing.m)
                    .testTag("bandeau")
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun toastText(m: ToastMessage): String =
    when (m) {
        is ToastMessage.Capture ->
            if (m.by == null) {
                stringResource(Res.string.toast_capture, m.gain)
            } else {
                stringResource(Res.string.toast_capture_by, playerName(m.by), m.gain)
            }
        ToastMessage.GrandSlam -> stringResource(Res.string.toast_grand_slam)
        ToastMessage.Famine -> stringResource(Res.string.toast_famine)
        ToastMessage.Stalled -> stringResource(Res.string.toast_stalled)
        ToastMessage.MustFeed -> stringResource(Res.string.toast_must_feed)
        ToastMessage.NotYourPit -> stringResource(Res.string.toast_not_your_pit)
        ToastMessage.EmptyPit -> stringResource(Res.string.toast_empty_pit)
        ToastMessage.NotYourTurn -> stringResource(Res.string.toast_not_your_turn)
        ToastMessage.FollowCoach -> stringResource(Res.string.toast_follow_coach)
        is ToastMessage.Lesson -> m.text
    }

private const val TOAST_MS = 1800L
private const val LESSON_MS = 4200L
