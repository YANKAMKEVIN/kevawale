package dev.kevin.kevawale.domain.repository

import dev.kevin.kevawale.domain.model.Progress
import kotlinx.coroutines.flow.StateFlow

/** Progression du joueur, chargée au démarrage et écrite à chaque changement. */
interface ProgressRepository {
    val progress: StateFlow<Progress>

    /** Remplace la progression et l'écrit durablement ; renvoie faux si l'écriture a échoué. */
    fun update(transform: (Progress) -> Progress): Boolean

    /** Efface toute la progression. */
    fun reset()
}
