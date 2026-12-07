package dev.kevin.kevawale.data.online.realtime

import dev.kevin.kevawale.domain.online.RoomLink
import dev.kevin.kevawale.domain.online.RoomSignal
import dev.kevin.kevawale.domain.online.RoomTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Une connexion ouverte vers le service : des trames texte dans les deux sens. */
interface SocketSession {
    val incoming: ReceiveChannel<String>

    suspend fun send(text: String)
}

/** La socket elle-même (Ktor dans l'appli, un faux service dans les tests). [connect] rend la main quand la ligne tombe. */
fun interface RealtimeSocket {
    suspend fun connect(
        url: String,
        session: suspend SocketSession.() -> Unit,
    )
}

/**
 * Les salons sur le temps réel de Supabase : un canal par code, la présence pour savoir si l'ami est là,
 * la diffusion pour les messages. La ligne coupée est rouverte d'elle-même, de plus en plus patiemment.
 * Les messages envoyés hors ligne attendent la reconnexion ; le salon se remet d'accord ensuite (Hello, Sync).
 */
class RealtimeRooms(
    private val projectUrl: String,
    private val anonKey: String,
    private val socket: RealtimeSocket,
    private val scope: CoroutineScope,
    private val random: Random = Random.Default,
) : RoomTransport {
    override val available: Boolean = projectUrl.isNotBlank() && anonKey.isNotBlank()

    override suspend fun open(code: String): RoomLink = Link(code).also { it.start() }

    private inner class Link(
        code: String,
    ) : RoomLink {
        private val key = random.nextLong().toULong().toString(KEY_RADIX)
        private val protocol = RealtimeProtocol(code, key)
        private val presence = PresenceTracker(key)
        private val inbox = Channel<RoomSignal>(Channel.UNLIMITED)
        private val outbox = Channel<String>(Channel.UNLIMITED)
        private var job: Job? = null
        private var offline = false

        override val signals: Flow<RoomSignal> = inbox.receiveAsFlow()

        fun start() {
            job = scope.launch { loop() }
        }

        override suspend fun send(text: String) {
            outbox.send(text)
        }

        override suspend fun close() {
            job?.cancel()
            outbox.close()
            inbox.close()
        }

        // Toute panne de ligne (réseau, service, trame) se traite pareil : on rappelle plus tard.
        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        private suspend fun loop() {
            var attempt = 0
            while (scope.isActive) {
                val joined =
                    try {
                        session()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        false
                    }
                lost()
                attempt = if (joined) 0 else attempt + 1
                delay(backoff(attempt))
            }
        }

        /** Une connexion, de l'ouverture à la coupure ; vrai si le salon a été rejoint. */
        private suspend fun session(): Boolean {
            var joined = false
            socket.connect(RealtimeProtocol.socketUrl(projectUrl, anonKey)) {
                send(protocol.join(anonKey))
                coroutineScope {
                    val beats =
                        launch {
                            while (true) {
                                delay(RealtimeProtocol.HEARTBEAT_MS)
                                send(protocol.heartbeat())
                            }
                        }
                    var sender: Job? = null
                    for (text in incoming) {
                        val f = protocol.read(text)
                        // Entrée refusée ou salon fermé par le service : on raccroche, la boucle rappellera.
                        if (f == RealtimeFrame.Closed || f == RealtimeFrame.Joined(false)) break
                        when (f) {
                            is RealtimeFrame.Joined -> {
                                joined = true
                                send(protocol.track())
                                if (offline) {
                                    offline = false
                                    inbox.trySend(RoomSignal.Online)
                                }
                                sender = launch { for (t in outbox) send(protocol.broadcast(t)) }
                            }
                            is RealtimeFrame.Broadcast -> inbox.trySend(RoomSignal.Message(f.text))
                            is RealtimeFrame.PresenceState, is RealtimeFrame.PresenceDiff ->
                                presence.apply(f)?.let { inbox.trySend(if (it) RoomSignal.PeerPresent else RoomSignal.PeerAbsent) }
                            RealtimeFrame.Closed, RealtimeFrame.Ignored -> Unit
                        }
                    }
                    beats.cancel()
                    sender?.cancel()
                }
            }
            return joined
        }

        /** Ligne tombée : on ne sait plus si l'ami est là, et on le dit une seule fois. */
        private fun lost() {
            if (presence.peerPresent) {
                presence.reset()
                inbox.trySend(RoomSignal.PeerAbsent)
            }
            if (!offline) {
                offline = true
                inbox.trySend(RoomSignal.Offline)
            }
        }

        private fun backoff(attempt: Int): Long = minOf(MAX_BACKOFF_MS, MIN_BACKOFF_MS shl minOf(attempt, MAX_SHIFT))
    }

    companion object {
        private const val KEY_RADIX = 36
        const val MIN_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 15_000L
        private const val MAX_SHIFT = 4
    }
}
