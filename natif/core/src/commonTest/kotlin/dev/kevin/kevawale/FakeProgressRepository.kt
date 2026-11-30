package dev.kevin.kevawale

import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class FakeProgressRepository(
    initial: Progress = Progress(),
) : ProgressRepository {
    private val state = MutableStateFlow(initial)
    var writes = 0
    var failWrites = false

    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.update(transform)
        writes++
        return !failWrites
    }

    override fun reset() {
        state.value = Progress()
    }
}
