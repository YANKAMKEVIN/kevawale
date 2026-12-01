package dev.kevin.kevawale.presentation.daily

import dev.kevin.kevawale.domain.engagement.DailyPuzzles
import dev.kevin.kevawale.domain.rules.Awale
import dev.kevin.kevawale.domain.usecase.AttemptDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.GetDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.GetDailyStatusUseCase
import dev.kevin.kevawale.domain.usecase.ObserveEngagementUseCase
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.FakeEngagementRepository
import dev.kevin.kevawale.presentation.FakeProgressRepository
import dev.kevin.kevawale.presentation.RecordingSounds
import dev.kevin.kevawale.presentation.TEST_DAY
import dev.kevin.kevawale.presentation.feedbackFor
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.Route
import dev.kevin.kevawale.presentation.testClock
import dev.kevin.kevawale.presentation.withMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailyViewModelTest {
    private val engagement = FakeEngagementRepository()
    private val nav = AppNavigator().apply { open(Route.Daily) }
    private val puzzle = DailyPuzzles.forDay(TEST_DAY)

    private fun vm(config: AppConfig = AppConfig(fast = true)): DailyViewModel {
        val deps =
            DailyDeps(
                GetDailyPuzzleUseCase(testClock),
                AttemptDailyPuzzleUseCase(engagement, testClock),
                ObserveEngagementUseCase(engagement),
                GetDailyStatusUseCase(testClock),
            )
        return DailyViewModel(deps, nav, feedbackFor(FakeProgressRepository(), RecordingSounds()), config)
    }

    @Test
    fun `le coup du jour montre la position du jour - a Sud de jouer`() =
        withMain {
            val s = vm().state.value
            assertEquals(13, s.number)
            assertEquals(puzzle.state, s.board.position)
            assertEquals(Awale.legalMoves(puzzle.state).toSet(), s.board.legal)
            assertEquals(DailyPhase.SEARCHING, s.phase)
            assertNull(s.board.hint, "la solution n'est pas soufflée")
            assertFalse(s.alreadyDone)
        }

    @Test
    fun `un mauvais coup n'est pas joue - le jeu dit ce qu'il prenait et laisse chercher`() =
        withMain {
            val vm = vm()
            val wrong = Awale.legalMoves(puzzle.state).first { it != puzzle.solution }
            vm.onEvent(DailyEvent.PitTapped(wrong))
            val s = vm.state.value
            assertEquals(DailyPhase.WRONG, s.phase)
            assertEquals(DailyPuzzles.judge(puzzle, wrong).gain, s.lastGain)
            assertEquals(puzzle.state, s.board.position)
            assertEquals(1, s.tries)
            assertEquals(0, s.streak)

            // Une case adverse ou vide : ce n'est pas un essai, mais le toucher reçoit une réponse.
            vm.onEvent(DailyEvent.PitTapped(7))
            assertEquals(DailyPhase.BLOCKED, vm.state.value.phase)
            assertEquals(1, vm.state.value.tries)
        }

    @Test
    fun `le bon coup se seme - prolonge la serie et annonce le prochain palier`() =
        withMain {
            val vm = vm(AppConfig())
            vm.onEvent(DailyEvent.PitTapped(puzzle.solution))
            val s = vm.state.value
            assertEquals(DailyPhase.SOLVED, s.phase)
            assertEquals(puzzle.gain, s.best)
            assertEquals(1, s.streak)
            assertEquals(3, s.nextMilestone)
            assertEquals(1, s.tries)
            assertTrue(s.board.legal.isEmpty())
            assertEquals(Awale.play(puzzle.state, puzzle.solution).state, s.board.position)
            val animation = assertNotNull(s.animation, "le coup se sème sous les yeux du joueur")
            vm.onEvent(DailyEvent.AnimationFinished(animation.id))
            assertNull(vm.state.value.animation)

            // Rejouer ne compte plus : la série ne monte qu'une fois par jour.
            vm.onEvent(DailyEvent.PitTapped(puzzle.solution))
            assertEquals(1, engagement.engagement.value.streak)
            assertEquals(1, engagement.engagement.value.puzzlesSolved)

            vm.onEvent(DailyEvent.BackClicked)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `deja trouve aujourd'hui - l'ecran montre la solution sans rien rejouer`() =
        withMain {
            vm().onEvent(DailyEvent.PitTapped(puzzle.solution))
            val again = vm().state.value
            assertTrue(again.alreadyDone)
            assertEquals(DailyPhase.SOLVED, again.phase)
            assertEquals(puzzle.solution, again.board.hint)
            assertTrue(again.board.legal.isEmpty())
            assertEquals(1, again.streak)
        }
}
