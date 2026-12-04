package dev.kevin.kevawale.presentation

import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.model.AnimSpeed
import dev.kevin.kevawale.domain.model.DailyRecord
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.Rank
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
import dev.kevin.kevawale.presentation.online.TwoPlayersEvent
import dev.kevin.kevawale.presentation.quick.QuickSetupEvent
import dev.kevin.kevawale.presentation.quick.QuickSetupViewModel
import dev.kevin.kevawale.presentation.quick.StarterChoice
import dev.kevin.kevawale.presentation.settings.SettingsEvent
import dev.kevin.kevawale.presentation.settings.SettingsViewModel
import dev.kevin.kevawale.presentation.title.DailyUiSummary
import dev.kevin.kevawale.presentation.title.PrimaryAction
import dev.kevin.kevawale.presentation.title.TitleEvent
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
            val vm = titleViewModel(repo, nav, AppConfig(version = "9.9"))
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
            val vm = titleViewModel(FakeProgressRepository(), nav)
            val expected =
                mapOf(
                    TitleEvent.CampaignClicked to Route.Campaign,
                    TitleEvent.QuickClicked to Route.Quick,
                    TitleEvent.DuoClicked to Route.TwoPlayers,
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
    fun `le gros bouton de l'accueil lance toujours la suite la plus naturelle`() =
        withMain {
            // Nouveau venu : la première partie guidée.
            val repo = FakeProgressRepository()
            val nav = AppNavigator()
            val vm = titleViewModel(repo, nav)
            assertEquals(PrimaryAction.FirstGame, vm.state.value.primary)
            vm.onEvent(TitleEvent.PlayClicked)
            assertEquals(Route.Game(GameLaunch.FirstGame), nav.current)
            nav.back()

            // Une partie en cours : la reprendre.
            repo.update { it.copy(tutorialSeen = true, current = saved) }
            assertEquals(PrimaryAction.Resume, vm.state.value.primary)
            vm.onEvent(TitleEvent.PlayClicked)
            assertEquals(Route.Game(GameLaunch.Resume), nav.current)
            nav.back()

            // Sinon : le prochain Maître à défier.
            repo.update { it.copy(current = null) }
            val first = Masters.ALL.first()
            assertEquals(PrimaryAction.Challenge(first.id, first.name), vm.state.value.primary)
            vm.onEvent(TitleEvent.PlayClicked)
            assertEquals(Route.MasterIntro(first.id), nav.current)
            nav.back()

            // Toutes les étoiles gagnées : la Route, pour rejouer où l'on veut.
            repo.update { p -> p.copy(campaign = Masters.ALL.associate { it.id to MasterRecord(listOf(true, true, true), wins = 1) }) }
            assertEquals(PrimaryAction.Campaign, vm.state.value.primary)
            vm.onEvent(TitleEvent.PlayClicked)
            assertEquals(Route.Campaign, nav.current)
        }

    @Test
    fun `l'accueil annonce le coup du jour - la serie - son prochain palier et le rang`() =
        withMain {
            val engagement = FakeEngagementRepository()
            val nav = AppNavigator()
            val vm = titleViewModel(FakeProgressRepository(), nav, engagement = engagement)
            assertEquals(DailyUiSummary(number = 13, streak = 0, doneToday = false, nextMilestone = 3), vm.state.value.daily)
            assertEquals(Rank.SEED, vm.state.value.rank)

            engagement.update {
                Engagement(streak = 3, bestStreak = 3, lastDay = TEST_DAY, daily = DailyRecord(TEST_DAY, 2, true), victories = 3)
            }
            assertEquals(DailyUiSummary(number = 13, streak = 3, doneToday = true, nextMilestone = 7), vm.state.value.daily)
            assertEquals(Rank.SOWER, vm.state.value.rank)

            // Un jour manqué : la série est perdue, et l'accueil le dit sans attendre.
            engagement.update { it.copy(lastDay = TEST_DAY - 2, daily = DailyRecord(TEST_DAY - 2, 1, true)) }
            assertEquals(0, vm.state.value.daily.streak)
            assertFalse(vm.state.value.daily.doneToday)

            vm.onEvent(TitleEvent.DailyClicked)
            assertEquals(Route.Daily, nav.current)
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

            // À deux, sur ce téléphone : le duo attend la confirmation ; « garder ma partie » ne lance rien.
            val nav = AppNavigator().apply { open(Route.TwoPlayers) }
            val two = twoPlayersViewModel(repo, nav)
            two.onEvent(TwoPlayersEvent.LocalClicked)
            assertEquals(Route.TwoPlayers, nav.current)
            assertTrue(two.state.value.isReplaceConfirmVisible)
            two.onEvent(TwoPlayersEvent.ReplaceDismissed)
            assertFalse(two.state.value.isReplaceConfirmVisible)
            assertEquals(Route.TwoPlayers, nav.current)
            two.onEvent(TwoPlayersEvent.LocalClicked)
            two.onEvent(TwoPlayersEvent.ReplaceConfirmed)
            assertEquals(Route.Game(GameLaunch.Duo), nav.current)
            assertFalse(two.state.value.isReplaceConfirmVisible)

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
            val engagement = FakeEngagementRepository(Engagement(streak = 3, victories = 5))
            val vm = SettingsViewModel(observe, UpdateSettingsUseCase(repo), ResetProgressUseCase(repo, engagement), nav)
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
            assertEquals(Engagement(), engagement.engagement.value, "la série et le rang repartent de zéro avec la progression")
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
