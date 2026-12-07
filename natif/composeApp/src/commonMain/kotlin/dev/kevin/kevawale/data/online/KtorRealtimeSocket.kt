package dev.kevin.kevawale.data.online

import dev.kevin.kevawale.data.online.realtime.RealtimeSocket
import dev.kevin.kevawale.data.online.realtime.SocketSession
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch

/** La socket réelle, portée par Ktor : seules les trames texte comptent pour le temps réel de Supabase. */
class KtorRealtimeSocket(
    private val client: HttpClient,
) : RealtimeSocket {
    override suspend fun connect(
        url: String,
        session: suspend SocketSession.() -> Unit,
    ) {
        client.webSocket(urlString = url) {
            val texts = Channel<String>(Channel.UNLIMITED)
            val reader =
                launch {
                    try {
                        for (frame in incoming) {
                            if (frame is Frame.Text) texts.send(frame.readText())
                        }
                    } finally {
                        texts.close()
                    }
                }
            val socket = this
            val adapter =
                object : SocketSession {
                    override val incoming: ReceiveChannel<String> = texts

                    override suspend fun send(text: String) = socket.send(Frame.Text(text))
                }
            try {
                adapter.session()
            } finally {
                reader.cancel()
            }
        }
    }
}
