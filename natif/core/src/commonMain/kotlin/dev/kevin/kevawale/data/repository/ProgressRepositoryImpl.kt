package dev.kevin.kevawale.data.repository

import dev.kevin.kevawale.data.save.ProgressFormat
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.repository.ProgressRepository
import dev.kevin.kit.save.KeyValueStore
import dev.kevin.kit.save.SaveSource
import dev.kevin.kit.save.VersionedSave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** Même clé que le jeu web : `kevawale.save` (et `kevawale.save.bak` pour la copie de secours). */
const val SAVE_KEY = "kevawale.save"

class ProgressRepositoryImpl(
    store: KeyValueStore,
) : ProgressRepository {
    private val save = VersionedSave(store, ProgressFormat, SAVE_KEY)
    private val loaded = save.load()
    private val state = MutableStateFlow(loaded.data)

    /** D'où vient la progression chargée au démarrage (principale, secours ou neuve). */
    val source: SaveSource = loaded.source

    override val progress: StateFlow<Progress> = state.asStateFlow()

    override fun update(transform: (Progress) -> Progress): Boolean {
        val next = state.updateAndGet { transform(it).let { p -> p.copy(writes = p.writes + 1) } }
        return save.write(next)
    }

    override fun reset() {
        save.erase()
        state.value = Progress()
    }
}
