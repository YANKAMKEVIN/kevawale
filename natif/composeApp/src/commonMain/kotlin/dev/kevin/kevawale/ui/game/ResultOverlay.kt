package dev.kevin.kevawale.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevawale.presentation.game.OnlineUiState
import dev.kevin.kevawale.presentation.game.ResultKind
import dev.kevin.kevawale.presentation.game.ResultUiState
import dev.kevin.kevawale.presentation.game.StarUiState
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.goal_met
import dev.kevin.kevawale.resources.goal_missed
import dev.kevin.kevawale.resources.online_friend_left
import dev.kevin.kevawale.resources.online_leave
import dev.kevin.kevawale.resources.online_rematch
import dev.kevin.kevawale.resources.online_rematch_accept
import dev.kevin.kevawale.resources.online_rematch_asked
import dev.kevin.kevawale.resources.online_rematch_waiting
import dev.kevin.kevawale.resources.result_again
import dev.kevin.kevawale.resources.result_defeat
import dev.kevin.kevawale.resources.result_draw
import dev.kevin.kevawale.resources.result_ending
import dev.kevin.kevawale.resources.result_menu
import dev.kevin.kevawale.resources.result_next
import dev.kevin.kevawale.resources.result_retry
import dev.kevin.kevawale.resources.result_unlocked
import dev.kevin.kevawale.resources.result_victory
import dev.kevin.kevawale.resources.result_wins
import dev.kevin.kevawale.resources.stars_earned
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.Portrait
import dev.kevin.kevawale.ui.components.StarRow
import dev.kevin.kevawale.ui.components.ndopMotif
import dev.kevin.kevawale.ui.components.ndopPiece
import dev.kevin.kevawale.ui.text.goalText
import dev.kevin.kevawale.ui.text.playerName
import dev.kevin.kevawale.ui.text.reasonText
import dev.kevin.kevawale.ui.text.victoryTitle
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Fin de partie : médaillon, verdict, scores qui défilent, étoiles qui éclosent, citation du Maître. */
@Composable
fun ResultOverlay(
    result: ResultUiState,
    onNext: () -> Unit,
    onAgain: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
    online: OnlineUiState? = null,
) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Box(
        modifier
            .fillMaxSize()
            .background(KevColors.Scrim)
            // Bloque les touchers vers le plateau sans fusionner la sémantique (lecteur d'écran, tests).
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("resultat"),
        contentAlignment = Alignment.Center,
    ) {
        if (result.celebrate) SeedRain(Modifier.fillMaxSize())
        Column(
            modifier =
                Modifier
                    .safeDrawingPadding()
                    .padding(Spacing.l)
                    .widthIn(max = Dimens.contentMaxWidth)
                    .graphicsLayer {
                        alpha = appear.value.coerceIn(0f, 1f)
                        scaleX = 0.9f + 0.1f * appear.value
                        scaleY = 0.9f + 0.1f * appear.value
                    }.ndopPiece()
                    .ndopMotif(DIALOG_MOTIF)
                    .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            // Sur un petit écran, le récit défile ; les boutons restent toujours visibles en dessous.
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                ResultDetails(result)
            }
            if (online != null) OnlineActions(result, online, onAgain, onHome) else Actions(result, onNext, onAgain, onHome)
        }
    }
}

/** Le récit de la partie : médaillon, verdict, scores, étoiles, citation, récompenses. */
@Composable
private fun ResultDetails(result: ResultUiState) {
    result.opponent?.let {
        val name = playerName(it.label)
        Portrait(it.portrait, name, Color(it.accent.toInt()), Dimens.medal, glow = true)
    }
    Text(
        title(result),
        style = KevTheme.type.title.copy(color = if (result.kind == ResultKind.DEFEAT) KevColors.Ivory else KevColors.Seed),
        modifier = Modifier.semantics { heading() }.testTag("verdict"),
    )
    Scores(result)
    ResultStory(result)
    reasonText(result.reason)?.let { Text(it, style = KevTheme.type.bodySmall, textAlign = TextAlign.Center) }
    result.stars?.let { Stars(it) }
    result.quote?.let { Text(it, style = KevTheme.type.quote, textAlign = TextAlign.Center) }
    result.unlockedPlace?.let {
        Text(stringResource(Res.string.result_unlocked, it), style = KevTheme.type.label, textAlign = TextAlign.Center)
    }
    ResultRewards(result)
}

/** Étoiles qui éclosent, puis la liste des objectifs (atteint ou non). */
@Composable
private fun Stars(stars: List<StarUiState>) {
    val earned = stars.map { it.earned }
    StarRow(
        earned,
        stringResource(Res.string.stars_earned, earned.count { it }, earned.size),
        size = Dimens.starBig,
        animate = true,
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        stars.forEach { s ->
            val goal = goalText(s.goal)
            val spoken = stringResource(if (s.earned) Res.string.goal_met else Res.string.goal_missed, goal)
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
            ) {
                // Atteint : coche jade. Manqué : croix terre cuite, nettement lisible (et pas seulement par la couleur).
                Text(
                    if (s.earned) "✓" else "✗",
                    style = KevTheme.type.body.copy(color = if (s.earned) KevColors.Jade else KevColors.TerracottaLight),
                )
                Text(
                    goal,
                    style = KevTheme.type.bodySmall.copy(color = if (s.earned) KevColors.Ivory else KevColors.IvoryDim),
                )
            }
        }
    }
}

@Composable
private fun Actions(
    result: ResultUiState,
    onNext: () -> Unit,
    onAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val w = Modifier.fillMaxWidth().widthIn(max = Dimens.menuMaxWidth)
    if (result.hasNext) {
        AppButton(
            stringResource(if (result.nextIsEnding) Res.string.result_ending else Res.string.result_next),
            onNext,
            w.testTag("suivant"),
            ButtonStyle.PRIMARY,
        )
    }
    AppButton(
        stringResource(if (result.kind == ResultKind.DEFEAT) Res.string.result_retry else Res.string.result_again),
        onAgain,
        w.testTag("rejouer"),
        if (result.hasNext) ButtonStyle.NORMAL else ButtonStyle.PRIMARY,
    )
    AppButton(stringResource(Res.string.result_menu), onHome, w.testTag("menu-principal"), ButtonStyle.GHOST)
}

/** En ligne : la revanche se joue à deux, elle part quand l'ami accepte. */
@Composable
private fun OnlineActions(
    result: ResultUiState,
    online: OnlineUiState,
    onAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val w = Modifier.fillMaxWidth().widthIn(max = Dimens.menuMaxWidth)
    val friend = result.opponent?.let { playerName(it.label) }.orEmpty()
    when {
        online.opponentLeft -> Text(stringResource(Res.string.online_friend_left, friend), style = KevTheme.type.bodySmall)
        online.iWantRematch ->
            Text(
                stringResource(Res.string.online_rematch_waiting, friend),
                style = KevTheme.type.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("revanche-attente"),
            )
        else -> {
            if (online.opponentWantsRematch) {
                Text(stringResource(Res.string.online_rematch_asked, friend), style = KevTheme.type.label, textAlign = TextAlign.Center)
            }
            AppButton(
                stringResource(if (online.opponentWantsRematch) Res.string.online_rematch_accept else Res.string.online_rematch),
                onAgain,
                w.testTag("rejouer"),
                ButtonStyle.PRIMARY,
            )
        }
    }
    AppButton(stringResource(Res.string.online_leave), onHome, w.testTag("menu-principal"), ButtonStyle.GHOST)
}

@Composable
private fun title(r: ResultUiState): String =
    when (r.kind) {
        ResultKind.VICTORY -> r.praise?.let { victoryTitle(it.title) } ?: stringResource(Res.string.result_victory)
        ResultKind.DEFEAT -> stringResource(Res.string.result_defeat)
        ResultKind.DRAW -> stringResource(Res.string.result_draw)
        ResultKind.DUO_WIN -> stringResource(Res.string.result_wins, r.winner?.let { playerName(it) }.orEmpty())
    }

/** Les deux scores défilent de 0 à leur valeur. */
@Composable
private fun Scores(r: ResultUiState) {
    var target by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { target = true }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xl), verticalAlignment = Alignment.CenterVertically) {
        r.scores.forEachIndexed { i, v ->
            if (i > 0) Text("·", style = KevTheme.type.number.copy(color = KevColors.IvoryFaint))
            val shown by animateIntAsState(if (target) v else 0, tween(COUNT_MS))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(shown.toString(), style = KevTheme.type.number, modifier = Modifier.testTag("score-$i"))
                Text(playerName(r.names[i]), style = KevTheme.type.bodySmall)
            }
        }
    }
}

private const val COUNT_MS = 900

/** Le motif ndop reste discret sous le texte du bordereau de résultat. */
private const val DIALOG_MOTIF = 0.16f
