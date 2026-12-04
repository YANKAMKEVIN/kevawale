package dev.kevin.kevawale.conformance

import dev.kevin.kevawale.data.save.ProgressFormat
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.Tally
import dev.kevin.kit.random.Mulberry32
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import dev.kevin.kit.save.fnv1a
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Sauvegarde : même somme de contrôle, mêmes migrations, même nettoyage, même enveloppe que le jeu web. */
class SaveConformanceTest {
    private val spec = Fixtures.load("sauvegarde")
    private val save = VersionedSave(MemoryStore(), ProgressFormat, "kevawale.save")

    @Test
    fun `meme empreinte FNV-1a`() {
        for (e in spec["fnv1a"]!!.arr) {
            assertEquals((e.obj["sum"] as JsonPrimitive).content, fnv1a((e.obj["text"] as JsonPrimitive).content))
        }
    }

    @Test
    fun `meme generateur pseudo-aleatoire`() {
        for (e in spec["rng"]!!.arr) {
            val r = Mulberry32(e.obj["seed"]!!.d.toLong())
            e.obj["values"]!!.arr.forEach { assertEquals(it.d, r.next(), 0.0) }
        }
    }

    @Test
    fun `migre et nettoie les sauvegardes abimees comme le jeu web`() {
        for (e in spec["sanitized"]!!.arr) {
            val raw = e.obj["raw"]!!.obj
            val mine = ProgressFormat.toJson(ProgressFormat.sanitize(save.migrate(raw)), 2)
            assertEquals(e.obj["out"]!!.obj, mine, "brut : $raw")
        }
        assertTrue(spec["tooNewError"]!!.b)
        assertFailsWith<IllegalStateException> { save.migrate(JsonObject(mapOf("version" to JsonPrimitive(99)))) }
    }

    @Test
    fun `ecrit exactement la meme enveloppe que le jeu web`() {
        val env = spec["envelope"]!!.obj
        val progress = ProgressFormat.sanitize(env["data"]!!.obj)
        val encoded = (env["encoded"] as JsonPrimitive).content
        assertEquals(encoded, VersionedSave.envelope(ProgressFormat.encode(progress)))
        assertEquals(progress, save.decode(encoded))
    }

    @Test
    fun `le nom et le bilan en ligne survivent a l'aller-retour et une partie en ligne ne se reprend pas`() {
        val online = Match.start(MatchMode.ONLINE, Player.SOUTH).apply(0).toSaved()
        val p = Progress(playerName = "Kévin", online = Tally(wins = 3, losses = 1, draws = 2), current = online)
        val back = save.decode(VersionedSave.envelope(ProgressFormat.encode(p)))
        assertEquals(Tally(wins = 3, losses = 1, draws = 2), back?.online)
        assertNull(back?.current)
        assertEquals("Kévin", back?.playerName)
    }
}
