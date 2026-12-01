package dev.kevin.kevawale.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.cormorant_bold
import dev.kevin.kevawale.resources.cormorant_italic
import dev.kevin.kevawale.resources.cormorant_semibold
import dev.kevin.kevawale.resources.nunito_bold
import dev.kevin.kevawale.resources.nunito_extrabold
import dev.kevin.kevawale.resources.nunito_regular
import org.jetbrains.compose.resources.Font

/** Typographie : Cormorant Garamond (titres, citations) et Nunito (texte, chiffres), embarquées. */
@Immutable
data class KevTypography(
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val quote: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val caption: TextStyle,
)

@Composable
fun kevTypography(): KevTypography {
    val serif =
        FontFamily(
            Font(Res.font.cormorant_semibold, FontWeight.SemiBold),
            Font(Res.font.cormorant_bold, FontWeight.Bold),
            Font(Res.font.cormorant_italic, FontWeight.SemiBold, FontStyle.Italic),
        )
    val sans =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    return KevTypography(
        display =
            TextStyle(
                fontFamily = serif,
                fontWeight = FontWeight.Bold,
                fontSize = 54.sp,
                letterSpacing = 0.02.em,
                color = KevColors.GoldLight,
            ),
        title = TextStyle(fontFamily = serif, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = KevColors.GoldLight),
        heading = TextStyle(fontFamily = serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = KevColors.Ivory),
        quote =
            TextStyle(
                fontFamily = serif,
                fontWeight = FontWeight.SemiBold,
                fontStyle = FontStyle.Italic,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                color = KevColors.Ivory,
            ),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = KevColors.Ivory,
            ),
        bodySmall =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = KevColors.IvoryDim,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.06.em,
                color = KevColors.Gold,
            ),
        button =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 0.02.em,
                color = KevColors.Ivory,
            ),
        number = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, color = KevColors.GoldLight),
        caption = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = KevColors.IvoryMuted),
    )
}

val LocalKevTypography = staticCompositionLocalOf<KevTypography> { error("KevAwaleTheme absent") }
