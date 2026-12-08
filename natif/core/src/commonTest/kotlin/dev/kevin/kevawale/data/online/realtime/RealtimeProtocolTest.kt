package dev.kevin.kevawale.data.online.realtime

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RealtimeProtocolTest {
    private val p = RealtimeProtocol("KQ74M", presenceKey = "moi")

    private fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private fun JsonObject.s(key: String) = (this[key] as JsonPrimitive).content

    @Test
    fun `l'adresse de la socket vient de l'adresse du projet`() {
        assertEquals(
            "wss://abcd.supabase.co/realtime/v1/websocket?apikey=cle&vsn=1.0.0",
            RealtimeProtocol.socketUrl(" https://abcd.supabase.co/ ", "cle"),
        )
    }

    @Test
    fun `entrer dans le salon - canal public - diffusion sans echo - presence a mon nom`() {
        val join = parse(p.join("cle"))
        assertEquals("realtime:kevawale:KQ74M", join.s("topic"))
        assertEquals("phx_join", join.s("event"))
        assertEquals(join.s("ref"), join.s("join_ref"))
        val config = join["payload"]!!.jsonObject["config"]!!.jsonObject
        assertEquals("false", (config["broadcast"]!!.jsonObject["self"] as JsonPrimitive).content)
        assertEquals("moi", (config["presence"]!!.jsonObject["key"] as JsonPrimitive).content)
        assertEquals("cle", (join["payload"]!!.jsonObject["access_token"] as JsonPrimitive).content)
    }

    @Test
    fun `chaque trame a son numero - le battement de coeur va au sujet phoenix`() {
        p.join("cle")
        val a = parse(p.broadcast("kev1|move|0|0|2"))
        val b = parse(p.heartbeat())
        assertTrue(a.s("ref").toInt() < b.s("ref").toInt())
        assertEquals("phoenix", b.s("topic"))
        assertFalse("join_ref" in b)
        assertEquals("1", a.s("join_ref"))
    }

    @Test
    fun `un message diffuse revient tel quel de l'autre cote`() {
        val other = RealtimeProtocol("KQ74M", presenceKey = "ami")
        val sent = other.broadcast("kev1|hello|g|Awa")
        assertEquals(RealtimeFrame.Broadcast("kev1|hello|g|Awa"), p.read(sent))
    }

    @Test
    fun `la reponse a l'entree dit si elle est acceptee`() {
        val ref = parse(p.join("cle")).s("ref")
        val ok = """{"topic":"realtime:kevawale:KQ74M","event":"phx_reply","ref":"$ref","payload":{"status":"ok","response":{}}}"""
        val ko = """{"topic":"realtime:kevawale:KQ74M","event":"phx_reply","ref":"$ref","payload":{"status":"error","response":{}}}"""
        val other = """{"topic":"realtime:kevawale:KQ74M","event":"phx_reply","ref":"99","payload":{"status":"ok"}}"""
        assertEquals(RealtimeFrame.Joined(true), p.read(ok))
        assertEquals(RealtimeFrame.Joined(false), p.read(ko))
        assertEquals(RealtimeFrame.Ignored, p.read(other))
    }

    @Test
    fun `presence - qui est la puis arrivees et departs`() {
        val state = """{"topic":"realtime:kevawale:KQ74M","event":"presence_state","payload":{"moi":{"metas":[]},"ami":{"metas":[]}}}"""
        val diff = """{"topic":"realtime:kevawale:KQ74M","event":"presence_diff","payload":{"joins":{},"leaves":{"ami":{"metas":[]}}}}"""
        assertEquals(RealtimeFrame.PresenceState(setOf("moi", "ami")), p.read(state))
        assertEquals(RealtimeFrame.PresenceDiff(emptySet(), setOf("ami")), p.read(diff))
    }

    @Test
    fun `fermeture erreur autre salon ou trame abimee`() {
        assertEquals(RealtimeFrame.Closed, p.read("""{"topic":"realtime:kevawale:KQ74M","event":"phx_error","payload":{}}"""))
        assertEquals(RealtimeFrame.Closed, p.read("""{"topic":"realtime:kevawale:KQ74M","event":"phx_close","payload":{}}"""))
        assertEquals(RealtimeFrame.Ignored, p.read("""{"topic":"realtime:kevawale:AUTRE","event":"phx_close","payload":{}}"""))
        assertEquals(RealtimeFrame.Ignored, p.read("pas du json"))
        assertEquals(
            RealtimeFrame.Ignored,
            p.read("""{"topic":"realtime:kevawale:KQ74M","event":"broadcast","payload":{"event":"autre"}}"""),
        )
        assertEquals(RealtimeFrame.Ignored, p.read("""{"topic":"phoenix","event":"phx_reply","ref":"2","payload":{"status":"ok"}}"""))
    }

    @Test
    fun `annonce et depart du salon`() {
        val track = parse(p.track())
        assertEquals("presence", track.s("event"))
        assertEquals("track", (track["payload"]!!.jsonObject["event"] as JsonPrimitive).content)
        assertEquals("phx_leave", parse(p.leave()).s("event"))
    }

    @Test
    fun `l'ami arrive et repart - mes propres annonces ne comptent pas`() {
        val t = PresenceTracker("moi")
        assertNull(t.apply(RealtimeFrame.PresenceState(setOf("moi"))))
        assertFalse(t.peerPresent)
        assertEquals(true, t.apply(RealtimeFrame.PresenceDiff(setOf("ami"), emptySet())))
        // L'ami se réannonce (même clé dans les arrivées et les départs) : il reste là.
        assertNull(t.apply(RealtimeFrame.PresenceDiff(setOf("ami"), setOf("ami"))))
        assertTrue(t.peerPresent)
        assertNull(t.apply(RealtimeFrame.Broadcast("x")))
        assertEquals(false, t.apply(RealtimeFrame.PresenceDiff(emptySet(), setOf("ami"))))
        assertEquals(true, t.apply(RealtimeFrame.PresenceState(setOf("moi", "ami"))))
        t.reset()
        assertFalse(t.peerPresent)
    }

    // Trames relevées telles quelles sur le vrai service (projet kevawale), deux téléphones A puis B.
    @Test
    fun `trames reelles du service - entree - presence - diffusion - battement`() {
        val b = RealtimeProtocol("TEST42", presenceKey = "B")
        b.join(accessToken = "cle")
        val tracker = PresenceTracker("B")
        val topic = "\"topic\":\"realtime:kevawale:TEST42\""
        assertEquals(
            RealtimeFrame.Joined(ok = true),
            b.read("""{"ref":"1","event":"phx_reply","payload":{"status":"ok","response":{"postgres_changes":[]}},$topic}"""),
        )
        val selfDiff =
            b.read(
                """{"ref":null,"event":"presence_diff","payload":{"joins":{"B":{"metas":[{"phx_ref":"x","at":1}]}},"leaves":{}},$topic}""",
            )
        assertNull(tracker.apply(selfDiff))
        assertEquals(
            RealtimeFrame.Ignored,
            b.read("""{"ref":"2","event":"phx_reply","payload":{"status":"ok","response":{}},$topic}"""),
        )
        val state =
            b.read(
                """{"ref":null,"event":"presence_state","payload":{"A":{"metas":[{"phx_ref":"y","at":1}]},""" +
                    """"B":{"metas":[{"phx_ref":"x","at":1}]}},$topic}""",
            )
        assertEquals(true, tracker.apply(state))
        assertEquals(
            RealtimeFrame.Broadcast("kev1|hello"),
            b.read(
                """{"ref":null,"event":"broadcast","payload":{"event":"msg","payload":{"text":"kev1|hello"},"type":"broadcast"},$topic}""",
            ),
        )
        assertEquals(
            RealtimeFrame.Ignored,
            b.read("""{"ref":"4","event":"phx_reply","payload":{"status":"ok","response":{}},"topic":"phoenix"}"""),
        )
    }
}
