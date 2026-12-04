package dev.kevin.kevawale.data.save

import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.model.AnimSpeed
import dev.kevin.kevawale.domain.model.GameSettings
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.SavedMatch
import dev.kevin.kevawale.domain.model.Tally
import dev.kevin.kevawale.domain.online.WireCodec
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.math.floor

private const val MAX_MOVES = 2000
private const val MAX_SAFE_INTEGER = 9_007_199_254_740_991L
private const val BIG = 1_000_000_000L

/**
 * Format de sauvegarde de KevAwalé, compatible avec celui du jeu web (version 2, mêmes champs,
 * même ordre, même enveloppe) : une sauvegarde web se relit telle quelle, et inversement.
 */
object ProgressFormat : SaveFormat<Progress> {
    override val version = 2

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = mapOf(1 to ::fromV1)

    override fun default() = Progress()

    /** v1 : étoiles en nombre par Maître, victoires par niveau, un seul réglage « son ». */
    private fun fromV1(raw: JsonObject): JsonObject {
        val stars = raw["stars"] as? JsonObject ?: JsonObject(emptyMap())
        val levelWins = raw["levelWins"] as? JsonObject ?: JsonObject(emptyMap())
        val off = (raw["sound"] as? JsonPrimitive)?.let { !it.isString && it.content == "false" } ?: false
        val defaults = GameSettings()
        val settings = if (off) defaults.copy(music = 0.0, sfx = 0.0) else defaults
        val progress =
            Progress(
                campaign =
                    stars.mapValues { (_, n) ->
                        val k = Lenient.number(n)?.let { floor(it).coerceIn(0.0, 3.0).toInt() } ?: 0
                        MasterRecord(stars = listOf(k >= 1, k >= 2, k >= 3), wins = if (k > 0) 1 else 0)
                    },
                quick =
                    levelWins.entries
                        .mapNotNull { (lvl, w) -> Lenient.number(w)?.let { lvl to Tally(wins = floor(it + 0.5).toInt()) } }
                        .toMap(),
                settings = settings,
            )
        return toJson(progress, versionNumber = 1)
    }

    override fun sanitize(raw: JsonObject): Progress {
        val campaign = LinkedHashMap<String, MasterRecord>()
        (raw["campaign"] as? JsonObject)?.forEach { (id, e) ->
            val rec = e as? JsonObject ?: return@forEach
            if (Masters.byId(id) == null) return@forEach
            val st = rec["stars"] as? JsonArray
            campaign[id] =
                MasterRecord(
                    stars = List(3) { i -> Lenient.isTrue(st?.getOrNull(i)) },
                    wins = Lenient.int(rec["wins"], 0, BIG, 0).toInt(),
                    losses = Lenient.int(rec["losses"], 0, BIG, 0).toInt(),
                    best = Lenient.int(rec["best"], 0, 48, 0).toInt(),
                )
        }
        val quickRaw = raw["quick"] as? JsonObject
        val quick = LinkedHashMap<String, Tally>()
        for (l in AiLevels.ALL) {
            val e = quickRaw?.get(l.id.toString())
            if (Lenient.truthy(e)) quick[l.id.toString()] = tally(e)
        }
        return Progress(
            campaign = campaign,
            quick = quick,
            duo = Lenient.int(raw["duo"], 0, BIG, 0),
            playerName = WireCodec.cleanName(Lenient.string(raw["playerName"]).orEmpty()),
            online = tally(raw["online"]),
            settings = settings(raw["settings"]),
            tutorialSeen = Lenient.isTrue(raw["tutorialSeen"]),
            endingSeen = Lenient.isTrue(raw["endingSeen"]),
            current = savedMatch(raw["current"]),
            seedsCaptured = Lenient.int(raw["seedsCaptured"], 0, 1_000_000_000_000L, 0),
            writes = Lenient.int(raw["writes"], 0, MAX_SAFE_INTEGER, 0),
        )
    }

    private fun tally(e: JsonElement?): Tally {
        val t = e as? JsonObject
        return Tally(
            wins = Lenient.int(t?.get("wins"), 0, BIG, 0).toInt(),
            losses = Lenient.int(t?.get("losses"), 0, BIG, 0).toInt(),
            draws = Lenient.int(t?.get("draws"), 0, BIG, 0).toInt(),
        )
    }

    private fun settings(e: JsonElement?): GameSettings {
        val s = e as? JsonObject
        val d = GameSettings()
        val speedCode = Lenient.string(s?.get("speed"))
        return GameSettings(
            music = Lenient.num(s?.get("music"), 0.0, 1.0, d.music),
            sfx = Lenient.num(s?.get("sfx"), 0.0, 1.0, d.sfx),
            haptics = Lenient.bool(s?.get("haptics"), d.haptics),
            speed = AnimSpeed.entries.firstOrNull { it.code == speedCode } ?: d.speed,
            preview = Lenient.bool(s?.get("preview"), d.preview),
        )
    }

    @Suppress("ReturnCount")
    private fun savedMatch(e: JsonElement?): SavedMatch? {
        val g = e as? JsonObject ?: return null
        val mode = MatchMode.fromCode(Lenient.string(g["mode"])) ?: return null
        val movesRaw = g["moves"] as? JsonArray ?: return null
        if (movesRaw.size > MAX_MOVES) return null
        val moves = movesRaw.map { m -> Lenient.integer(m)?.takeIf { it in 0..11 }?.toInt() ?: return null }
        val masterId = Lenient.string(g["masterId"])?.takeIf { Masters.byId(it) != null }
        if (mode == MatchMode.CAMPAIGN && masterId == null) return null
        // Une partie en ligne ne se reprend pas seule : l'adversaire n'est plus là.
        if (mode == MatchMode.ONLINE) return null
        return SavedMatch(
            mode = mode,
            masterId = masterId,
            level = Lenient.int(g["level"], 1, AiLevels.ALL.size.toLong(), 3).toInt(),
            starter =
                if ((g["starter"] as? JsonPrimitive)?.let { !it.isString && Lenient.number(it) == 1.0 } ==
                    true
                ) {
                    Player.NORTH
                } else {
                    Player.SOUTH
                },
            moves = moves,
            usedAssist = Lenient.bool(g["usedAssist"], false),
        )
    }

    override fun encode(data: Progress): String = toJson(data, version).toString()

    /** Même ordre de champs que la version web, nombres entiers écrits sans « .0 ». */
    fun toJson(
        p: Progress,
        versionNumber: Int,
    ): JsonObject =
        buildJsonObject {
            put("version", versionNumber)
            putJsonObject("campaign") {
                p.campaign.forEach { (id, r) ->
                    putJsonObject(id) {
                        putJsonArray("stars") { r.stars.forEach { add(it) } }
                        put("wins", r.wins)
                        put("losses", r.losses)
                        put("best", r.best)
                    }
                }
            }
            putJsonObject("quick") {
                p.quick.forEach { (lvl, t) ->
                    putJsonObject(lvl) {
                        put("wins", t.wins)
                        put("losses", t.losses)
                        put("draws", t.draws)
                    }
                }
            }
            put("duo", p.duo)
            // Champ propre au natif (le jeu web n'a pas de partie en ligne) : absent tant qu'il est vide.
            if (p.playerName.isNotEmpty()) put("playerName", p.playerName)
            if (p.online != Tally()) {
                putJsonObject("online") {
                    put("wins", p.online.wins)
                    put("losses", p.online.losses)
                    put("draws", p.online.draws)
                }
            }
            putJsonObject("settings") {
                num("music", p.settings.music)
                num("sfx", p.settings.sfx)
                put("haptics", p.settings.haptics)
                put("speed", p.settings.speed.code)
                put("preview", p.settings.preview)
            }
            put("tutorialSeen", p.tutorialSeen)
            put("endingSeen", p.endingSeen)
            put("current", p.current?.let(::matchJson) ?: JsonNull)
            put("seedsCaptured", p.seedsCaptured)
            put("writes", p.writes)
        }

    private fun matchJson(g: SavedMatch): JsonObject =
        buildJsonObject {
            put("mode", g.mode.code)
            put("masterId", g.masterId?.let(::JsonPrimitive) ?: JsonNull)
            put("level", g.level)
            put("starter", g.starter.index)
            put("moves", buildJsonArray { g.moves.forEach { add(it) } })
            put("usedAssist", g.usedAssist)
        }

    private fun JsonObjectBuilder.num(
        key: String,
        v: Double,
    ) {
        if (v == floor(v) && v in -1e15..1e15) put(key, v.toLong()) else put(key, v)
    }
}
