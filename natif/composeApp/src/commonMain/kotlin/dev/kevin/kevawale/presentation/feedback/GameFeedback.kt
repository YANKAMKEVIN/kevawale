package dev.kevin.kevawale.presentation.feedback

import dev.kevin.kevawale.domain.model.GameSettings
import dev.kevin.kevawale.presentation.board.SeedEvent
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlin.math.roundToInt

/** Noms des sons de la banque (rendue depuis le synthé du jeu web, voir natif/outils/sons.ts). */
object Sounds {
    const val DROP_VARIANTS = 8
    const val MUSIC = "musique"
    const val PICK = "prise"
    const val STORE = "grenier"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val DEFEAT = "defaite"

    fun drop(variant: Int) = "graine_$variant"

    fun star(i: Int) = "etoile_$i"

    fun capture(
        chain: Int,
        big: Boolean,
    ) = "capture_${chain}_${if (big) "grande" else "petite"}"

    val ALL: List<String> =
        (0 until DROP_VARIANTS).map(::drop) +
            listOf(MUSIC, PICK, STORE, UI, VICTORY, DEFEAT) +
            (0..2).map(::star) +
            (0..3).flatMap { listOf(capture(it, false), capture(it, true)) }
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    /** Une graine tombe : « toc » boisé de plus en plus aigu au fil du semis, effleurement haptique. */
    fun drop(
        index: Int,
        total: Int,
    ) {
        val ratio = index.toFloat() / maxOf(1, total - 1)
        sounds.play(Sounds.drop((ratio * (Sounds.DROP_VARIANTS - 1)).roundToInt().coerceIn(0, Sounds.DROP_VARIANTS - 1)), sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Un moment de l'animation du plateau : graine posée, capture, graines rangées au grenier. */
    fun board(e: SeedEvent) {
        when (e) {
            is SeedEvent.Drop -> drop(e.index, e.total)
            is SeedEvent.Captured -> capture(e.chain, e.seeds)
            is SeedEvent.Stored, SeedEvent.Sweep -> store()
            SeedEvent.GrandSlam -> Unit
        }
    }

    fun pick() {
        sounds.play(Sounds.PICK, sfx)
        if (hapticsOn) haptics.click()
    }

    /** Capture : arpège de balafon (plus long dans une chaîne), choc proportionnel aux graines prises. */
    fun capture(
        chain: Int,
        seeds: Int,
    ) {
        sounds.play(Sounds.capture(chain.coerceIn(0, 3), seeds >= 3), sfx)
        if (hapticsOn) haptics.thud((seeds + chain * 2) / 10f)
    }

    fun store() = sounds.play(Sounds.STORE, sfx)

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun victory() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    fun defeat() {
        sounds.play(Sounds.DEFEAT, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)
}
