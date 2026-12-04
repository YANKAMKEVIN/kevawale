package dev.kevin.kevawale.presentation

import dev.kevin.kevawale.data.online.UnavailableRooms
import dev.kevin.kevawale.domain.engagement.DayClock
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.repository.EngagementRepository
import dev.kevin.kevawale.domain.repository.ProgressRepository
import dev.kevin.kevawale.domain.usecase.GetDailyStatusUseCase
import dev.kevin.kevawale.domain.usecase.ObserveEngagementUseCase
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.domain.usecase.SetPlayerNameUseCase
import dev.kevin.kevawale.presentation.feedback.GameFeedback
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.online.OnlineRoom
import dev.kevin.kevawale.presentation.online.TwoPlayersDeps
import dev.kevin.kevawale.presentation.online.TwoPlayersViewModel
import dev.kevin.kevawale.presentation.title.TitleDeps
import dev.kevin.kevawale.presentation.title.TitleViewModel
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

class FakeProgressRepository(
    initial: Progress = Progress(),
) : ProgressRepository {
    private val state = MutableStateFlow(initial)
    var resets = 0

    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.update(transform)
        return true
    }

    override fun reset() {
        resets++
        state.value = Progress()
    }
}

class FakeEngagementRepository(
    initial: Engagement = Engagement(),
) : EngagementRepository {
    private val state = MutableStateFlow(initial)
    var resets = 0

    override val engagement: StateFlow<Engagement> = state

    override fun update(transform: (Engagement) -> Engagement): Boolean {
        state.update(transform)
        return true
    }

    override fun reset() {
        resets++
        state.value = Engagement()
    }
}

/** Jour fixe des tests : le coup du jour n° 13. */
const val TEST_DAY = 20_800L

val testClock = DayClock { TEST_DAY }

fun titleViewModel(
    repo: ProgressRepository,
    nav: AppNavigator,
    config: AppConfig = AppConfig(),
    engagement: EngagementRepository = FakeEngagementRepository(),
): TitleViewModel =
    TitleViewModel(
        TitleDeps(ObserveProgressUseCase(repo), ObserveEngagementUseCase(engagement), GetDailyStatusUseCase(testClock)),
        nav,
        config,
    )

fun twoPlayersViewModel(
    repo: ProgressRepository,
    nav: AppNavigator,
    room: OnlineRoom = OnlineRoom(UnavailableRooms, CoroutineScope(Dispatchers.Main)),
): TwoPlayersViewModel = TwoPlayersViewModel(TwoPlayersDeps(ObserveProgressUseCase(repo), SetPlayerNameUseCase(repo), room, nav))

class RecordingSounds : SoundPlayer {
    val played = mutableListOf<String>()
    val loaded = mutableMapOf<String, ByteArray>()
    var looping: Pair<String, Float>? = null
    var suspended = false

    override suspend fun load(sounds: Map<String, ByteArray>) {
        loaded += sounds
    }

    override fun play(
        name: String,
        volume: Float,
    ) {
        played += name
    }

    override fun loop(
        name: String,
        volume: Float,
    ) {
        looping = name to volume
    }

    override fun stopLoop() {
        looping = null
    }

    override fun suspendAll(suspended: Boolean) {
        this.suspended = suspended
    }
}

class RecordingHaptics : Haptics {
    val calls = mutableListOf<String>()

    override fun tick() {
        calls += "tick"
    }

    override fun click() {
        calls += "click"
    }

    override fun thud(strength: Float) {
        calls += "thud"
    }

    override fun success() {
        calls += "success"
    }

    override fun failure() {
        calls += "failure"
    }
}

fun feedbackFor(
    repo: ProgressRepository,
    sounds: RecordingSounds = RecordingSounds(),
    haptics: RecordingHaptics = RecordingHaptics(),
): GameFeedback {
    val observe = ObserveProgressUseCase(repo)
    return GameFeedback(sounds, haptics) { observe().value.settings }
}

/** Exécute un test avec un fil principal de test (les ViewModels lancent leurs tâches sur Dispatchers.Main). */
@OptIn(ExperimentalCoroutinesApi::class)
fun withMain(block: () -> Unit) {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
        block()
    } finally {
        Dispatchers.resetMain()
    }
}
