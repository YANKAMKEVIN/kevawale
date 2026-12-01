package dev.kevin.kevawale.presentation.game

import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.NextReward
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.result.DefeatNote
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
import dev.kevin.kevawale.presentation.FakeEngagementRepository
import dev.kevin.kevawale.presentation.FakeProgressRepository
import dev.kevin.kevawale.presentation.RecordingSounds
import dev.kevin.kevawale.presentation.board.SeedEvent
import dev.kevin.kevawale.presentation.feedback.Sounds
import dev.kevin.kevawale.presentation.feedbackFor
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import dev.kevin.kevawale.presentation.withMain
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameViewModelTest {
    private val repo = FakeProgressRepository()
    private val sounds = RecordingSounds()
    private val engagement = FakeEngagementRepository()
    private val nav = AppNavigator()

    /** Mode rapide, IA plafonnée, tout calculé sur le fil du test (aucune attente). */
    private fun vm(
        launch: GameLaunch,
        config: AppConfig = AppConfig(fast = true, aiCap = 1),
    ): GameViewModel {
        nav.open(Route.Game(launch))
        val deps =
            GameDeps(
                config = config,
                navigator = nav,
                observeProgress = ObserveProgressUseCase(repo),
                saveCurrent = SaveCurrentMatchUseCase(repo),
                resume = ResumeMatchUseCase(repo),
                chooseAiMove = ChooseAiMoveUseCase(Dispatchers.Main),
                hint = GetHintUseCase(Dispatchers.Main),
                feedback = feedbackFor(repo, sounds),
                extras = GameExtras(RecordMatchResultUseCase(repo), RecordVictoryUseCase(engagement), MarkTutorialSeenUseCase(repo)),
            )
        return GameViewModel(launch, deps)
    }

    private fun GameViewModel.playFirstLegal() {
        val pit =
            state.value.board.legal
                .minOrNull() ?: error("Aucun coup jouable")
        onEvent(GameEvent.PitTapped(pit))
    }

    @Test
    fun `une partie a deux se joue jusqu'au bout et compte au palmares`() =
        withMain {
            val vm = vm(GameLaunch.Duo)
            assertFalse(vm.state.value.canResign)
            var guard = 0
            while (vm.state.value.result == null && guard++ < 400) vm.playFirstLegal()
            val r = assertNotNull(vm.state.value.result)
            assertTrue(r.kind == ResultKind.DUO_WIN || r.kind == ResultKind.DRAW)
            // Victoire aux points (25+) : des graines peuvent rester sur le plateau.
            assertTrue(r.scores.sum() in 25..48)
            assertEquals(1L, repo.progress.value.duo)
            assertNull(repo.progress.value.current)
            vm.onEvent(GameEvent.HomeClicked)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `chaque coup est sauvegarde et l'IA repond aussitot`() =
        withMain {
            val vm = vm(GameLaunch.Quick(3, Player.SOUTH))
            assertEquals(
                PlayerStatus.YOUR_TURN,
                vm.state.value.players[0]
                    .status,
            )
            assertEquals((0..5).toSet(), vm.state.value.board.legal)
            assertEquals(6, vm.state.value.board.previews.size)
            vm.onEvent(GameEvent.PitTapped(2))
            val s = vm.state.value
            assertEquals(Player.SOUTH, s.board.position.turn)
            assertEquals(
                listOf(2),
                repo.progress.value.current
                    ?.moves
                    ?.take(1),
            )
            assertEquals(
                2,
                repo.progress.value.current
                    ?.moves
                    ?.size,
            )
            assertTrue(s.canUndo)
            assertTrue(Sounds.PICK in sounds.played)
        }

    @Test
    fun `un coup illegal ou hors tour est ignore`() =
        withMain {
            val vm = vm(GameLaunch.Quick(3, Player.NORTH))
            val before =
                repo.progress.value.current
                    ?.moves
                    ?.size ?: 0
            vm.onEvent(GameEvent.PitTapped(7))
            assertEquals(
                before,
                repo.progress.value.current
                    ?.moves
                    ?.size ?: 0,
            )
        }

    @Test
    fun `le retour arriere annule le coup du joueur et la reponse`() =
        withMain {
            val vm = vm(GameLaunch.Quick(3, Player.SOUTH))
            vm.onEvent(GameEvent.PitTapped(0))
            vm.onEvent(GameEvent.UndoClicked)
            assertEquals(Awale.initialState(Player.SOUTH), vm.state.value.board.position)
            assertFalse(vm.state.value.canUndo)
            assertNull(vm.state.value.animation)
        }

    @Test
    fun `le conseil designe un coup jouable et compte comme une aide`() =
        withMain {
            val vm = vm(GameLaunch.Campaign("ngo"))
            vm.onEvent(GameEvent.HintClicked)
            val hint = assertNotNull(vm.state.value.board.hint)
            assertTrue(hint in vm.state.value.board.legal)
            assertEquals(
                true,
                repo.progress.value.current
                    ?.usedAssist,
            )
        }

    @Test
    fun `le retour ouvre puis ferme la pause - l'abandon termine la partie`() =
        withMain {
            val vm = vm(GameLaunch.Quick(2, Player.SOUTH))
            vm.onEvent(GameEvent.BackPressed)
            assertTrue(vm.state.value.isPaused)
            vm.onEvent(GameEvent.PitTapped(0))
            assertNull(
                repo.progress.value.current
                    ?.moves
                    ?.firstOrNull(),
            )
            vm.onEvent(GameEvent.BackPressed)
            assertFalse(vm.state.value.isPaused)
            vm.onEvent(GameEvent.MenuClicked)
            vm.onEvent(GameEvent.ResignClicked)
            val r = assertNotNull(vm.state.value.result)
            assertEquals(ResultKind.DEFEAT, r.kind)
            assertEquals(EndReason.RESIGN, r.reason)
            assertEquals(DefeatNote.Resigned, r.defeat, "une défaite dit toujours ce qui s'est passé")
            assertNull(r.praise)
            assertEquals(0, engagement.engagement.value.victories)
            assertFalse(vm.state.value.isPaused)
            assertEquals(
                1,
                repo.progress.value.quick["2"]
                    ?.losses,
            )
            assertTrue(Sounds.DEFEAT in sounds.played)
        }

    @Test
    fun `la campagne montre la lecon et - en suivant les conseils - mene au Maitre suivant`() =
        withMain {
            var vm = vm(GameLaunch.Campaign("ngo"))
            assertIs<ToastMessage.Lesson>(
                vm.state.value.toast
                    ?.message,
            )
            var tries = 0
            while (true) {
                tries++
                var guard = 0
                while (vm.state.value.result == null && guard++ < 300) {
                    vm.onEvent(GameEvent.HintClicked)
                    vm.onEvent(GameEvent.PitTapped(assertNotNull(vm.state.value.board.hint)))
                }
                val r = assertNotNull(vm.state.value.result)
                if (r.kind == ResultKind.VICTORY || tries >= 3) break
                vm.onEvent(GameEvent.AgainClicked)
                val launch = (nav.current as Route.Game).launch
                vm = vm(launch)
            }
            val r = assertNotNull(vm.state.value.result)
            assertEquals(ResultKind.VICTORY, r.kind)
            assertTrue(r.hasNext)
            assertEquals(3, r.stars?.size)
            assertEquals(true, r.stars?.first()?.earned)
            assertEquals(false, r.stars?.get(2)?.earned, "« sans conseil » ne peut pas être gagnée en suivant les conseils")
            assertTrue(r.celebrate)
            assertNotNull(r.praise, "une victoire a son titre et son exploit")
            assertIs<NextReward.Star>(r.reward, "la prochaine étoile à gagner est annoncée")
            assertEquals(1, engagement.engagement.value.victories)
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.MasterIntro("ekane"), nav.current)
            assertEquals(
                1,
                repo.progress.value.campaign["ngo"]
                    ?.wins,
            )
        }

    @Test
    fun `une partie enregistree reprend la ou elle en etait`() =
        withMain {
            val m = Match.start(MatchMode.QUICK, Player.SOUTH, level = 2).apply(1).apply(8)
            repo.update { Progress(current = m.toSaved()) }
            val vm = vm(GameLaunch.Resume)
            assertEquals(m.state, vm.state.value.board.position)
            assertEquals(MatchMode.QUICK, vm.state.value.mode)
        }

    @Test
    fun `les effets du plateau jouent les sons des graines`() =
        withMain {
            val vm = vm(GameLaunch.Duo)
            vm.onEvent(GameEvent.BoardEffect(SeedEvent.Drop(3, 0, 4)))
            vm.onEvent(GameEvent.BoardEffect(SeedEvent.Captured(8, 3, 1)))
            vm.onEvent(GameEvent.BoardEffect(SeedEvent.Stored(Player.SOUTH)))
            assertEquals(listOf(Sounds.drop(0), Sounds.capture(1, true), Sounds.STORE), sounds.played.takeLast(3))
        }

    @Test
    fun `hors mode rapide - l'IA attend la fin de l'animation du joueur`() =
        withMain {
            val vm = vm(GameLaunch.Duo, AppConfig())
            vm.onEvent(GameEvent.PitTapped(0))
            val a = assertNotNull(vm.state.value.animation)
            assertTrue(vm.state.value.isBusy)
            assertTrue(
                vm.state.value.board.legal
                    .isEmpty(),
            )
            vm.onEvent(GameEvent.AnimationFinished(a.id))
            assertFalse(vm.state.value.isBusy)
            assertEquals(Player.NORTH, vm.state.value.board.position.turn)
            assertEquals(
                PlayerStatus.YOUR_TURN,
                vm.state.value.players[1]
                    .status,
            )
        }

    @Test
    fun `la premiere partie apprend une regle a la fois - une seule case eclairee`() =
        withMain {
            val vm = vm(GameLaunch.FirstGame)
            val coach = assertNotNull(vm.state.value.coach)
            assertEquals(CoachLine.SOW, coach.line)
            val lit = assertNotNull(coach.pit)
            assertEquals(setOf(lit), vm.state.value.board.legal, "seule la case de la leçon se joue")
            assertEquals(lit, vm.state.value.board.spotlight)
            assertFalse(vm.state.value.canHint)
            assertFalse(repo.progress.value.tutorialSeen)

            // Une autre de ses cases : rien n'est joué, le jeu renvoie vers la case éclairée.
            val other = (0..5).first { it != lit }
            vm.onEvent(GameEvent.BlockedPitTapped(other))
            assertEquals(
                ToastMessage.FollowCoach,
                vm.state.value.toast
                    ?.message,
            )
            assertEquals(
                0,
                repo.progress.value.current
                    ?.moves
                    ?.size,
            )

            vm.onEvent(GameEvent.PitTapped(lit))
            assertTrue(repo.progress.value.tutorialSeen, "la première partie n'est proposée d'office qu'une fois")
            val next = assertNotNull(vm.state.value.coach)
            assertTrue(next.line == CoachLine.CAPTURE || next.line == CoachLine.GOAL, "leçon suivante : ${next.line}")

            // Jusqu'au bout : les leçons s'épuisent, le bandeau suit alors le grenier, et la partie se termine.
            var guard = 0
            val seen = mutableSetOf(CoachLine.SOW)
            while (vm.state.value.result == null && guard++ < 400) {
                vm.state.value.coach
                    ?.let { seen += it.line }
                vm.playFirstLegal()
            }
            assertNotNull(vm.state.value.result)
            assertTrue(CoachLine.GOAL in seen && CoachLine.PROGRESS in seen, "lignes vues : $seen")
            assertEquals(
                1,
                repo.progress.value.quick["1"]
                    ?.let { it.wins + it.losses + it.draws },
                "adversaire le plus facile",
            )
        }

    @Test
    fun `aucun toucher ne reste sans reponse - une case injouable dit pourquoi`() =
        withMain {
            val vm = vm(GameLaunch.Duo)
            vm.onEvent(GameEvent.BlockedPitTapped(7))
            assertEquals(
                ToastMessage.NotYourPit,
                vm.state.value.toast
                    ?.message,
            )
            vm.onEvent(GameEvent.PitTapped(0))
            vm.onEvent(GameEvent.PitTapped(6))
            // La case 0 vient d'être semée : elle est vide.
            assertEquals(0, vm.state.value.board.position.pits[0])
            vm.onEvent(GameEvent.PitTapped(0))
            assertEquals(
                ToastMessage.EmptyPit,
                vm.state.value.toast
                    ?.message,
            )
            assertEquals(
                2,
                repo.progress.value.current
                    ?.moves
                    ?.size,
            )

            // Pendant l'animation de son propre coup : ce n'est pas encore son tour.
            val slow = vm(GameLaunch.Duo, AppConfig())
            slow.onEvent(GameEvent.PitTapped(0))
            slow.onEvent(GameEvent.BlockedPitTapped(3))
            assertEquals(
                ToastMessage.NotYourTurn,
                slow.state.value.toast
                    ?.message,
            )
        }
}
