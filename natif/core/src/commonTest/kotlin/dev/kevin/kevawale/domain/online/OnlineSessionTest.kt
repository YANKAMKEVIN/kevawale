package dev.kevin.kevawale.domain.online

import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Deux téléphones reliés à la main : on décide quand chaque message arrive, ou s'il se perd. */
private class Table(
    hostStarts: Boolean,
) {
    var host = OnlineSession.host("Awa", Random(if (hostStarts) 2 else 1), code = "KQ74M")
    var guest = OnlineSession.guest("KQ74M", "Kevin")
    val toHost = ArrayDeque<String>()
    val toGuest = ArrayDeque<String>()
    val hostEvents = mutableListOf<OnlineEvent>()
    val guestEvents = mutableListOf<OnlineEvent>()

    /** Ce que chaque téléphone affiche : une partie dans son propre sens, rejouée depuis ses événements. */
    var hostView: Match? = null
    var guestView: Match? = null

    fun onHost(step: OnlineStep?) {
        step ?: return
        host = step.session
        step.send.forEach { toGuest += WireCodec.encode(it) }
        step.events.forEach { hostView = view(hostView, it) }
        hostEvents += step.events
    }

    fun onGuest(step: OnlineStep?) {
        step ?: return
        guest = step.session
        step.send.forEach { toHost += WireCodec.encode(it) }
        step.events.forEach { guestView = view(guestView, it) }
        guestEvents += step.events
    }

    private fun view(
        m: Match?,
        e: OnlineEvent,
    ): Match? =
        when (e) {
            is OnlineEvent.GameReady -> e.moves.fold(Match.start(MatchMode.DUO, e.starter)) { acc, pit -> acc.apply(pit) }
            is OnlineEvent.OpponentMoved -> m?.apply(e.pit)
            else -> m
        }

    fun deliver() {
        while (toHost.isNotEmpty() || toGuest.isNotEmpty()) {
            toHost.removeFirstOrNull()?.let { onHost(host.receive(it)) }
            toGuest.removeFirstOrNull()?.let { onGuest(guest.receive(it)) }
        }
    }

    fun open() {
        onHost(host.join())
        onGuest(guest.join())
        deliver()
    }

    /** Le téléphone dont c'est le tour joue son premier coup possible (vu de son écran). */
    fun playOne() {
        val hostTurn = hostView!!.state.turn == Player.SOUTH
        if (hostTurn) {
            val pit = Awale.legalMoves(hostView!!.state).first()
            hostView = hostView!!.apply(pit)
            onHost(host.play(pit))
        } else {
            val pit = Awale.legalMoves(guestView!!.state).last()
            guestView = guestView!!.apply(pit)
            onGuest(guest.play(pit))
        }
        deliver()
    }
}

class OnlineSessionTest {
    @Test
    fun `a l'arrivee de l'invite la partie commence des deux cotes - chacun au Sud de son ecran`() {
        listOf(true, false).forEach { hostStarts ->
            val t = Table(hostStarts)
            t.open()
            assertEquals(OnlineEvent.OpponentArrived("Kevin"), t.hostEvents.first())
            assertTrue(OnlineEvent.OpponentArrived("Awa") in t.guestEvents)
            val h = assertNotNull(t.hostView)
            val g = assertNotNull(t.guestView)
            assertEquals(t.host.hostStarts, hostStarts)
            assertEquals(if (hostStarts) Player.SOUTH else Player.NORTH, h.state.turn)
            assertEquals(h.state.turn.other, g.state.turn)
        }
    }

    @Test
    fun `une partie entiere se joue a distance et finit pareil des deux cotes`() {
        val t = Table(hostStarts = true)
        t.open()
        var guard = 0
        while (t.hostView!!.outcome == null && guard++ < 500) t.playOne()
        val h = assertNotNull(t.hostView!!.outcome)
        val g = assertNotNull(t.guestView!!.outcome)
        assertEquals(h.reason, g.reason)
        assertEquals(h.winner?.other, g.winner)
        assertTrue(t.host.isOver && t.guest.isOver)
        assertEquals(t.host.moves, t.guest.moves)
        // Chaque écran montre la même position, retournée.
        val hp = t.hostView!!.state.pits
        val gp = t.guestView!!.state.pits
        assertEquals(hp, List(12) { gp[(it + 6) % 12] })
    }

    @Test
    fun `on ne joue ni avant le debut - ni hors de son tour - ni une case vide`() {
        val t = Table(hostStarts = true)
        assertNull(t.host.play(0))
        t.open()
        assertNull(t.guest.play(0))
        assertNull(t.host.play(7))
        t.onHost(t.host.play(0))
        t.deliver()
        assertNull(t.host.play(1))
        val g = t.guestView!!
        val empty = (0..5).firstOrNull { g.state.pits[it] == 0 }
        if (empty != null) assertNull(t.guest.play(empty))
    }

    @Test
    fun `un coup recu deux fois n'est joue qu'une fois`() {
        val t = Table(hostStarts = true)
        t.open()
        val step = assertNotNull(t.host.play(2))
        t.onHost(step)
        val dup = t.toGuest.first()
        t.deliver()
        t.onGuest(t.guest.receive(dup))
        assertEquals(1, t.guest.moves.size)
        assertEquals(1, t.guestEvents.count { it is OnlineEvent.OpponentMoved })
    }

    @Test
    fun `un coup perdu en route est rattrape a la reconnexion`() {
        val t = Table(hostStarts = false)
        t.open()
        // L'invité joue, mais son message se perd.
        val pit = Awale.legalMoves(t.guestView!!.state).first()
        t.guestView = t.guestView!!.apply(pit)
        t.onGuest(t.guest.play(pit))
        t.toHost.clear()
        assertEquals(0, t.host.moves.size)
        // Retour de l'invité dans le salon : l'hôte renvoie son état, l'invité renvoie le coup qui manquait.
        t.onGuest(t.guest.join())
        t.deliver()
        assertEquals(t.guest.moves, t.host.moves)
        assertEquals(1, t.host.moves.size)
        assertEquals(Player.SOUTH, t.hostView!!.state.turn)
    }

    @Test
    fun `un trou dans les coups fait remettre l'invite a niveau par l'hote`() {
        val t = Table(hostStarts = true)
        t.open()
        t.hostView = t.hostView!!.apply(0)
        t.onHost(t.host.play(0))
        t.toGuest.clear()
        // L'invité a raté le premier coup ; un message plus récent révèle le trou.
        t.onGuest(t.guest.receive(Wire.Move(0, 2, 1)))
        t.deliver()
        assertEquals(listOf(0), t.guest.moves)
        assertEquals(t.host.moves, t.guest.moves)
        assertEquals(
            t.hostView!!
                .state.turn.other,
            t.guestView!!.state.turn,
        )
    }

    @Test
    fun `l'abandon termine la partie des deux cotes - puis on rejoue en inversant qui commence`() {
        val t = Table(hostStarts = true)
        t.open()
        t.onGuest(t.guest.resign())
        t.deliver()
        assertEquals(Role.GUEST, t.host.resigned)
        assertTrue(OnlineEvent.OpponentResigned in t.hostEvents)
        assertNull(t.host.resign())
        t.onHost(t.host.askRematch())
        t.deliver()
        assertTrue(OnlineEvent.OpponentWantsRematch in t.guestEvents)
        assertNull(t.host.askRematch())
        t.onGuest(t.guest.askRematch())
        t.deliver()
        assertEquals(1, t.host.game)
        assertEquals(1, t.guest.game)
        assertFalse(t.host.hostStarts)
        assertFalse(t.guest.isOver)
        assertEquals(Player.NORTH, t.hostView!!.state.turn)
        assertEquals(Player.SOUTH, t.guestView!!.state.turn)
    }

    @Test
    fun `on ne redemande pas a rejouer tant que la partie n'est pas finie`() {
        val t = Table(hostStarts = true)
        t.open()
        assertNull(t.host.askRematch())
        t.onHost(t.host.receive(Wire.Rematch(0, Role.GUEST)))
        assertTrue(t.host.rematch.isEmpty())
    }

    @Test
    fun `depart - autre version et messages illisibles`() {
        val t = Table(hostStarts = true)
        t.open()
        assertEquals(listOf(OnlineEvent.OpponentLeft), t.host.receive(WireCodec.encode(Wire.Bye(Role.GUEST))).events)
        assertEquals(emptyList(), t.host.receive(Wire.Bye(Role.HOST)).events)
        assertEquals(listOf(OnlineEvent.VersionMismatch), t.host.receive("kev9|hello|g|x").events)
        assertEquals(t.host, t.host.receive("n'importe quoi").session)
        assertEquals(listOf(OnlineEvent.OpponentLeft), t.host.opponentGone().events)
        assertEquals(listOf<Wire>(Wire.Bye(Role.HOST)), t.host.leave().send)
        assertEquals(t.host, t.host.receive(Wire.Hello(Role.HOST, "moi")).session)
    }

    @Test
    fun `un coup impossible recu declenche une remise a niveau - pas une partie faussee`() {
        val t = Table(hostStarts = true)
        t.open()
        // Ce n'est pas le tour de l'invité : son « coup » est refusé et l'hôte renvoie l'état.
        val step = t.host.receive(Wire.Move(0, 0, 8))
        assertEquals(0, step.session.moves.size)
        assertTrue(step.send.single() is Wire.Sync)
        // Mauvaise partie : idem.
        assertTrue(
            t.guest
                .receive(Wire.Move(5, 0, 0))
                .send
                .single() is Wire.Sync,
        )
        // L'hôte, qui fait foi, renvoie son état à un invité perdu.
        assertTrue(
            t.host
                .receive(Wire.Sync(0, true, listOf(0), null))
                .send
                .single() is Wire.Sync,
        )
        assertTrue(
            t.host
                .receive(Wire.Sync(0, true, emptyList(), null))
                .send
                .isEmpty(),
        )
        // L'invité ignore un état impossible.
        assertEquals(t.guest, t.guest.receive(Wire.Sync(0, true, listOf(8), null)).session)
    }
}
