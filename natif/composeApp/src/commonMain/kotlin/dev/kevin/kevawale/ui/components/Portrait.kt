package dev.kevin.kevawale.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.painterResource

/** Médaillon : portrait peint cerclé de la couleur du Maître, ou monogramme sur fond d'accent. */
@Composable
fun Portrait(
    portrait: String?,
    name: String,
    accent: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    glow: Boolean = false,
) {
    val res = portraitResource(portrait)
    Box(
        modifier =
            modifier
                .size(size)
                .shadow(if (glow) Spacing.l else Spacing.s, CircleShape, ambientColor = accent, spotColor = accent)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(accent, accent.copy(alpha = 0.55f), KevColors.Ebony)))
                .border(size / BORDER_RATIO, Brush.verticalGradient(listOf(KevColors.GoldLight, accent, KevColors.GoldDeep)), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (res != null) {
            Image(painterResource(res), contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            Text(
                initials(name).ifEmpty { name.take(1) },
                style = KevTheme.type.title.copy(fontSize = monogramSize(size), color = KevColors.Ivory),
            )
        }
    }
}

private const val BORDER_RATIO = 28f

private fun monogramSize(size: Dp): TextUnit = (size.value * 0.4f).sp
