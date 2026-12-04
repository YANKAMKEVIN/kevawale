package dev.kevin.kevawale.domain.online

import kotlin.random.Random

/**
 * Le code d'un salon en ligne : cinq caractères faciles à dicter au téléphone. Ni 0/O, ni 1/I/L :
 * aucune lettre ne se confond avec une autre, même écrite à la main.
 */
object RoomCode {
    const val LENGTH = 5
    const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    fun generate(random: Random = Random.Default): String =
        buildString {
            repeat(
                LENGTH,
            ) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }

    /** Ce que le joueur a tapé, remis au propre (majuscules, sans espaces ni tirets) ; null si ce n'est pas un code. */
    fun normalize(input: String): String? {
        val code = input.uppercase().filter { !it.isWhitespace() && it != '-' }
        return code.takeIf { it.length == LENGTH && it.all { c -> c in ALPHABET } }
    }

    /** Le code tel qu'on l'affiche et le dicte : « KQ7 4M ». */
    fun spaced(code: String): String = if (code.length == LENGTH) code.take(3) + " " + code.drop(3) else code
}
