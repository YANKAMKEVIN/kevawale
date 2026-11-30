package dev.kevin.kevawale.conformance

import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.model.GameReport
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.StarGoal
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/** La Route des Maîtres : mêmes Maîtres, mêmes étoiles, mêmes déblocages que le jeu web. */
class CampaignConformanceTest {
    private val spec = Fixtures.load("campagne")

    private fun JsonElement.str(): String = (this as JsonPrimitive).content

    private fun JsonElement.goal(): StarGoal {
        val o = obj
        return when (o["kind"]!!.str()) {
            "win" -> StarGoal.Win
            "margin" -> StarGoal.Margin(o["min"]!!.i)
            "pure" -> StarGoal.Pure
            "fast" -> StarGoal.Fast(o["maxPlies"]!!.i)
            else -> StarGoal.Clean(o["maxConceded"]!!.i)
        }
    }

    private fun JsonElement.report(): GameReport {
        val o = obj
        return GameReport(o["won"]!!.b, o["myScore"]!!.i, o["theirScore"]!!.i, o["plies"]!!.i, o["usedAssist"]!!.b)
    }

    @Test
    fun `memes huit Maitres`() {
        val masters = spec["masters"]!!.arr
        assertEquals(masters.size, Masters.ALL.size)
        masters.zip(Masters.ALL).forEach { (e, m) ->
            val o = e.obj
            assertEquals(o["id"]!!.str(), m.id)
            assertEquals(o["index"]!!.i, m.index)
            assertEquals(o["name"]!!.str(), m.name)
            assertEquals(o["title"]!!.str(), m.title)
            assertEquals(o["place"]!!.str(), m.place)
            assertEquals(o["intro"]!!.str(), m.intro)
            assertEquals(o["lesson"]!!.str(), m.lesson)
            assertEquals(o["onWin"]!!.str(), m.onWin)
            assertEquals(o["onLose"]!!.str(), m.onLose)
            assertEquals(o["portrait"]!!.str(), m.portrait)
            assertEquals(Player.of(o["starter"]!!.i), m.starter)
            assertEquals(o["profile"]!!.profile(), m.profile)
            assertEquals(o["stars"]!!.arr.map { it.goal() }, m.stars)
            assertEquals(o["accent"]!!.str().removePrefix("#").toLong(16) or 0xFF000000, m.accent)
        }
    }

    @Test
    fun `memes objectifs d'etoiles`() {
        for (c in spec["goalCases"]!!.arr) {
            assertEquals(c.obj["met"]!!.b, Campaign.goalMet(c.obj["goal"]!!.goal(), c.obj["report"]!!.report()))
        }
    }

    @Test
    fun `meme progression le long de la route`() {
        var p = Progress()
        for (s in spec["steps"]!!.arr) {
            val o = s.obj
            val (next, u) = Campaign.record(p, o["master"]!!.str(), o["report"]!!.report())
            p = next
            val e = o["update"]!!.obj
            assertEquals(e["stars"]!!.arr.map { it.b }, u.stars)
            assertEquals(e["newStars"]!!.arr.map { it.b }, u.newStars)
            assertEquals(e["firstWin"]!!.b, u.firstWin)
            assertEquals(e["unlocked"].takeUnless { it.isNull }?.str(), u.unlocked?.id)
            assertEquals(e["completed"]!!.b, u.completed)
            o["campaign"]!!.obj.forEach { (id, rec) ->
                val mine = p.campaign.getValue(id)
                assertEquals(rec.obj["stars"]!!.arr.map { it.b }, mine.stars)
                assertEquals(rec.obj["wins"]!!.i, mine.wins)
                assertEquals(rec.obj["losses"]!!.i, mine.losses)
                assertEquals(rec.obj["best"]!!.i, mine.best)
            }
        }
        var q = Progress()
        for (t in spec["tallies"]!!.arr) {
            val w = t.obj["winner"]
            q = Campaign.recordQuick(q, t.obj["level"]!!.i, if (w.isNull) null else Player.of(w!!.i))
            val tally = q.quick.getValue(t.obj["level"]!!.i.toString())
            assertEquals(t.obj["tally"]!!.obj["wins"]!!.i, tally.wins)
            assertEquals(t.obj["tally"]!!.obj["losses"]!!.i, tally.losses)
            assertEquals(t.obj["tally"]!!.obj["draws"]!!.i, tally.draws)
        }
    }
}
