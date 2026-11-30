package dev.kevin.kevawale.ui.components

import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.m1
import dev.kevin.kevawale.resources.m2
import dev.kevin.kevawale.resources.m3
import dev.kevin.kevawale.resources.m4
import dev.kevin.kevawale.resources.m5
import dev.kevin.kevawale.resources.m6
import dev.kevin.kevawale.resources.m7
import dev.kevin.kevawale.resources.m8
import org.jetbrains.compose.resources.DrawableResource

/** Portraits peints des Maîtres, par nom de fichier (comme dans le jeu web). */
fun portraitResource(name: String?): DrawableResource? =
    when (name) {
        "m1" -> Res.drawable.m1
        "m2" -> Res.drawable.m2
        "m3" -> Res.drawable.m3
        "m4" -> Res.drawable.m4
        "m5" -> Res.drawable.m5
        "m6" -> Res.drawable.m6
        "m7" -> Res.drawable.m7
        "m8" -> Res.drawable.m8
        else -> null
    }

/** Initiales d'un nom (« Mama Ngo » → « MN »). */
fun initials(name: String): String =
    name
        .split(' ')
        .filter { it.isNotBlank() && it.first().isUpperCase() }
        .take(2)
        .joinToString("") { it.first().toString() }
