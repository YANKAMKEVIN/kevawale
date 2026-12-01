package dev.kevin.kevawale.domain.repository

import dev.kevin.kevawale.domain.model.Engagement
import kotlinx.coroutines.flow.StateFlow

/** Suivi du joueur (série quotidienne, coup du jour, rang), chargé au démarrage et écrit à chaque changement. */
interface EngagementRepository {
    val engagement: StateFlow<Engagement>

    /** Remplace le suivi et l'écrit durablement ; renvoie faux si l'écriture a échoué. */
    fun update(transform: (Engagement) -> Engagement): Boolean

    fun reset()
}
