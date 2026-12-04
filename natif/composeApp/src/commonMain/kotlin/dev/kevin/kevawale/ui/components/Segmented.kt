package dev.kevin.kevawale.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing

/** Choix exclusif en pilule (qui commence, vitesse des semailles). */
@Composable
fun <T> Segmented(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "choix",
) {
    val feedback = LocalUiFeedback.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .ndopPiece(fill = KevColors.NdopNight, raised = false, stitch = KevColors.Ecru.copy(alpha = SEGMENT_STITCH))
                .padding(Spacing.xs)
                .selectableGroup(),
    ) {
        options.forEachIndexed { i, (label, value) ->
            val on = value == selected
            val bg by animateColorAsState(if (on) KevColors.Ecru else Color.Transparent)
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.buttonHeightSmall)
                        .clip(RoundedCornerShape(Dimens.clothCorner))
                        .background(bg)
                        .selectable(selected = on, role = Role.RadioButton) {
                            if (!on) {
                                feedback()
                                onSelect(value)
                            }
                        }.testTag("$tagPrefix-$i"),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = KevTheme.type.button.copy(color = if (on) KevColors.Ndop else KevColors.IvoryDim))
            }
        }
    }
}

private const val SEGMENT_STITCH = 0.4f
