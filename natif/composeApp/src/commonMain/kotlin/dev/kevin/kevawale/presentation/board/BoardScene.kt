package dev.kevin.kevawale.presentation.board

import dev.kevin.kevawale.domain.model.GameState
import dev.kevin.kevawale.presentation.game.MoveAnimation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Éclat d'or projeté par une capture. */
class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val size: Float,
    val max: Float,
    /** Pesanteur (proportionnelle à la taille du plateau). */
    val gravity: Float,
) {
    var life: Float = 0f
    val remaining: Float get() = 1f - life / max
}

/** Ce qu'une image de l'animation a produit. */
data class SceneTick(
    val events: List<SeedEvent>,
    /** Identifiant du coup dont l'animation vient de se terminer. */
    val finished: Long?,
)

/**
 * La scène animée du plateau, indépendante du dessin : graines (via [SeedField]), éclats de capture
 * et horloge des coups. L'écran l'avance à chaque image ; les tests l'avancent en temps simulé.
 */
class BoardScene(
    initial: GameState,
    private val random: Random = Random(SEED),
) {
    val seedField = SeedField(initial)
    val particles = ArrayList<Particle>()

    /** Cases capturées récemment : instant de l'éclat. */
    val flashes = HashMap<Int, Long>()
    private var lastStarted = -1L
    private var running: Long? = null
    private var lastFrame = -1L

    val isAnimating: Boolean get() = seedField.animating

    /** Recale les graines sur la position logique quand aucun coup n'est en cours (départ, retour arrière). */
    fun sync(position: GameState) {
        if (!seedField.animating && !seedField.matches(position)) seedField.reset(position)
    }

    /** Démarre l'animation d'un coup (une seule fois par identifiant). */
    fun start(
        animation: MoveAnimation,
        now: Long,
    ): Boolean {
        if (animation.id == lastStarted) return false
        lastStarted = animation.id
        if (seedField.animating) seedField.finishNow()
        seedField.animate(animation.result, animation.mover, now, animation.timing)
        running = animation.id
        return true
    }

    fun tick(
        now: Long,
        layout: BoardLayout?,
    ): SceneTick {
        val dt = if (lastFrame < 0) FRAME_MS else (now - lastFrame).toFloat().coerceIn(0f, MAX_DT)
        lastFrame = now
        val events = seedField.update(now)
        for (e in events) {
            if (e is SeedEvent.Captured) {
                flashes[e.pit] = now
                if (layout != null) burst(layout.pits[e.pit], e.seeds, layout.cell)
            }
        }
        flashes.entries.removeAll { now - it.value > FLASH_MS }
        stepParticles(dt / FRAME_MS)
        var finished: Long? = null
        if (!seedField.animating && running != null) {
            finished = running
            running = null
        }
        return SceneTick(events, finished)
    }

    private fun burst(
        c: Circle,
        seeds: Int,
        cell: Float,
    ) {
        val n = PARTICLES_BASE + seeds * PARTICLES_PER_SEED
        repeat(n) {
            val a = random.nextFloat() * 2 * PI.toFloat()
            val v = cell * (SPEED_MIN + random.nextFloat() * SPEED_SPAN)
            particles +=
                Particle(
                    c.x,
                    c.y,
                    cos(a) * v,
                    sin(a) * v - cell * LIFT,
                    cell * (SIZE_MIN + random.nextFloat() * SIZE_SPAN),
                    LIFE_MIN + random.nextFloat() * LIFE_SPAN,
                    cell * GRAVITY,
                )
        }
    }

    private fun stepParticles(k: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life += k
            p.x += p.vx * k
            p.y += p.vy * k
            p.vy += p.gravity * k
            p.vx *= DRAG
            if (p.remaining <= 0f) it.remove()
        }
    }

    private companion object {
        const val SEED = 7
        const val FRAME_MS = 16.67f
        const val MAX_DT = 50f
        const val FLASH_MS = 600L
        const val PARTICLES_BASE = 10
        const val PARTICLES_PER_SEED = 4
        const val SPEED_MIN = 0.02f
        const val SPEED_SPAN = 0.05f
        const val LIFT = 0.02f
        const val SIZE_MIN = 0.02f
        const val SIZE_SPAN = 0.03f
        const val LIFE_MIN = 30f
        const val LIFE_SPAN = 25f
        const val GRAVITY = 0.0006f
        const val DRAG = 0.97f
    }
}
