package dev.kevin.kevawale.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.presentation.game.BoardUiState
import dev.kevin.kevawale.presentation.game.GameEvent
import dev.kevin.kevawale.presentation.game.GameUiState
import dev.kevin.kevawale.presentation.game.GameViewModel
import dev.kevin.kevawale.presentation.game.PlayerLabel
import dev.kevin.kevawale.presentation.game.PlayerStatus
import dev.kevin.kevawale.presentation.game.PlayerUiState
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.action_hint
import dev.kevin.kevawale.resources.action_menu
import dev.kevin.kevawale.resources.action_undo
import dev.kevin.kevawale.ui.board.BoardView
import dev.kevin.kevawale.ui.components.KevIcons
import dev.kevin.kevawale.ui.components.RoundIconButton
import dev.kevin.kevawale.ui.components.ScreenBackground
import dev.kevin.kevawale.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevawale.ui.text.playerName
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.Spacing
import dev.kevin.kit.ui.ImmersiveMode
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import dev.kevin.kit.ui.edgeSwipeBack
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    launch: GameLaunch,
    viewModel: GameViewModel = koinViewModel { parametersOf(launch) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    ImmersiveMode()
    PlatformBackHandler(enabled = true) { viewModel.onEvent(GameEvent.BackPressed) }
    GameScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = Modifier.edgeSwipeBack(LocalEdgeSwipeBack.current) { viewModel.onEvent(GameEvent.BackPressed) },
    )
}

@Composable
fun GameScreenContent(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var boardPortrait by remember { mutableStateOf(false) }
    ScreenBackground(modifier.testTag("ecran-partie")) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                PlayerCard(state.players[1], side = 1, modifier = Modifier.weight(1f), boardPortrait = boardPortrait)
                RoundIconButton(
                    KevIcons.Menu,
                    stringResource(Res.string.action_menu),
                    { onEvent(GameEvent.MenuClicked) },
                    Modifier.testTag("menu"),
                )
            }
            state.coach?.let { CoachBanner(it, Modifier.fillMaxWidth()) }
            state.online?.takeIf { state.result == null }?.let { OnlineBanner(it, opponentName(state), Modifier.fillMaxWidth()) }
            BoardView(
                board = state.board,
                animation = state.animation,
                fast = state.fast,
                storeOwners = state.players.map { it.label },
                onPitTapped = { onEvent(GameEvent.PitTapped(it)) },
                onAnimationFinished = { onEvent(GameEvent.AnimationFinished(it)) },
                onSeedEvent = { onEvent(GameEvent.BoardEffect(it)) },
                onOrientationChanged = { boardPortrait = it },
                onBlockedTap = { onEvent(GameEvent.BlockedPitTapped(it)) },
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("plateau"),
            )
            BottomBar(state, boardPortrait, onEvent)
        }
        GameToast(state.toast, Modifier.align(Alignment.Center))
        if (state.isPaused) {
            PauseSheet(
                canResign = state.canResign,
                canRestart = state.online == null,
                onResume = { onEvent(GameEvent.ResumeClicked) },
                onRestart = { onEvent(GameEvent.RestartClicked) },
                onResign = { onEvent(GameEvent.ResignClicked) },
                onQuit = { onEvent(GameEvent.QuitClicked) },
            )
        }
        state.result?.let {
            ResultOverlay(
                result = it,
                online = state.online,
                onNext = { onEvent(GameEvent.NextClicked) },
                onAgain = { onEvent(GameEvent.AgainClicked) },
                onHome = { onEvent(GameEvent.HomeClicked) },
            )
        }
    }
}

@Composable
private fun opponentName(state: GameUiState): String = playerName(state.players[1].label)

/** Sous le plateau : la carte du joueur, annuler, conseil. */
@Composable
private fun BottomBar(
    state: GameUiState,
    boardPortrait: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        PlayerCard(state.players[0], side = 0, modifier = Modifier.weight(1f), boardPortrait = boardPortrait)
        // En ligne, ni retour arrière ni conseil : le coup est déjà parti chez l'ami.
        if (state.mode != MatchMode.ONLINE) {
            RoundIconButton(
                KevIcons.Undo,
                stringResource(Res.string.action_undo),
                { onEvent(GameEvent.UndoClicked) },
                Modifier.testTag("annuler"),
                enabled = state.canUndo,
            )
            if (state.mode != MatchMode.DUO) {
                RoundIconButton(
                    KevIcons.Hint,
                    stringResource(Res.string.action_hint),
                    { onEvent(GameEvent.HintClicked) },
                    Modifier.testTag("conseil"),
                    enabled = state.canHint,
                    tint = KevColors.Jade,
                )
            }
        }
    }
}

@Preview
@Composable
private fun GameScreenPreview() {
    val match = Match.start(MatchMode.QUICK, Player.SOUTH, level = 3)
    KevAwaleTheme {
        Box(Modifier.fillMaxSize()) {
            GameScreenContent(
                state =
                    GameUiState(
                        mode = MatchMode.QUICK,
                        players =
                            listOf(
                                PlayerUiState(
                                    PlayerLabel.Me,
                                    null,
                                    GameViewModel.GOLD,
                                    isHuman = true,
                                    isActive = true,
                                    status = PlayerStatus.YOUR_TURN,
                                ),
                                PlayerUiState(
                                    PlayerLabel.Level("Habitué", 3, 6),
                                    null,
                                    GameViewModel.TERRACOTTA,
                                    isHuman = false,
                                    isActive = false,
                                    status = PlayerStatus.WAITING,
                                ),
                            ),
                        board = BoardUiState(match.state, legal = setOf(0, 1, 2, 3, 4, 5)),
                        canHint = true,
                    ),
                onEvent = {},
            )
        }
    }
}
