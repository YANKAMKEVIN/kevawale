package dev.kevin.kevawale.data.online

import dev.kevin.kevawale.domain.online.RoomLink
import dev.kevin.kevawale.domain.online.RoomTransport

/** Aucun service en ligne dans cette version : l'appli montre « Bientôt disponible » au lieu des salons. */
object UnavailableRooms : RoomTransport {
    override val available: Boolean = false

    override suspend fun open(code: String): RoomLink = error("Jeu en ligne indisponible dans cette version")
}
