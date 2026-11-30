package dev.kevin.kevawale.presentation.board

import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.domain.model.MoveResult
import dev.kevin.kevawale.domain.model.Player
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Emplacements : 0..11 cases, 12 grenier Sud, 13 grenier Nord. */
fun storeOf(p: Player): Int = 12 + p.index

class Seed(
    val id: Int,
    val variant: Int,
    val rot: Float,
    var loc: Int,
    var slot: Int,
)

private class Tween(
    val fromLoc: Int,
    val fromSlot: Int,
    val start: Long,
    val dur: Long,
    val lift: Float,
)

/** Ce qui se passe pendant l'animation d'un coup (sons, vibrations, éclats). */
sealed interface SeedEvent {
    data class Drop(
        val loc: Int,
        val index: Int,
        val total: Int,
    ) : SeedEvent

    data class Captured(
        val pit: Int,
        val seeds: Int,
        val chain: Int,
    ) : SeedEvent

    data class Stored(
        val player: Player,
    ) : SeedEvent

    data object Sweep : SeedEvent

    data object GrandSlam : SeedEvent
}

/** Rythme des semailles (ms). */
data class Timing(
    val step: Long,
    val flight: Long,
    val pause: Long,
) {
    companion object {
        val CALM = Timing(260, 380, 420)
        val NORMAL = Timing(170, 300, 300)
        val BRISK = Timing(95, 200, 180)
        val INSTANT = Timing(0, 1, 0)
    }
}

/** Position d'une graine à l'écran et sa hauteur (0 = posée). */
data class SeedPos(
    val x: Float,
    val y: Float,
    val z: Float,
)

/**
 * Les 48 graines, leur place et les animations en cours (horloge en millisecondes fournie de l'extérieur :
 * images de l'écran en jeu, temps simulé en test). Portage du jeu web.
 */
class SeedField(
    state: GameState,
) {
    var seeds: List<Seed> = emptyList()
        private set
    private var lists: List<MutableList<Seed>> = emptyList()
    private val tweens = HashMap<Int, Tween>()
    private val events = ArrayList<Pair<Long, SeedEvent>>()
    private var finishAt = 0L
    var animating: Boolean = false
        private set

    init {
        reset(state)
    }

    fun reset(state: GameState) {
        val all = ArrayList<Seed>(48)
        lists = List(14) { ArrayList() }
        tweens.clear()
        events.clear()
        animating = false
        var id = 0

        fun put(
            loc: Int,
            n: Int,
        ) {
            repeat(n) {
                val h = sin(id * 91.7 + 3.3) * 1000
                val s = Seed(id, id % 5, ((h - floor(h)) * PI * 2).toFloat(), loc, 0)
                id++
                push(s, loc)
                all += s
            }
        }
        state.pits.forEachIndexed { i, n -> put(i, n) }
        put(12, state.scores[0])
        put(13, state.scores[1])
        seeds = all
    }

    private fun push(
        s: Seed,
        loc: Int,
    ) {
        val list = lists[loc]
        s.loc = loc
        s.slot = list.size
        list += s
    }

    fun count(loc: Int): Int = lists[loc].size

    /** Planifie l'animation d'un coup à partir de `now`. */
    fun animate(
        r: MoveResult,
        mover: Player,
        now: Long,
        t: Timing,
    ) {
        tweens.clear()
        events.clear()

        fun move(
            s: Seed,
            to: Int,
            start: Long,
            dur: Long,
            lift: Float,
        ) {
            val fromLoc = s.loc
            val fromSlot = s.slot
            push(s, to)
            tweens[s.id] = Tween(fromLoc, fromSlot, start, dur, lift)
        }
        val origin = lists[r.from].toList()
        lists[r.from].clear()
        var tEnd = now
        origin.forEachIndexed { i, s ->
            val to = r.path.getOrNull(i) ?: return@forEachIndexed
            val start = now + i * t.step
            move(s, to, start, t.flight, 1f)
            events += (start + t.flight) to SeedEvent.Drop(to, i, origin.size)
            tEnd = max(tEnd, start + t.flight)
        }
        var cursor = tEnd + if (r.captures.isNotEmpty() || r.sweep != null || r.grandSlam) t.pause else 0
        if (r.grandSlam) events += cursor to SeedEvent.GrandSlam
        r.captures.forEachIndexed { j, c ->
            val taken = lists[c.pit].toList()
            lists[c.pit].clear()
            events += cursor to SeedEvent.Captured(c.pit, c.seeds, j)
            taken.forEachIndexed { k, s -> move(s, storeOf(mover), cursor + (k * t.step * 0.25).toLong(), (t.flight * 1.4).toLong(), 1.6f) }
            cursor += (t.step * 1.6 + t.flight * 0.3).toLong()
            tEnd = max(tEnd, cursor + (t.flight * 1.4).toLong())
        }
        if (r.captures.isNotEmpty()) events += tEnd to SeedEvent.Stored(mover)
        if (r.sweep != null) {
            val at = max(cursor, tEnd) + t.pause
            events += at to SeedEvent.Sweep
            for (pit in 0 until 12) {
                val taken = lists[pit].toList()
                lists[pit].clear()
                val to = storeOf(if (pit < 6) Player.SOUTH else Player.NORTH)
                taken.forEachIndexed { k, s -> move(s, to, at + k * SWEEP_STAGGER, (t.flight * 1.5).toLong(), 1.2f) }
                if (taken.isNotEmpty()) tEnd = max(tEnd, at + taken.size * SWEEP_STAGGER + (t.flight * 1.5).toLong())
            }
        }
        events.sortBy { it.first }
        finishAt = tEnd
        animating = true
    }

    /** Fait avancer le temps : renvoie les événements échus ; vrai dans `done` quand tout est posé. */
    fun update(now: Long): List<SeedEvent> {
        if (!animating) return emptyList()
        val due = ArrayList<SeedEvent>()
        while (events.isNotEmpty() && events.first().first <= now) due += events.removeAt(0).second
        if (now >= finishAt) {
            due += events.map { it.second }
            events.clear()
            tweens.clear()
            animating = false
        }
        return due
    }

    /** Termine tout de suite (mode rapide, écran quitté). */
    fun finishNow(): List<SeedEvent> = update(Long.MAX_VALUE)

    fun position(
        l: BoardLayout,
        s: Seed,
        now: Long,
    ): SeedPos {
        val target = anchor(l, s.loc, s.slot)
        val tw = tweens[s.id] ?: return SeedPos(target.x, target.y, 0f)
        val from = anchor(l, tw.fromLoc, tw.fromSlot)
        val k = min(1f, max(0f, (now - tw.start).toFloat() / tw.dur))
        if (k <= 0f) return SeedPos(from.x, from.y, 0f)
        val e = if (k < 0.5f) 2 * k * k else 1 - (-2 * k + 2).pow(2) / 2
        val z = sin(PI * k).toFloat() * l.cell * 0.35f * tw.lift
        return SeedPos(from.x + (target.x - from.x) * e, from.y + (target.y - from.y) * e, z)
    }

    /** Vérifie que l'affichage correspond exactement à l'état logique. */
    fun matches(state: GameState): Boolean =
        state.pits.withIndex().all { (i, n) -> count(i) == n } && count(12) == state.scores[0] && count(13) == state.scores[1]

    companion object {
        private const val SWEEP_STAGGER = 30L

        fun anchor(
            l: BoardLayout,
            loc: Int,
            slot: Int,
        ): Point =
            if (loc <
                12
            ) {
                BoardLayout.slotInPit(l.pits[loc], slot, l.seedR)
            } else {
                BoardLayout.slotInStore(l.stores[loc - 12], slot, l.seedR)
            }
    }
}
