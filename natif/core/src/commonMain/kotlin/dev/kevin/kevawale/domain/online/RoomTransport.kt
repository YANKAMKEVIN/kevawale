package dev.kevin.kevawale.domain.online

import kotlinx.coroutines.flow.Flow

/** Ce qu'un salon fait remonter : un message de l'autre téléphone, ou une arrivée / un départ. */
sealed interface RoomSignal {
    data class Message(
        val text: String,
    ) : RoomSignal

    /** Un autre téléphone est (de nouveau) dans le salon. */
    data object PeerPresent : RoomSignal

    /** Plus personne d'autre dans le salon (départ, réseau coupé). */
    data object PeerAbsent : RoomSignal

    /** Ce téléphone a perdu la connexion au service ; il s'y reconnecte de lui-même. */
    data object Offline : RoomSignal

    data object Online : RoomSignal
}

/** Un salon ouvert : on y envoie du texte, on écoute ce qui arrive. */
interface RoomLink {
    val signals: Flow<RoomSignal>

    suspend fun send(text: String)

    suspend fun close()
}

/** Le service qui relie deux téléphones par un code. Ne connaît rien de l'awalé : il transporte du texte. */
interface RoomTransport {
    /** Vrai si le service est configuré dans cette version de l'appli. */
    val available: Boolean

    suspend fun open(code: String): RoomLink
}
