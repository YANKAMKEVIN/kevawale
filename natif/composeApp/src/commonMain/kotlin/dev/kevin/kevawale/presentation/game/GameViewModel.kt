package dev.kevin.kevawale.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.coach.Coach
import dev.kevin.kevawale.domain.coach.CoachTip
import dev.kevin.kevawale.domain.coach.CoachTopic
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.AiProfile
import dev.kevin.kevawale.domain.model.AnimSpeed
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.MoveResult
import dev.kevin.kevawale.domain.model.Outcome
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kevawale.domain.usecase.ChooseAiMoveUseCase
import dev.kevin.kevawale.domain.usecase.GetHintUseCase
import dev.kevin.kevawale.domain.usecase.MarkTutorialSeenUseCase
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.domain.usecase.RecordMatchResultUseCase
import dev.kevin.kevawale.domain.usecase.RecordVictoryUseCase
import dev.kevin.kevawale.domain.usecase.ResumeMatchUseCase
import dev.kevin.kevawale.domain.usecase.SaveCurrentMatchUseCase
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.board.Timing
import dev.kevin.kevawale.presentation.feedback.GameFeedback
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import dev.kevin.kevawale.presentation.online.OnlineRoom
import dev.kevin.kevawale.presentation.online.RoomPhase
import dev.kevin.kevawale.presentation.online.RoomState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.TimeSource

/** Les deux camps d'une partie : l'étiquette affichée, pour l'IA son profil, et si ce camp joue d'un autre téléphone. */
data class Side(
    val label: PlayerLabel,
    val portrait: String?,
    val accent: Long,
    val profile: AiProfile?,
    val remote: Boolean = false,
) {
    /** Ce camp joue sur cet écran (ni l'IA, ni l'ami en ligne). */
    val isLocalHuman: Boolean get() = profile == null && !remote
}

/** Dépendances du ViewModel de partie (cas d'usage et services), regroupées pour l'injection. */
class GameDeps(
    val config: AppConfig,
    val navigator: AppNavigator,
    val observeProgress: ObserveProgressUseCase,
    val saveCurrent: SaveCurrentMatchUseCase,
    val resume: ResumeMatchUseCase,
    val chooseAiMove: ChooseAiMoveUseCase,
    val hint: GetHintUseCase,
    val feedback: GameFeedback,
    val extras: GameExtras,
)

/** Ce que la partie laisse derrière elle : résultat au palmarès, victoires qui font monter le rang, première partie entamée. */
class GameExtras(
    val record: RecordMatchResultUseCase,
    val recordVictory: RecordVictoryUseCase,
    val markTutorialSeen: MarkTutorialSeenUseCase,
    /** Le salon de l'appli (partie en ligne). */
    val room: OnlineRoom? = null,
)

/**
 * Orchestration d'une partie à l'écran : tours, IA, animations, sons, sauvegarde à chaque coup,
 * pause, fin de partie et suite de la Route des Maîtres.
 */
class GameViewModel(
    private val launch: GameLaunch,
    private val deps: GameDeps,
) : ViewModel() {
    private val online: OnlineGame? =
        (launch as? GameLaunch.Online)?.let { OnlineGame(requireNotNull(deps.extras.room) { "Partie en ligne sans salon" }) }
    private var match: Match = startMatch()
    private val sides: List<Side> = sidesFor(match)
    private var busy = false
    private var fedWarned = false
    private var nextId = 1L
    private var pendingAnimation: Pair<Long, CompletableDeferred<Unit>>? = null
    private var turnJob: Job? = null

    /** En ligne : l'écran ne suit plus le salon (il va être remplacé, ou on le quitte). */
    private var detached = false

    /** Première partie guidée : leçons déjà apprises et leçon en cours. */
    private val coaching =
        launch is GameLaunch.FirstGame ||
            // Première partie quittée avant le premier coup, puis reprise : les leçons reprennent avec elle.
            (launch is GameLaunch.Resume && !deps.observeProgress().value.tutorialSeen && match.plies == 0)
    private var learned = emptySet<CoachTopic>()
    private var tip: CoachTip? = null

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    init {
        deps.saveCurrent(match)
        Masters
            .byId(
                match.masterId,
            )?.takeIf { launch is GameLaunch.Campaign }
            ?.let { showToast(ToastMessage.Lesson(it.lesson), info = true) }
        online?.let { o -> viewModelScope.launch { o.room.state.collect(::onRoom) } }
        nextTurn()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.PitTapped -> humanMove(event.pit)
            is GameEvent.BlockedPitTapped -> explainBlocked(event.pit)
            is GameEvent.AnimationFinished -> pendingAnimation?.takeIf { it.first == event.id }?.second?.complete(Unit)
            is GameEvent.BoardEffect -> deps.feedback.board(event.effect)
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.MenuClicked -> setPaused(true)
            GameEvent.BackPressed -> back()
            GameEvent.ResumeClicked -> setPaused(false)
            GameEvent.RestartClicked -> if (online == null) deps.navigator.replace(Route.Game(restartLaunch()))
            GameEvent.ResignClicked -> resign()
            GameEvent.QuitClicked, GameEvent.HomeClicked -> {
                // En ligne, on quitte le salon et l'ami en est prévenu.
                detached = true
                online?.room?.leave()
                deps.navigator.home()
            }
            GameEvent.NextClicked -> next()
            GameEvent.AgainClicked -> again()
        }
    }

    private fun startMatch(): Match =
        when (launch) {
            is GameLaunch.Campaign -> {
                val m = requireNotNull(Masters.byId(launch.masterId)) { "Maître inconnu : ${launch.masterId}" }
                Match.start(MatchMode.CAMPAIGN, m.starter, m.id)
            }
            is GameLaunch.Quick -> Match.start(MatchMode.QUICK, launch.starter, level = launch.level)
            GameLaunch.Duo -> Match.start(MatchMode.DUO, Player.SOUTH)
            GameLaunch.FirstGame -> Match.start(MatchMode.QUICK, Player.SOUTH, level = FIRST_GAME_LEVEL)
            GameLaunch.Resume -> deps.resume() ?: Match.start(MatchMode.DUO, Player.SOUTH)
            GameLaunch.Online -> requireNotNull(online).startMatch()
        }

    private fun restartLaunch(): GameLaunch =
        when (match.mode) {
            MatchMode.CAMPAIGN -> GameLaunch.Campaign(requireNotNull(match.masterId))
            MatchMode.QUICK -> GameLaunch.Quick(match.level, match.starter)
            MatchMode.DUO -> GameLaunch.Duo
            MatchMode.ONLINE -> GameLaunch.Online
        }

    private fun capped(p: AiProfile): AiProfile {
        val cap = deps.config.aiCap
        return if (cap > 0) p.copy(depth = minOf(p.depth, cap), timeMs = 0, blunder = maxOf(p.blunder, 0.5)) else p
    }

    private fun sidesFor(m: Match): List<Side> {
        val me = Side(PlayerLabel.Me, null, GOLD, null)
        return when (m.mode) {
            MatchMode.DUO -> listOf(Side(PlayerLabel.DuoSouth, null, GOLD, null), Side(PlayerLabel.DuoNorth, null, INDIGO, null))
            MatchMode.CAMPAIGN -> {
                val master = Masters.byId(m.masterId) ?: Masters.ALL.first()
                listOf(me, Side(PlayerLabel.Master(master.name, master.title), master.portrait, master.accent, capped(master.profile)))
            }
            MatchMode.QUICK -> {
                val l = AiLevels.level(m.level)
                listOf(me, Side(PlayerLabel.Level(l.name, l.id, AiLevels.ALL.size), null, TERRACOTTA, capped(l.profile)))
            }
            MatchMode.ONLINE -> listOf(me, requireNotNull(online).opponent())
        }
    }

    private fun initialState(): GameUiState =
        GameUiState(
            mode = match.mode,
            players = sides.map { PlayerUiState(it.label, it.portrait, it.accent, it.isLocalHuman, false, PlayerStatus.WAITING) },
            board =
                BoardUiState(
                    match.state,
                    previewEnabled =
                        deps
                            .observeProgress()
                            .value.settings.preview,
                ),
            canResign = match.mode != MatchMode.DUO,
            fast = deps.config.fast,
            online = online?.let { it.ui(it.room.state.value) },
        )

    private fun timing(): Timing =
        if (deps.config.fast) {
            Timing.INSTANT
        } else {
            when (
                deps
                    .observeProgress()
                    .value.settings.speed
            ) {
                AnimSpeed.CALM -> Timing.CALM
                AnimSpeed.NORMAL -> Timing.NORMAL
                AnimSpeed.BRISK -> Timing.BRISK
            }
        }

    /** Recalcule tout ce qui dépend du tour : cartes des joueurs, cases jouables, boutons. */
    private fun refresh(thinking: Player? = null) {
        val st = match.state
        val human = match.isHumanTurn() && !busy && online?.abandoned != true
        tip = if (coaching && human) Coach.tip(st, learned) else null
        val coachedPit = tip?.pit
        // Leçon avec un geste : une seule case éclairée, le reste éteint.
        val legal =
            when {
                !human -> emptySet()
                coachedPit != null -> setOf(coachedPit)
                else -> Awale.legalMoves(st).toSet()
            }
        val preview =
            deps
                .observeProgress()
                .value.settings.preview
        val previews = if (preview) legal.mapNotNull { pit -> Awale.preview(st, pit)?.let { pit to it } }.toMap() else emptyMap()
        _state.update { s ->
            s.copy(
                players = s.players.mapIndexed { i, p -> seat(p, i, human, thinking) },
                board =
                    s.board.copy(
                        position = st,
                        legal = legal,
                        previewEnabled = preview,
                        previews = previews,
                        hint = coachedPit ?: s.board.hint,
                        spotlight = coachedPit,
                        lastFrom = match.lastResult?.from,
                        lastLanding = match.lastResult?.path?.lastOrNull(),
                    ),
                canUndo = human && match.canUndo(),
                canHint = human && coachedPit == null && online == null,
                isBusy = busy,
                coach = if (coaching) GameCoach.line(tip, learned, human, st.scores[0]) else null,
            )
        }
    }

    /** La carte d'un joueur : à qui le tour, et ce qu'il fait (joue, réfléchit, attend). */
    private fun seat(
        p: PlayerUiState,
        i: Int,
        human: Boolean,
        thinking: Player?,
    ): PlayerUiState {
        val active = match.outcome == null && match.state.turn.index == i
        val label = p.label
        return p.copy(
            label = if (label is PlayerLabel.Friend && online != null) label.copy(presence = online.presence()) else label,
            isActive = active,
            status =
                when {
                    thinking?.index == i -> PlayerStatus.THINKING
                    active && sides[i].isLocalHuman && human -> PlayerStatus.YOUR_TURN
                    else -> PlayerStatus.WAITING
                },
        )
    }

    private fun nextTurn() {
        match.outcome?.let { return finish(it) }
        val st = match.state
        val side = sides[st.turn.index]
        if (Awale.seedsOnSide(st.pits, st.turn.other) == 0 && !fedWarned && side.isLocalHuman) {
            fedWarned = true
            showToast(ToastMessage.MustFeed, info = true)
        }
        if (side.remote) {
            refresh()
            online?.let { onRoom(it.room.state.value) }
            return
        }
        val profile = side.profile
        if (profile == null) {
            refresh()
            return
        }
        busy = true
        refresh(thinking = st.turn)
        turnJob =
            viewModelScope.launch {
                val t0 = TimeSource.Monotonic.markNow()
                val move = deps.chooseAiMove(st, profile, AI_SEED + match.plies * AI_SEED_STEP)
                val wait = if (deps.config.fast) 0L else MIN_THINK_MS - t0.elapsedNow().inWholeMilliseconds
                if (wait > 0) delay(wait)
                play(move)
            }
    }

    private fun humanMove(pit: Int) {
        // L'ami parti, la partie s'arrête là : le bandeau le dit déjà.
        if (_state.value.isPaused || online?.abandoned == true) return
        // Un coup qu'on ne peut pas jouer n'est jamais ignoré en silence : le jeu dit pourquoi.
        if (busy || !match.isHumanTurn() || !match.canPlay(pit) || pit !in _state.value.board.legal) return explainBlocked(pit)
        if (coaching) {
            learned = Coach.learned(tip, learned)
            deps.extras.markTutorialSeen()
        }
        busy = true
        // En ligne, le salon doit accepter le coup avant qu'on le joue ici.
        if (online != null && !online.room.play(pit)) {
            busy = false
            return explainBlocked(pit)
        }
        deps.feedback.pick()
        turnJob = viewModelScope.launch { play(pit) }
    }

    private suspend fun play(pit: Int) {
        busy = true
        val mover = Awale.owner(pit)
        match = match.apply(pit)
        deps.saveCurrent(match)
        val r = match.lastResult ?: return
        val id = nextId++
        val done = CompletableDeferred<Unit>()
        pendingAnimation = id to done
        _state.update {
            it.copy(
                animation = MoveAnimation(id, r, mover, timing()),
                board = it.board.copy(legal = emptySet(), previews = emptyMap(), hint = null),
            )
        }
        refresh()
        if (!deps.config.fast) done.await()
        pendingAnimation = null
        announce(r, mover)
        busy = false
        nextTurn()
    }

    /** Aucun toucher ne reste sans réponse : une case qu'on ne peut pas jouer dit pourquoi. */
    private fun explainBlocked(pit: Int) {
        if (_state.value.isPaused || match.outcome != null || pit !in 0 until Awale.PITS) return
        val st = match.state
        val message =
            when {
                busy || !match.isHumanTurn() -> ToastMessage.NotYourTurn
                Awale.owner(pit) != st.turn -> ToastMessage.NotYourPit
                st.pits[pit] == 0 -> ToastMessage.EmptyPit
                tip?.pit != null -> ToastMessage.FollowCoach
                else -> ToastMessage.MustFeed
            }
        deps.feedback.ui()
        showToast(message, info = true)
    }

    private fun announce(
        r: MoveResult,
        mover: Player,
    ) {
        val gain = r.gain
        val outcome = r.outcome
        when {
            r.sweep != null && outcome != null ->
                showToast(if (outcome.reason == EndReason.FAMINE) ToastMessage.Famine else ToastMessage.Stalled, info = true)
            r.grandSlam -> showToast(ToastMessage.GrandSlam, info = true)
            gain > 0 ->
                showToast(
                    ToastMessage.Capture(
                        if (mover == Player.SOUTH &&
                            match.mode != MatchMode.DUO
                        ) {
                            null
                        } else {
                            sides[mover.index].label
                        },
                        gain,
                    ),
                )
        }
    }

    private fun undo() {
        if (busy || !match.isHumanTurn()) return
        val back = match.undo() ?: return
        match = back
        deps.saveCurrent(match)
        fedWarned = false
        _state.update { it.copy(animation = null, board = it.board.copy(position = match.state, hint = null)) }
        nextTurn()
    }

    private fun hint() {
        if (busy || !match.isHumanTurn()) return
        match = match.withAssist()
        busy = true
        refresh()
        val st = match.state
        turnJob =
            viewModelScope.launch {
                val move = deps.hint(st)
                busy = false
                if (match.state == st) {
                    deps.saveCurrent(match)
                    _state.update { it.copy(board = it.board.copy(hint = move)) }
                }
                refresh()
            }
    }

    private fun setPaused(paused: Boolean) {
        if (_state.value.result != null) return
        _state.update { it.copy(isPaused = paused) }
    }

    private fun back() {
        when {
            _state.value.result != null -> deps.navigator.home()
            _state.value.isPaused -> setPaused(false)
            else -> setPaused(true)
        }
    }

    private fun resign() {
        if (match.outcome != null || match.mode == MatchMode.DUO) return
        online?.room?.resign()
        turnJob?.cancel()
        busy = false
        match = match.resign()
        _state.update { it.copy(isPaused = false) }
        finish(requireNotNull(match.outcome))
    }

    private fun finish(o: Outcome) {
        busy = false
        refresh()
        val summary = deps.extras.record(match)
        val won = o.winner == Player.SOUTH
        if (match.mode == MatchMode.DUO || won) {
            deps.feedback.victory()
        } else if (o.winner != null) {
            deps.feedback.defeat()
        }
        // Le rang ne compte que les victoires contre l'ordinateur.
        val againstAi = match.mode == MatchMode.CAMPAIGN || match.mode == MatchMode.QUICK
        val victories = if (won && againstAi) deps.extras.recordVictory() else null
        val progress = deps.observeProgress().value
        val owned = match.masterId?.let { progress.campaign[it]?.stars }.orEmpty()
        val result = GameResults.build(match, o, summary, sides, victories, owned)
        viewModelScope.launch {
            if (!deps.config.fast) delay(RESULT_DELAY_MS)
            _state.update { it.copy(result = result, isPaused = false) }
            if (!deps.config.fast) {
                result.stars?.forEachIndexed { i, s ->
                    if (s.earned) {
                        delay(STAR_DELAY_MS)
                        deps.feedback.star(i)
                    }
                }
            }
        }
    }

    /** Le salon a changé : présence de l'ami, son coup, son abandon, ou une autre partie. */
    private fun onRoom(s: RoomState) {
        val o = online ?: return
        _state.update { it.copy(online = o.ui(s)) }
        // Les cartes suivent la présence de l'ami (en ligne, hors ligne, parti).
        if (!busy && !detached) refresh()
        // Salon fermé (on l'a quitté) : plus rien à rejouer, surtout pas une « nouvelle » partie vide.
        if (busy || detached || s.phase != RoomPhase.PLAYING) return
        when (val cue = o.cue(s, match)) {
            OnlineCue.None -> Unit
            OnlineCue.Reload -> {
                detached = true
                deps.navigator.replace(Route.Game(GameLaunch.Online))
            }
            OnlineCue.OpponentResigned -> {
                match = match.resignedBy(Player.NORTH)
                finish(requireNotNull(match.outcome))
            }
            is OnlineCue.OpponentMove -> {
                busy = true
                turnJob = viewModelScope.launch { play(cue.pit) }
            }
        }
    }

    /** Rejouer : en ligne, c'est demander la revanche (la partie suivante part quand l'ami accepte). */
    private fun again() {
        val o = online
        if (o == null) deps.navigator.replace(Route.Game(restartLaunch())) else o.room.askRematch()
    }

    private fun next() {
        val master = Masters.byId(match.masterId) ?: return
        val result = _state.value.result ?: return
        if (result.nextIsEnding) {
            deps.navigator.replace(Route.Ending)
        } else {
            Masters.ALL.getOrNull(master.index)?.let { deps.navigator.replace(Route.MasterIntro(it.id)) }
        }
    }

    private fun showToast(
        message: ToastMessage,
        info: Boolean = false,
    ) {
        _state.update { it.copy(toast = ToastUiState(nextId++, message, info)) }
    }

    companion object {
        const val GOLD = 0xFFD4A64AL
        const val INDIGO = 0xFF2B3A67L
        const val TERRACOTTA = 0xFFC45A32L
        private const val MIN_THINK_MS = 550L
        private const val RESULT_DELAY_MS = 900L
        private const val STAR_DELAY_MS = 260L
        private const val AI_SEED = 1000L
        private const val AI_SEED_STEP = 7919L
        private const val FIRST_GAME_LEVEL = 1

        /** Tirage au sort de qui commence (partie rapide, « au hasard »). */
        fun randomStarter(random: Random = Random.Default): Player = if (random.nextBoolean()) Player.SOUTH else Player.NORTH
    }
}
