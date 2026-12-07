package dev.kevin.kevawale.data.online.realtime

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Un faux service temps réel, en mémoire, qui parle comme Supabase : réponse à l'entrée, présence
 * (état complet puis différences), diffusion aux autres membres du canal. On peut le couper et le rallumer.
 */
class FakeRealtime : RealtimeSocket {
    /** Service injoignable : toute connexion échoue. */
    var down = false
    val urls = mutableListOf<String>()
    private val clients = mutableListOf<Client>()

    /** Coupe toutes les lignes ouvertes (panne réseau). */
    fun cutAll() = clients.toList().forEach { it.inbox.close() }

    fun membersOf(topic: String): Set<String> = clients.filter { it.topic == topic }.mapNotNull { it.key }.toSet()

    override suspend fun connect(
        url: String,
        session: suspend SocketSession.() -> Unit,
    ) {
        if (down) error("service injoignable")
        urls += url
        val c = Client()
        clients += c
        try {
            c.session()
        } finally {
            clients -= c
            c.leave()
        }
    }

    private inner class Client : SocketSession {
        val inbox = Channel<String>(Channel.UNLIMITED)
        var topic: String? = null
        var key: String? = null
        var tracked = false
        override val incoming: ReceiveChannel<String> = inbox

        override suspend fun send(text: String) {
            if (inbox.isClosedForSend) return
            val o = Json.parseToJsonElement(text).jsonObject
            val t = (o["topic"] as JsonPrimitive).content
            val ref = (o["ref"] as JsonPrimitive).content
            val payload = o["payload"] as JsonObject
            when ((o["event"] as JsonPrimitive).content) {
                "phx_join" -> {
                    topic = t
                    key = ((payload["config"]!!.jsonObject["presence"] as JsonObject)["key"] as JsonPrimitive).content
                    reply(t, ref)
                }
                "presence" -> {
                    tracked = true
                    val here = clients.filter { it.topic == t && it.tracked }.mapNotNull { it.key }
                    inbox.trySend(frame(t, "presence_state", buildJsonObject { here.forEach { putJsonObject(it) { } } }))
                    others().forEach { it.inbox.trySend(frame(t, "presence_diff", diff(joins = key))) }
                }
                "broadcast" -> others().forEach { it.inbox.trySend(frame(t, "broadcast", payload)) }
                "heartbeat" -> reply(t, ref)
            }
        }

        fun leave() {
            if (tracked) others().forEach { it.inbox.trySend(frame(topic!!, "presence_diff", diff(leaves = key))) }
        }

        private fun others() = clients.filter { it !== this && it.topic == topic && it.tracked }

        private fun reply(
            t: String,
            ref: String,
        ) {
            inbox.trySend(
                buildJsonObject {
                    put("topic", t)
                    put("event", "phx_reply")
                    put("ref", ref)
                    putJsonObject("payload") { put("status", "ok") }
                }.toString(),
            )
        }
    }

    private fun diff(
        joins: String? = null,
        leaves: String? = null,
    ) = buildJsonObject {
        putJsonObject("joins") { joins?.let { putJsonObject(it) { } } }
        putJsonObject("leaves") { leaves?.let { putJsonObject(it) { } } }
    }

    private fun frame(
        topic: String,
        event: String,
        payload: JsonObject,
    ) = buildJsonObject {
        put("topic", topic)
        put("event", event)
        put("payload", payload)
    }.toString()
}
