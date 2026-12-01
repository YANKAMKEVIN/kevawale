package dev.kevin.kevawale.data.save

import dev.kevin.kevawale.domain.model.DailyRecord
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val BIG = 1_000_000_000L
private const val MAX_DAY = 10_000_000L

/**
 * Sauvegarde du suivi (série quotidienne, coup du jour, victoires), versionnée et nettoyée champ par
 * champ comme la progression. Fichier séparé : la progression reste identique à celle du jeu web.
 */
object EngagementFormat : SaveFormat<Engagement> {
    override val version = 1

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    override fun default() = Engagement()

    override fun sanitize(raw: JsonObject): Engagement {
        val lastDay = Lenient.integer(raw["lastDay"])?.takeIf { it in 0..MAX_DAY }
        val streak = if (lastDay == null) 0 else Lenient.int(raw["streak"], 0, BIG, 0).toInt()
        return Engagement(
            streak = streak,
            bestStreak = maxOf(streak, Lenient.int(raw["bestStreak"], 0, BIG, 0).toInt()),
            lastDay = lastDay,
            daily = daily(raw["daily"]),
            puzzlesSolved = Lenient.int(raw["puzzlesSolved"], 0, BIG, 0).toInt(),
            victories = Lenient.int(raw["victories"], 0, BIG, 0).toInt(),
        )
    }

    private fun daily(e: JsonElement?): DailyRecord? {
        val d = e as? JsonObject ?: return null
        val day = Lenient.integer(d["day"])?.takeIf { it in 0..MAX_DAY } ?: return null
        return DailyRecord(day, Lenient.int(d["tries"], 0, BIG, 0).toInt(), Lenient.bool(d["solved"], false))
    }

    override fun encode(data: Engagement): String =
        buildJsonObject {
            put("version", version)
            put("streak", data.streak)
            put("bestStreak", data.bestStreak)
            put("lastDay", data.lastDay)
            put(
                "daily",
                data.daily?.let {
                    buildJsonObject {
                        put("day", it.day)
                        put("tries", it.tries)
                        put("solved", it.solved)
                    }
                } ?: JsonNull,
            )
            put("puzzlesSolved", data.puzzlesSolved)
            put("victories", data.victories)
        }.toString()
}
