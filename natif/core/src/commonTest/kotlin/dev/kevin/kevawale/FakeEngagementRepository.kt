package dev.kevin.kevawale

import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.repository.EngagementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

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
