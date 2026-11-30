package dev.kevin.kevawale.conformance

import dev.kevin.kevawale.domain.model.Capture
import dev.kevin.kevawale.domain.rules.Awale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Chaque coup de 24 parties aléatoires du jeu web, rejoué en Kotlin : mêmes coups légaux, aperçus, semis, captures et fins. */
class RulesConformanceTest {
    private val spec = Fixtures.load("regles")

    @Test
    fun `rejoue les parties du jeu web coup par coup`() {
        var steps = 0
        for (g in spec["games"]!!.arr) {
            for (s in g.obj["steps"]!!.arr) {
                val o = s.obj
                val before = o["before"]!!.state()
                val ctx = "partie ${g.obj["seed"]}, coup $steps"
                assertEquals(o["legal"]!!.ints(), Awale.legalMoves(before), ctx)
                o["previews"]!!.arr.forEachIndexed { pit, pv ->
                    val mine = Awale.preview(before, pit)
                    if (pv.isNull) {
                        assertNull(mine, ctx)
                    } else {
                        val p = pv.obj
                        assertEquals(p["last"]!!.i, mine!!.last, ctx)
                        assertEquals(p["gain"]!!.i, mine.gain, ctx)
                        assertEquals(p["grandSlam"]!!.b, mine.grandSlam, ctx)
                        assertEquals(p["captured"]!!.ints(), mine.captured, ctx)
                    }
                }
                val r = Awale.play(before, o["move"]!!.i)
                assertEquals(o["path"]!!.ints(), r.path, ctx)
                assertEquals(o["captures"]!!.arr.map { Capture(it.obj["pit"]!!.i, it.obj["seeds"]!!.i) }, r.captures, ctx)
                assertEquals(o["grandSlam"]!!.b, r.grandSlam, ctx)
                assertEquals(if (o["sweep"].isNull) null else o["sweep"]!!.ints(), r.sweep, ctx)
                val out = o["outcome"]
                if (out.isNull) {
                    assertNull(r.outcome, ctx)
                } else {
                    val w = out!!.obj["winner"]
                    assertEquals(if (w.isNull) null else w!!.i, r.outcome?.winner?.index, ctx)
                    assertEquals(out.obj["reason"]!!.jsonPrimitiveContent(), r.outcome?.reason?.code, ctx)
                }
                assertEquals(o["after"]!!.state(), r.state, ctx)
                assertTrue(Awale.conserved(r.state), ctx)
                steps++
            }
        }
        assertTrue(steps > 1000, "trop peu de coups vérifiés : $steps")
    }

    @Test
    fun `seme comme le jeu web sur les positions remarquables`() {
        for (sp in spec["special"]!!.arr) {
            val pits = sp.obj["pits"]!!.ints()
            sp.obj["sows"]!!.arr.forEachIndexed { from, e ->
                if (e.isNull) return@forEachIndexed
                val r = Awale.sow(pits, from)
                val o = e.obj
                assertEquals(o["pits"]!!.ints(), r.pits.toList())
                assertEquals(o["last"]!!.i, r.last)
                assertEquals(o["path"]!!.ints(), r.path)
                assertEquals(o["gain"]!!.i, r.gain)
                assertEquals(o["grandSlam"]!!.b, r.grandSlam)
            }
        }
    }
}

private fun kotlinx.serialization.json.JsonElement.jsonPrimitiveContent(): String =
    (this as kotlinx.serialization.json.JsonPrimitive).content
