package dev.kevin.kevawale.domain.engagement

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Donne le jour courant du joueur (jours depuis le 1er janvier 1970, à son heure locale). */
fun interface DayClock {
    fun today(): Long
}

/** Horloge du système, décalée du fuseau horaire fourni par la plateforme. */
class SystemDayClock(
    private val utcOffsetSeconds: () -> Int,
    private val epochSeconds: () -> Long = ::systemEpochSeconds,
) : DayClock {
    override fun today(): Long = (epochSeconds() + utcOffsetSeconds()).floorDiv(SECONDS_PER_DAY)

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
    }
}

@OptIn(ExperimentalTime::class)
private fun systemEpochSeconds(): Long = Clock.System.now().epochSeconds
