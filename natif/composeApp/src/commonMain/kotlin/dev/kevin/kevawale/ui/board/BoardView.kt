package dev.kevin.kevawale.ui.board

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevawale.presentation.board.BoardLayout
import dev.kevin.kevawale.presentation.board.BoardScene
import dev.kevin.kevawale.presentation.board.SeedEvent
import dev.kevin.kevawale.presentation.game.BoardUiState
import dev.kevin.kevawale.presentation.game.MoveAnimation
import dev.kevin.kevawale.presentation.game.PlayerLabel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.board_description
import dev.kevin.kevawale.resources.bois
import dev.kevin.kevawale.resources.pit_advised
import dev.kevin.kevawale.resources.pit_description
import dev.kevin.kevawale.resources.pit_playable
import dev.kevin.kevawale.ui.text.storeDescription
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Le plateau : couche statique en cache, couche animée redessinée à chaque image (sans recomposition),
 * appui avec aperçu du coup, et une case accessible par case (lecteur d'écran, tests).
 */
@Composable
fun BoardView(
    board: BoardUiState,
    animation: MoveAnimation?,
    fast: Boolean,
    storeOwners: List<PlayerLabel>,
    onPitTapped: (Int) -> Unit,
    onAnimationFinished: (Long) -> Unit,
    onSeedEvent: (SeedEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOrientationChanged: (portrait: Boolean) -> Unit = {},
    onBlockedTap: (Int) -> Unit = {},
) {
    val orientation by rememberUpdatedState(onOrientationChanged)
    val scene = remember { BoardScene(board.position) }
    val clock = remember { mutableLongStateOf(0L) }
    var pressed by remember { mutableIntStateOf(-1) }
    var layout by remember { mutableStateOf<BoardLayout?>(null) }
    val wood = imageResource(Res.drawable.bois)
    val measurer = rememberTextMeasurer()
    val latestBoard by rememberUpdatedState(board)
    val tap by rememberUpdatedState(onPitTapped)
    val blocked by rememberUpdatedState(onBlockedTap)
    SceneClock(scene, board, animation, fast, { layout }, clock, onAnimationFinished, onSeedEvent)

    BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val l = remember(w, h) { BoardLayout.compute(w, h) }
        SideEffect { layout = l }
        LaunchedEffect(l.portrait) { orientation(l.portrait) }
        val brushes = remember(l.seedR) { SeedBrushes(l.seedR) }
        val staticLayer = remember(l, wood) { Modifier.drawWithCache { onDrawBehind { paintBoard(l, wood) } } }
        val description = stringResource(Res.string.board_description)
        Spacer(Modifier.fillMaxSize().then(staticLayer).semantics { contentDescription = description })
        Spacer(
            Modifier
                .fillMaxSize()
                .pitPress(l, { latestBoard.legal }, { pressed = it }, { tap(it) }, { blocked(it) })
                .drawBehind {
                    paintOverlay(l, scene, OverlayInput(latestBoard, pressed, clock.longValue, showHint = true), brushes, measurer)
                },
        )
        PitNodes(l, board, storeOwners, onPitTapped)
    }
}

/**
 * Appui sur une case : la case s'allume (aperçu) tant que le doigt reste dessus ; lâcher joue, glisser dehors renonce.
 * Une case qu'on ne peut pas jouer répond aussi ([onBlocked]) : aucun toucher ne reste sans effet.
 */
private fun Modifier.pitPress(
    l: BoardLayout,
    legal: () -> Set<Int>,
    onPressed: (Int) -> Unit,
    onTap: (Int) -> Unit,
    onBlocked: (Int) -> Unit,
): Modifier =
    pointerInput(l) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val pit = l.hitPit(down.position.x, down.position.y)
            if (pit < 0) return@awaitEachGesture
            if (pit !in legal()) {
                onBlocked(pit)
                return@awaitEachGesture
            }
            onPressed(pit)
            var inside = true
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                inside = l.hitPit(change.position.x, change.position.y) == pit
                onPressed(if (inside) pit else -1)
                if (!change.pressed) break
            }
            onPressed(-1)
            if (inside && pit in legal()) onTap(pit)
        }
    }

/**
 * Horloge de la scène. En jeu : une image à la fois tant que quelque chose bouge (coup, éclats, halo des
 * cases jouables). En mode rapide (parcours automatisés) : aucune image, recalage à chaque coup.
 */
@Composable
private fun SceneClock(
    scene: BoardScene,
    board: BoardUiState,
    animation: MoveAnimation?,
    fast: Boolean,
    layout: () -> BoardLayout?,
    clock: MutableLongState,
    onAnimationFinished: (Long) -> Unit,
    onSeedEvent: (SeedEvent) -> Unit,
) {
    val latestBoard by rememberUpdatedState(board)
    val latestAnimation by rememberUpdatedState(animation)
    val finished by rememberUpdatedState(onAnimationFinished)
    val seedEvent by rememberUpdatedState(onSeedEvent)
    if (fast) {
        LaunchedEffect(board.position) {
            scene.sync(board.position)
            clock.longValue++
        }
        return
    }
    LaunchedEffect(Unit) {
        while (true) {
            withInfiniteAnimationFrameMillis { now ->
                latestAnimation?.let { scene.start(it, now) }
                if (!scene.isAnimating) scene.sync(latestBoard.position)
                val t = scene.tick(now, layout())
                t.events.forEach(seedEvent)
                t.finished?.let(finished)
                val b = latestBoard
                val alive =
                    scene.isAnimating || scene.particles.isNotEmpty() || scene.flashes.isNotEmpty() || b.legal.isNotEmpty() ||
                        b.hint != null
                // Rien ne bouge, seul le halo des cases jouables respire : une image sur deux suffit
                // (GPU et batterie sur les téléphones modestes).
                val busy = scene.isAnimating || scene.particles.isNotEmpty() || scene.flashes.isNotEmpty() || t.finished != null
                val due = busy || now - clock.longValue >= IDLE_FRAME_MS
                if ((alive || t.finished != null) && due) clock.longValue = now
            }
        }
    }
}

/** Nœuds invisibles posés sur chaque case et chaque grenier : lecteur d'écran et tests automatisés. */
@Composable
private fun PitNodes(
    l: BoardLayout,
    board: BoardUiState,
    storeOwners: List<PlayerLabel>,
    onPitTapped: (Int) -> Unit,
) {
    val density = LocalDensity.current
    val playable = stringResource(Res.string.pit_playable)
    val advised = stringResource(Res.string.pit_advised)
    l.pits.forEachIndexed { i, p ->
        val legal = i in board.legal
        val seeds = board.position.pits[i]
        val text = pluralStringResource(Res.plurals.pit_description, seeds, i + 1, seeds)
        Box(
            Modifier
                .offset { IntOffset((p.x - p.r).roundToInt(), (p.y - p.r).roundToInt()) }
                .size(with(density) { (p.r * 2).toDp() })
                .testTag("case-$i")
                .semantics {
                    contentDescription = text
                    role = Role.Button
                    stateDescription = listOfNotNull(playable.takeIf { legal }, advised.takeIf { board.hint == i }).joinToString(", ")
                    if (legal) {
                        onClick {
                            onPitTapped(i)
                            true
                        }
                    }
                },
        )
    }
    l.stores.forEachIndexed { i, s ->
        val text = storeOwners.getOrNull(i)?.let { storeDescription(it, board.position.scores[i]) }.orEmpty()
        Box(
            Modifier
                .offset { IntOffset(s.x.roundToInt(), s.y.roundToInt()) }
                .size(with(density) { s.w.toDp() }, with(density) { s.h.toDp() })
                .testTag("grenier-$i")
                .semantics { contentDescription = text },
        )
    }
}

/** Cadence du plateau au repos : environ 30 images par seconde. */
private const val IDLE_FRAME_MS = 30L
