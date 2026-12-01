package dev.kevin.kevawale.presentation

import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.model.AnimSpeed
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.SavedMatch
import dev.kevin.kevawale.domain.model.Tally
import dev.kevin.kevawale.domain.usecase.MarkEndingSeenUseCase
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.domain.usecase.ResetProgressUseCase
import dev.kevin.kevawale.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevawale.presentation.campaign.CampaignEvent
import dev.kevin.kevawale.presentation.campaign.CampaignViewModel
import dev.kevin.kevawale.presentation.campaign.MasterIntroEvent
import dev.kevin.kevawale.presentation.campaign.MasterIntroViewModel
import dev.kevin.kevawale.presentation.ending.EndingEvent
import dev.kevin.kevawale.presentation.ending.EndingViewModel
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import dev.kevin.kevawale.presentation.quick.QuickSetupEvent
import dev.kevin.kevawale.presentation.quick.QuickSetupViewModel
import dev.kevin.kevawale.presentation.quick.StarterChoice
import dev.kevin.kevawale.presentation.settings.SettingsEvent
import dev.kevin.kevawale.presentation.settings.SettingsViewModel
import dev.kevin.kevawale.presentation.title.TitleEvent
import dev.kevin.kevawale.presentation.title.TitleViewModel
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MenuViewModelsTest {
    private val saved = SavedMatch(MatchMode.DUO, null, 3, Player.SOUTH, listOf(2), false)

    @Test
    fun `le titre propose la reprise et compte les etoiles`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(
                        current = saved,
                        campaign =
                            mapOf("ngo" to MasterRecord(listOf(true, true, false), wins = 1)),
                    ),
                )
            val nav = AppNavigator()
            val vm = TitleViewModel(ObserveProgressUseCase(repo), nav, AppConfig(version = "9.9"))
            assertEquals(TitleUiStateExpect(true, 2, "9.9"), vm.state.value.let { TitleUiStateExpect(it.canResume, it.stars, it.version) })
            vm.onEvent(TitleEvent.ResumeClicked)
            assertEquals(Route.Game(GameLaunch.Resume), nav.current)
            repo.update { it.copy(current = null) }
            assertFalse(vm.state.value.canResume)
        }

    @Test
    fun `le titre ouvre chaque ecran`() =
        withMain {
            val nav = AppNavigator()
            val vm = TitleViewModel(ObserveProgressUseCase(FakeProgressRepository()), nav, AppConfig())
            val expected =
                mapOf(
                    TitleEvent.CampaignClicked to Route.Campaign,
                    TitleEvent.QuickClicked to Route.Quick,
                    TitleEvent.DuoClicked to Route.Game(GameLaunch.Duo),
                    TitleEvent.RulesClicked to Route.Rules,
                    TitleEvent.SettingsClicked to Route.Settings,
                )
            for ((event, route) in expected) {
                vm.onEvent(event)
                assertEquals(route, nav.current)
                nav.back()
            }
        }

    @Test
    fun `la route verrouille les Maitres non debloques`() =
        withMain {
            val repo = FakeProgressRepository()
            val nav = AppNavigator()
            val vm = CampaignViewModel(ObserveProgressUseCase(repo), nav)
            val s = vm.state.value
            assertEquals(Masters.ALL.size, s.masters.size)
            assertEquals(listOf(true, false), s.masters.take(2).map { it.isUnlocked })
            assertEquals(24, s.maxStars)
            vm.onEvent(CampaignEvent.MasterClicked("ekane"))
            assertEquals(Route.Title, nav.current)
            vm.onEvent(CampaignEvent.MasterClicked("ngo"))
            assertEquals(Route.MasterIntro("ngo"), nav.current)
            repo.update { it.copy(campaign = mapOf("ngo" to MasterRecord(listOf(true, false, true), wins = 1))) }
            assertTrue(
                vm.state.value.masters[1]
                    .isUnlocked,
            )
            assertEquals(2, vm.state.value.totalStars)
        }

    @Test
    fun `la fiche du Maitre lance le defi a la place de la fiche`() =
        withMain {
            val nav = AppNavigator()
            nav.open(Route.Campaign)
            nav.open(Route.MasterIntro("ngo"))
            val vm = MasterIntroViewModel("ngo", ObserveProgressUseCase(FakeProgressRepository()), nav)
            assertEquals("Mama Ngo", vm.state.value.name)
            assertEquals(3, vm.state.value.goals.size)
            vm.onEvent(MasterIntroEvent.ChallengeClicked)
            assertEquals(Route.Game(GameLaunch.Campaign("ngo")), nav.current)
            assertEquals(3, nav.entries.value.size)
            vm.onEvent(MasterIntroEvent.BackClicked)
            assertEquals(Route.Campaign, nav.current)
        }

    @Test
    fun `la partie rapide choisit le niveau et qui commence`() =
        withMain {
            val repo = FakeProgressRepository(Progress(quick = mapOf("2" to Tally(wins = 3, losses = 1))))
            val nav = AppNavigator()
            val vm = QuickSetupViewModel(ObserveProgressUseCase(repo), nav, Random(1))
            assertEquals(3, vm.state.value.selectedLevel)
            assertTrue(
                vm.state.value.levels[1]
                    .hasRecord,
            )
            vm.onEvent(QuickSetupEvent.LevelSelected(42))
            assertEquals(3, vm.state.value.selectedLevel)
            vm.onEvent(QuickSetupEvent.LevelSelected(5))
            vm.onEvent(QuickSetupEvent.StarterSelected(StarterChoice.OPPONENT))
            vm.onEvent(QuickSetupEvent.PlayClicked)
            assertEquals(Route.Game(GameLaunch.Quick(5, Player.NORTH)), nav.current)
            vm.onEvent(QuickSetupEvent.StarterSelected(StarterChoice.RANDOM))
            vm.onEvent(QuickSetupEvent.PlayClicked)
            val launch = (nav.current as Route.Game).launch as GameLaunch.Quick
            assertEquals(5, launch.level)
        }

    @Test
    fun `une nouvelle partie demande confirmation quand une partie est en cours`() =
        withMain {
            val repo = FakeProgressRepository(Progress(current = saved))
            val observe = ObserveProgressUseCase(repo)

            // Titre : le duo attend la confirmation ; « garder ma partie » ne lance rien.
            val nav = AppNavigator()
            val title = TitleViewModel(observe, nav, AppConfig())
            title.onEvent(TitleEvent.DuoClicked)
            assertEquals(Route.Title, nav.current)
            assertTrue(title.state.value.isReplaceConfirmVisible)
            title.onEvent(TitleEvent.ReplaceDismissed)
            assertFalse(title.state.value.isReplaceConfirmVisible)
            assertEquals(Route.Title, nav.current)
            title.onEvent(TitleEvent.DuoClicked)
            title.onEvent(TitleEvent.ReplaceConfirmed)
            assertEquals(Route.Game(GameLaunch.Duo), nav.current)
            assertFalse(title.state.value.isReplaceConfirmVisible)

            // Partie rapide.
            val quickNav = AppNavigator().apply { open(Route.Quick) }
            val quick = QuickSetupViewModel(observe, quickNav, Random(1))
            quick.onEvent(QuickSetupEvent.PlayClicked)
            assertEquals(Route.Quick, quickNav.current)
            assertTrue(quick.state.value.isReplaceConfirmVisible)
            quick.onEvent(QuickSetupEvent.ReplaceConfirmed)
            assertEquals(Route.Game(GameLaunch.Quick(3, Player.SOUTH)), quickNav.current)

            // Fiche du Maître.
            val masterNav = AppNavigator().apply { open(Route.MasterIntro("ngo")) }
            val master = MasterIntroViewModel("ngo", observe, masterNav)
            master.onEvent(MasterIntroEvent.ChallengeClicked)
            assertEquals(Route.MasterIntro("ngo"), masterNav.current)
            assertTrue(master.state.value.isReplaceConfirmVisible)
            master.onEvent(MasterIntroEvent.ReplaceDismissed)
            assertFalse(master.state.value.isReplaceConfirmVisible)
            master.onEvent(MasterIntroEvent.ChallengeClicked)
            master.onEvent(MasterIntroEvent.ReplaceConfirmed)
            assertEquals(Route.Game(GameLaunch.Campaign("ngo")), masterNav.current)
        }

    @Test
    fun `les reglages s'enregistrent et l'effacement demande confirmation`() =
        withMain {
            val repo = FakeProgressRepository(Progress(duo = 4))
            val nav = AppNavigator()
            nav.open(Route.Settings)
            val observe = ObserveProgressUseCase(repo)
            val vm = SettingsViewModel(observe, UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), nav)
            vm.onEvent(SettingsEvent.MusicChanged(0.25f))
            vm.onEvent(SettingsEvent.SfxChanged(2f))
            vm.onEvent(SettingsEvent.HapticsToggled)
            vm.onEvent(SettingsEvent.PreviewToggled)
            vm.onEvent(SettingsEvent.SpeedSelected(AnimSpeed.BRISK))
            val s = repo.progress.value.settings
            assertEquals(0.25, s.music)
            assertEquals(1.0, s.sfx)
            assertFalse(s.haptics)
            assertFalse(s.preview)
            assertEquals(AnimSpeed.BRISK, vm.state.value.speed)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertTrue(vm.state.value.isResetArmed)
            assertEquals(0, repo.resets)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertEquals(1, repo.resets)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `la fin est enregistree comme vue puis ramene au village`() =
        withMain {
            val repo = FakeProgressRepository()
            val nav = AppNavigator()
            nav.open(Route.Ending)
            val vm = EndingViewModel(ObserveProgressUseCase(repo), MarkEndingSeenUseCase(repo), nav)
            assertTrue(repo.progress.value.endingSeen)
            assertEquals(24, vm.state.value.maxStars)
            vm.onEvent(EndingEvent.DoneClicked)
            assertEquals(Route.Title, nav.current)
        }

    private data class TitleUiStateExpect(
        val canResume: Boolean,
        val stars: Int,
        val version: String,
    )
}
