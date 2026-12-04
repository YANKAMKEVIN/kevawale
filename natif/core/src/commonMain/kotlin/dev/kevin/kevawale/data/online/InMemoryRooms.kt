package dev.kevin.kevawale.data.online

import dev.kevin.kevawale.domain.online.RoomLink
import dev.kevin.kevawale.domain.online.RoomSignal
import dev.kevin.kevawale.domain.online.RoomTransport
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Des salons dans la mémoire du programme : deux « téléphones » du même processus se parlent.
 * Sert aux tests et au bureau, et permet de couper la ligne d'un côté pour simuler une coupure réseau.
 */
class InMemoryRooms : RoomTransport {
    override val available: Boolean = true

    private val rooms = mutableMapOf<String, MutableList<Link>>()

    override suspend fun open(code: String): RoomLink {
        val link = Link(code)
        val others = rooms.getOrPut(code) { mutableListOf() }
        if (others.isNotEmpty()) link.inbox.trySend(RoomSignal.PeerPresent)
        others.forEach { it.inbox.trySend(RoomSignal.PeerPresent) }
        others += link
        return link
    }

    /** Nombre de téléphones dans un salon. */
    fun occupants(code: String): Int = rooms[code]?.size ?: 0

    inner class Link(
        private val code: String,
    ) : RoomLink {
        internal val inbox = Channel<RoomSignal>(Channel.UNLIMITED)

        /** Coupure simulée : ce qui est envoyé dans un sens comme dans l'autre se perd. */
        var cut: Boolean = false

        override val signals: Flow<RoomSignal> = inbox.receiveAsFlow()

        override suspend fun send(text: String) {
            if (cut) return
            rooms[code].orEmpty().filter { it !== this && !it.cut }.forEach { it.inbox.trySend(RoomSignal.Message(text)) }
        }

        override suspend fun close() {
            val list = rooms[code] ?: return
            list.remove(this)
            list.forEach { it.inbox.trySend(RoomSignal.PeerAbsent) }
            if (list.isEmpty()) rooms.remove(code)
            inbox.close()
        }
    }
}
