package dev.kevin.kevawale.conformance

import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.ai.AiSearch
import dev.kevin.kevawale.domain.ai.Node
import dev.kevin.kevawale.domain.model.Player
import kotlin.test.Test
import kotlin.test.assertEquals

/** L'IA Kotlin pense exactement comme l'IA web : même coup, même score, même profondeur, même nombre de nœuds. */
class AiConformanceTest {
    private val spec = Fixtures.load("ia")
    private val profiles = spec["profiles"]!!.obj.mapValues { it.value.profile() }

    @Test
    fun `memes recherches a profondeur fixe que le jeu web`() {
        for (c in spec["cases"]!!.arr) {
            val o = c.obj
            val name = (o["profile"] as kotlinx.serialization.json.JsonPrimitive).content
            val state = o["state"]!!.state()
            val r = AiSearch.search(state, profiles.getValue(name), o["seed"]!!.d.toLong())
            val ctx = "$name, graine ${o["seed"]}"
            assertEquals(o["nodes"]!!.i, r.nodes, "nœuds : $ctx")
            assertEquals(o["depth"]!!.i, r.depth, ctx)
            assertEquals(o["ranked"]!!.arr.map { it.obj["move"]!!.i }, r.ranked.map { it.move }, ctx)
            o["ranked"]!!.arr.zip(r.ranked).forEach { (e, m) -> assertEquals(e.obj["score"]!!.d, m.score, 1e-9, ctx) }
            assertEquals(o["move"]!!.i, r.move, ctx)
            assertEquals(o["score"]!!.d, r.score, 1e-9, ctx)
        }
    }

    @Test
    fun `meme evaluation statique`() {
        for (e in spec["evals"]!!.arr) {
            val s = e.obj["state"]!!.state()
            val n = Node(s.pits.toIntArray(), s.scores[0], s.scores[1], s.turn)
            assertEquals(e.obj["p0"]!!.d, AiSearch.evaluate(n, Player.SOUTH, 0.6, 0.9), 1e-9)
            assertEquals(e.obj["p1"]!!.d, AiSearch.evaluate(n, Player.NORTH, 0.2, 0.3), 1e-9)
        }
    }

    @Test
    fun `memes niveaux de difficulte`() {
        val levels = spec["levels"]!!.arr
        assertEquals(levels.size, AiLevels.ALL.size)
        levels.zip(AiLevels.ALL).forEach { (e, l) ->
            assertEquals(e.obj["id"]!!.i, l.id)
            assertEquals((e.obj["name"] as kotlinx.serialization.json.JsonPrimitive).content, l.name)
            assertEquals(e.obj["profile"]!!.profile(), l.profile)
        }
    }
}
