package dev.kevin.kevawale.domain.model

import kotlin.jvm.JvmInline

/** Un camp : 0 = Sud (le joueur, rangée du bas), 1 = Nord. */
@JvmInline
value class Player(
    val index: Int,
) {
    init {
        require(index == 0 || index == 1) { "Camp inconnu : $index" }
    }

    val other: Player get() = if (index == 0) NORTH else SOUTH

    companion object {
        val SOUTH = Player(0)
        val NORTH = Player(1)

        fun of(index: Int): Player = if (index == 0) SOUTH else NORTH
    }
}
