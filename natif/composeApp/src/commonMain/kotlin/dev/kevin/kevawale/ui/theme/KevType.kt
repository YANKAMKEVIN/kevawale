package dev.kevin.kevawale.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.caprasimo
import dev.kevin.kevawale.resources.nunito_bold
import dev.kevin.kevawale.resources.nunito_extrabold
import dev.kevin.kevawale.resources.nunito_regular
import org.jetbrains.compose.resources.Font

/**
 * Typographie, embarquée : Caprasimo (OFL) pour le titre brodé, les titres et la bande principale ;
 * Nunito pour le texte, les notes et les chiffres. Caprasimo n'a qu'une graisse : jamais de faux gras
 * ni de fausse italique (les citations passent en Nunito).
 */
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
    /** Le nom brodé de la bande principale (Caprasimo, indigo sur écru). */
    val strip: TextStyle,
    /** Le nom d'une bande indigo de l'accueil. */
    val band: TextStyle,
    /** La note sous le nom d'une bande. */
    val stripNote: TextStyle,
    val number: TextStyle,
    val caption: TextStyle,
)

@Composable
fun kevTypography(): KevTypography {
    val brode = brodeFamily()
    val sans = sansFamily()
    return KevTypography(
        display = TextStyle(fontFamily = brode, fontSize = 58.sp, lineHeight = 58.sp, color = KevColors.Ecru),
        title = TextStyle(fontFamily = brode, fontSize = 28.sp, lineHeight = 32.sp, color = KevColors.Ecru),
        heading = TextStyle(fontFamily = brode, fontSize = 21.sp, lineHeight = 26.sp, color = KevColors.Ecru),
        quote =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 24.sp,
                color = KevColors.Ecru,
            ),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = KevColors.Ecru,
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
                letterSpacing = 0.04.em,
                color = KevColors.Seed,
            ),
        button =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                letterSpacing = 0.01.em,
                color = KevColors.Ecru,
            ),
        band =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                color = KevColors.Ecru,
            ),
        strip = TextStyle(fontFamily = brode, fontSize = 27.sp, lineHeight = 28.sp, color = KevColors.Ndop),
        stripNote =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = KevColors.Ecru.copy(alpha = NOTE_ALPHA),
            ),
        number = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, color = KevColors.Seed),
        caption = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = KevColors.IvoryMuted),
    )
}

/** Caprasimo : le titre brodé, les titres, la bande principale. Une seule graisse. */
@Composable
private fun brodeFamily(): FontFamily = FontFamily(Font(Res.font.caprasimo, FontWeight.Normal))

/** Nunito : le texte, les notes et les chiffres. */
@Composable
private fun sansFamily(): FontFamily =
    FontFamily(
        Font(Res.font.nunito_regular, FontWeight.Normal),
        Font(Res.font.nunito_bold, FontWeight.Bold),
        Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
    )

/** La note d'une bande reste lisible (contraste ≥ 4,5 sur l'indigo) sans voler la vedette au nom. */
private const val NOTE_ALPHA = 0.88f

val LocalKevTypography = staticCompositionLocalOf<KevTypography> { error("KevAwaleTheme absent") }
