package dev.kevin.kevawale.di

import dev.kevin.kevawale.data.online.UnavailableRooms
import dev.kevin.kevawale.data.repository.EngagementRepositoryImpl
import dev.kevin.kevawale.data.repository.ProgressRepositoryImpl
import dev.kevin.kevawale.domain.engagement.DayClock
import dev.kevin.kevawale.domain.engagement.SystemDayClock
import dev.kevin.kevawale.domain.online.RoomTransport
import dev.kevin.kevawale.domain.repository.EngagementRepository
import dev.kevin.kevawale.domain.repository.ProgressRepository
import dev.kevin.kevawale.domain.usecase.AttemptDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.ChooseAiMoveUseCase
import dev.kevin.kevawale.domain.usecase.GetDailyPuzzleUseCase
import dev.kevin.kevawale.domain.usecase.GetDailyStatusUseCase
import dev.kevin.kevawale.domain.usecase.GetHintUseCase
import dev.kevin.kevawale.domain.usecase.MarkEndingSeenUseCase
import dev.kevin.kevawale.domain.usecase.MarkTutorialSeenUseCase
import dev.kevin.kevawale.domain.usecase.ObserveEngagementUseCase
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.domain.usecase.RecordMatchResultUseCase
import dev.kevin.kevawale.domain.usecase.RecordVictoryUseCase
import dev.kevin.kevawale.domain.usecase.ResetProgressUseCase
import dev.kevin.kevawale.domain.usecase.ResumeMatchUseCase
import dev.kevin.kevawale.domain.usecase.SaveCurrentMatchUseCase
import dev.kevin.kevawale.domain.usecase.SetPlayerNameUseCase
import dev.kevin.kevawale.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.AppController
import dev.kevin.kevawale.presentation.campaign.CampaignViewModel
import dev.kevin.kevawale.presentation.campaign.MasterIntroViewModel
import dev.kevin.kevawale.presentation.daily.DailyDeps
import dev.kevin.kevawale.presentation.daily.DailyViewModel
import dev.kevin.kevawale.presentation.ending.EndingViewModel
import dev.kevin.kevawale.presentation.feedback.GameFeedback
import dev.kevin.kevawale.presentation.game.GameDeps
import dev.kevin.kevawale.presentation.game.GameExtras
import dev.kevin.kevawale.presentation.game.GameViewModel
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.online.OnlineRoom
import dev.kevin.kevawale.presentation.online.TwoPlayersDeps
import dev.kevin.kevawale.presentation.online.TwoPlayersViewModel
import dev.kevin.kevawale.presentation.quick.QuickSetupViewModel
import dev.kevin.kevawale.presentation.settings.SettingsViewModel
import dev.kevin.kevawale.presentation.title.TitleDeps
import dev.kevin.kevawale.presentation.title.TitleViewModel
import dev.kevin.kit.ui.PlatformServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
    rooms: RoomTransport = UnavailableRooms,
): Module =
    module {
        single { rooms }
        single { services }
        single { services.store }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
        single<EngagementRepository> { EngagementRepositoryImpl(get()) }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { SaveCurrentMatchUseCase(get()) }
        factory { ResumeMatchUseCase(get()) }
        factory { RecordMatchResultUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { MarkEndingSeenUseCase(get()) }
        factory { ResetProgressUseCase(get(), get()) }
        single<DayClock> { SystemDayClock(get<AppConfig>().utcOffsetSeconds) }
        factory { ObserveEngagementUseCase(get()) }
        factory { GetDailyPuzzleUseCase(get()) }
        factory { GetDailyStatusUseCase(get()) }
        factory { AttemptDailyPuzzleUseCase(get(), get()) }
        factory { RecordVictoryUseCase(get()) }
        factory { MarkTutorialSeenUseCase(get()) }
        factory { ChooseAiMoveUseCase() }
        factory { GetHintUseCase() }
        factory { SetPlayerNameUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get()) }
        // Le salon vit aussi longtemps que l'appli, sur le fil principal : il passe de l'écran « À deux » à la partie.
        single { OnlineRoom(get(), CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)) }
        factory { GameExtras(get(), get(), get(), get()) }
        factory { TwoPlayersDeps(get(), get(), get(), get()) }
        viewModel { TwoPlayersViewModel(get()) }
        factory { GameDeps(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        factory { TitleDeps(get(), get(), get()) }
        viewModel { TitleViewModel(get(), get(), get()) }
        factory { DailyDeps(get(), get(), get(), get()) }
        viewModel { DailyViewModel(get(), get(), get(), get()) }
        viewModel { CampaignViewModel(get(), get()) }
        viewModel { (id: String) -> MasterIntroViewModel(id, get(), get()) }
        viewModel { QuickSetupViewModel(get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get()) }
        viewModel { EndingViewModel(get(), get(), get()) }
        viewModel { (launch: GameLaunch) -> GameViewModel(launch, get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
    rooms: RoomTransport = UnavailableRooms,
): List<Module> = listOf(platformModule(services, config, rooms), dataModule, domainModule, presentationModule)
