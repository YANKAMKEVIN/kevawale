package dev.kevin.kevawale.presentation.board

import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kevawale.presentation.game.MoveAnimation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardSceneTest {
    private val layout = BoardLayout.compute(1080f, 1800f)

    private fun run(
        scene: BoardScene,
        from: Long,
        to: Long,
    ): List<SeedEvent> {
        val all = ArrayList<SeedEvent>()
        var t = from
        while (t <= to) {
            all += scene.tick(t, layout).events
            t += 16
        }
        return all
    }

    @Test
    fun `l'animation d'un coup seme une graine par case puis se recale sur la position`() {
        val m = Match.start(MatchMode.DUO, Player.SOUTH).apply(2)
        val r = m.lastResult!!
        val scene = BoardScene(Awale.initialState(Player.SOUTH))
        assertTrue(scene.start(MoveAnimation(1, r, Player.SOUTH, Timing.NORMAL), 0))
        assertFalse(scene.start(MoveAnimation(1, r, Player.SOUTH, Timing.NORMAL), 5), "un même coup ne s'anime qu'une fois")
        val events = run(scene, 0, 3000)
        assertEquals(r.path.size, events.count { it is SeedEvent.Drop })
        assertFalse(scene.isAnimating)
        assertTrue(scene.seedField.matches(r.state))
    }

    @Test
    fun `la fin de l'animation est signalee une seule fois`() {
        val r = Match.start(MatchMode.DUO, Player.SOUTH).apply(0).lastResult!!
        val scene = BoardScene(Awale.initialState(Player.SOUTH))
        scene.start(MoveAnimation(7, r, Player.SOUTH, Timing.BRISK), 0)
        val finished = (0..200).mapNotNull { scene.tick(it * 16L, layout).finished }
        assertEquals(listOf(7L), finished)
    }

    @Test
    fun `une capture fait jaillir des eclats d'or qui retombent`() {
        // Sud joue la case 5 (2 graines) : la dernière tombe en 7, qui passe à 2 -> capture.
        val pits = intArrayOf(4, 4, 4, 4, 4, 2, 4, 1, 4, 4, 4, 4).toList()
        val state = GameState(pits, listOf(0, 0), Player.SOUTH, 0, 0)
        val r = Awale.play(state, 5)
        assertTrue(r.captures.isNotEmpty())
        val scene = BoardScene(state)
        scene.start(MoveAnimation(1, r, Player.SOUTH, Timing.NORMAL), 0)
        val events = run(scene, 0, 2000)
        assertTrue(events.any { it is SeedEvent.Captured })
        assertTrue(events.any { it is SeedEvent.Stored })
        run(scene, 2000, 6000)
        assertTrue(scene.particles.isEmpty())
        assertTrue(scene.flashes.isEmpty())
        assertTrue(scene.seedField.matches(r.state))
    }

    @Test
    fun `sans coup en cours la scene suit la position logique`() {
        val scene = BoardScene(Awale.initialState(Player.SOUTH))
        val after = Match.start(MatchMode.DUO, Player.SOUTH).apply(3).state
        scene.sync(after)
        assertTrue(scene.seedField.matches(after))
    }

    @Test
    fun `le plateau se dispose en colonnes sur un telephone tenu droit`() {
        assertTrue(layout.portrait)
        assertFalse(BoardLayout.compute(2400f, 1080f).portrait)
        val p = layout.pits[0]
        assertEquals(0, layout.hitPit(p.x, p.y))
        assertEquals(-1, layout.hitPit(0f, 0f))
    }
}
