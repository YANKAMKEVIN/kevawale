package dev.kevin.kevawale.conformance

import dev.kevin.kevawale.domain.model.AiProfile
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.Player
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/** Lecture des fixtures de conformité produites par le jeu web (natif/spec). */
object Fixtures {
    private val dir = File(System.getProperty("kev.spec") ?: "../spec")

    fun load(name: String): JsonObject = Json.parseToJsonElement(File(dir, "$name.json").readText()).jsonObject
}

val JsonElement.obj: JsonObject get() = jsonObject
val JsonElement.arr: JsonArray get() = jsonArray
val JsonElement.i: Int get() = jsonPrimitive.int
val JsonElement.d: Double get() = jsonPrimitive.double
val JsonElement.b: Boolean get() = jsonPrimitive.boolean
val JsonElement?.isNull: Boolean get() = this == null || this is JsonNull

fun JsonElement.ints(): List<Int> = arr.map { it.i }

fun JsonElement.state(): GameState {
    val o = obj
    return GameState(o["pits"]!!.ints(), o["scores"]!!.ints(), Player.of(o["turn"]!!.i), o["quiet"]!!.i, o["ply"]!!.i)
}

fun JsonElement.profile(): AiProfile {
    val o = obj
    return AiProfile(o["depth"]!!.i, o["timeMs"]!!.i, o["noise"]!!.d, o["blunder"]!!.d, o["hoard"]!!.d, o["pressure"]!!.d)
}
