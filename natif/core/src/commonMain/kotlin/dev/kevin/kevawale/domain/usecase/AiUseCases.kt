package dev.kevin.kevawale.domain.usecase

import dev.kevin.kevawale.domain.ai.AiLevels
import dev.kevin.kevawale.domain.ai.AiSearch
import dev.kevin.kevawale.domain.model.AiProfile
import dev.kevin.kevawale.domain.model.GameState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Coup de l'adversaire artificiel, calculé hors du fil de l'interface. */
class ChooseAiMoveUseCase(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend operator fun invoke(
        state: GameState,
        profile: AiProfile,
        seed: Long,
    ): Int = withContext(dispatcher) { AiSearch.search(state, profile, seed).move }
}

/** Conseil pour le joueur humain : le meilleur coup selon une recherche solide et rapide. */
class GetHintUseCase(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend operator fun invoke(state: GameState): Int = withContext(dispatcher) { AiSearch.search(state, AiLevels.HINT, HINT_SEED).move }

    private companion object {
        const val HINT_SEED = 7L
    }
}
