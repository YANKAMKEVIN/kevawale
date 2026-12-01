package dev.kevin.kevawale.data.repository

import dev.kevin.kevawale.data.save.EngagementFormat
import dev.kevin.kevawale.domain.model.Engagement
import dev.kevin.kevawale.domain.repository.EngagementRepository
import dev.kevin.kit.save.KeyValueStore
import dev.kevin.kit.save.VersionedSave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** Clé du suivi, à côté de la progression (`kevawale.save`), avec sa propre copie de secours. */
const val ENGAGEMENT_KEY = "kevawale.suivi"

class EngagementRepositoryImpl(
    store: KeyValueStore,
) : EngagementRepository {
    private val save = VersionedSave(store, EngagementFormat, ENGAGEMENT_KEY)
    private val state = MutableStateFlow(save.load().data)

    override val engagement: StateFlow<Engagement> = state.asStateFlow()

    override fun update(transform: (Engagement) -> Engagement): Boolean = save.write(state.updateAndGet(transform))

    override fun reset() {
        save.erase()
        state.value = Engagement()
    }
}
