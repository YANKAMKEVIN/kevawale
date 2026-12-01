package dev.kevin.kevawale.presentation.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Garde-fou avant de lancer une nouvelle partie : une seule partie est enregistrée à la fois,
 * donc en démarrer une autre efface celle en cours. Si une partie est enregistrée, le lancement
 * attend que le joueur confirme ; sinon il part tout de suite.
 */
class GameStartGuard(
    private val hasSavedGame: () -> Boolean,
    private val start: (GameLaunch) -> Unit,
) {
    private val _pending = MutableStateFlow<GameLaunch?>(null)

    /** Le lancement qui attend la confirmation du joueur, ou `null`. */
    val pending: StateFlow<GameLaunch?> = _pending.asStateFlow()

    fun request(launch: GameLaunch) {
        if (hasSavedGame()) _pending.value = launch else start(launch)
    }

    fun confirm() {
        _pending.getAndUpdate { null }?.let(start)
    }

    fun dismiss() {
        _pending.value = null
    }
}
