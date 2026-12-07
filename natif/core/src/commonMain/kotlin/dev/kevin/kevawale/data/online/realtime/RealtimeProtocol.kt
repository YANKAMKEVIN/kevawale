package dev.kevin.kevawale.data.online.realtime

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/** Ce qu'une trame reçue du service temps réel veut dire pour un salon. */
sealed interface RealtimeFrame {
    /** Le service a accepté (ou refusé) l'entrée dans le salon. */
    data class Joined(
        val ok: Boolean,
    ) : RealtimeFrame

    /** Un message d'un autre téléphone du salon. */
    data class Broadcast(
        val text: String,
    ) : RealtimeFrame

    /** Qui est là, en entier (juste après l'entrée). */
    data class PresenceState(
        val keys: Set<String>,
    ) : RealtimeFrame

    /** Arrivées et départs depuis la dernière fois. */
    data class PresenceDiff(
        val joins: Set<String>,
        val leaves: Set<String>,
    ) : RealtimeFrame

    /** Le service ferme le salon ou signale une erreur : il faut y revenir. */
    data object Closed : RealtimeFrame

    /** Rien d'utile pour le salon (battement de cœur, accusé de réception…). */
    data object Ignored : RealtimeFrame
}

/**
 * Le protocole du temps réel de Supabase (canaux Phoenix), réduit à ce qu'un salon à deux utilise :
 * entrer, dire qu'on est là, diffuser du texte, garder la ligne ouverte, sortir.
 * Pur texte : aucune socket ici, tout se teste sans réseau.
 */
class RealtimeProtocol(
    /** Code du salon : le canal s'appelle `kevawale:<code>`. */
    code: String,
    /** Identifiant de ce téléphone dans la présence du salon. */
    val presenceKey: String,
) {
    val topic: String = "realtime:$CHANNEL_PREFIX$code"
    private var ref = 0
    private var joinRef = "0"

    private fun nextRef(): String = (++ref).toString()

    /** Une trame du protocole : sujet, événement, contenu, numéro. */
    fun frame(
        event: String,
        payload: JsonObject,
        topic: String = this.topic,
    ): String =
        buildJsonObject {
            put("topic", topic)
            put("event", event)
            put("payload", payload)
            put("ref", nextRef())
            if (topic == this@RealtimeProtocol.topic) put("join_ref", joinRef)
        }.toString()

    fun join(accessToken: String): String {
        joinRef = (ref + 1).toString()
        return frame(
            "phx_join",
            buildJsonObject {
                putJsonObject("config") {
                    putJsonObject("broadcast") {
                        put("self", false)
                        put("ack", false)
                    }
                    putJsonObject("presence") { put("key", presenceKey) }
                    put("private", false)
                }
                put("access_token", accessToken)
            },
        )
    }

    /** Annonce ce téléphone dans le salon (l'autre le voit arriver). */
    fun track(): String =
        frame(
            "presence",
            buildJsonObject {
                put("type", "presence")
                put("event", "track")
                putJsonObject("payload") { put("app", CHANNEL_PREFIX.trimEnd(':')) }
            },
        )

    fun broadcast(text: String): String =
        frame(
            "broadcast",
            buildJsonObject {
                put("type", "broadcast")
                put("event", MESSAGE_EVENT)
                putJsonObject("payload") { put("text", text) }
            },
        )

    fun heartbeat(): String = frame("heartbeat", JsonObject(emptyMap()), topic = "phoenix")

    fun leave(): String = frame("phx_leave", JsonObject(emptyMap()))

    /** Lit une trame reçue ; tout ce qui est mal formé ou étranger au salon est ignoré. */
    @Suppress("ReturnCount")
    fun read(text: String): RealtimeFrame {
        val o = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return RealtimeFrame.Ignored
        if (o.string("topic") != topic) return RealtimeFrame.Ignored
        val payload = o["payload"] as? JsonObject ?: JsonObject(emptyMap())
        return when (o.string("event")) {
            "phx_reply" ->
                if (o.string("ref") == joinRef) RealtimeFrame.Joined(payload.string("status") == "ok") else RealtimeFrame.Ignored
            "broadcast" ->
                if (payload.string("event") == MESSAGE_EVENT) {
                    (payload["payload"] as? JsonObject)?.string("text")?.let(RealtimeFrame::Broadcast) ?: RealtimeFrame.Ignored
                } else {
                    RealtimeFrame.Ignored
                }
            "presence_state" -> RealtimeFrame.PresenceState(payload.keys)
            "presence_diff" -> RealtimeFrame.PresenceDiff(payload.keysOf("joins"), payload.keysOf("leaves"))
            "phx_close", "phx_error" -> RealtimeFrame.Closed
            else -> RealtimeFrame.Ignored
        }
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.keysOf(key: String): Set<String> = (this[key] as? JsonObject)?.keys.orEmpty()

    companion object {
        const val CHANNEL_PREFIX = "kevawale:"
        const val MESSAGE_EVENT = "msg"

        /** Envoyer un battement de cœur au moins aussi souvent (le service coupe après 60 s de silence). */
        const val HEARTBEAT_MS = 25_000L

        /** Adresse de la socket temps réel d'un projet. */
        fun socketUrl(
            projectUrl: String,
            anonKey: String,
        ): String {
            val host =
                projectUrl
                    .trim()
                    .trimEnd('/')
                    .replaceFirst("https://", "wss://")
                    .replaceFirst("http://", "ws://")
            return "$host/realtime/v1/websocket?apikey=$anonKey&vsn=1.0.0"
        }
    }
}

/** Suit qui d'autre est dans le salon, et dit quand l'ami arrive ou repart. */
class PresenceTracker(
    private val me: String,
) {
    private val others = mutableSetOf<String>()

    /** Vrai si un autre téléphone est là. */
    val peerPresent: Boolean get() = others.isNotEmpty()

    /** Applique une trame de présence ; renvoie le nouvel état si l'ami vient d'arriver ou de partir, sinon null. */
    fun apply(frame: RealtimeFrame): Boolean? {
        val before = peerPresent
        when (frame) {
            is RealtimeFrame.PresenceState -> {
                others.clear()
                others += frame.keys - me
            }
            is RealtimeFrame.PresenceDiff -> {
                // Départs d'abord : un téléphone qui se réannonce figure dans les deux listes et reste là.
                others -= frame.leaves
                others += frame.joins - me
            }
            else -> return null
        }
        return peerPresent.takeIf { it != before }
    }

    /** Ligne coupée : on ne sait plus qui est là. */
    fun reset() = others.clear()
}
