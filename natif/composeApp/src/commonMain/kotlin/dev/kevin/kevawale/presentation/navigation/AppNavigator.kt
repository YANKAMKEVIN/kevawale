package dev.kevin.kevawale.presentation.navigation

import dev.kevin.kit.navigation.BackStack
import kotlinx.coroutines.flow.StateFlow

/**
 * Navigation du jeu, en Kotlin pur. Reprend le comportement du bouton retour de la version web :
 * en partie, le retour ouvre la pause (géré par l'écran de jeu) ; ailleurs, il revient à l'écran
 * précédent ; au titre, il laisse le système fermer l'appli.
 */
class AppNavigator {
    private var nextId = 0L
    private val stack = BackStack(entry(Route.Title))

    val entries: StateFlow<List<Entry>> = stack.stack

    val current: Route get() = stack.current.route

    val lastWasPop: Boolean get() = stack.lastWasPop

    val canGoBack: Boolean get() = stack.canPop

    fun open(route: Route) = stack.push(entry(route))

    /** Remplace l'écran courant (la partie remplace la fiche du Maître, la partie suivante remplace la précédente). */
    fun replace(route: Route) = stack.replaceTop(entry(route))

    /** Revient au titre, puis ouvre éventuellement des écrans. */
    fun home(vararg then: Route) = stack.resetTo(*then.map(::entry).toTypedArray())

    fun back(): Boolean = stack.pop()

    private fun entry(route: Route) = Entry(nextId++, route)
}
