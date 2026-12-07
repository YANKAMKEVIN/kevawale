package dev.kevin.kevawale.data.online

import dev.kevin.kevawale.data.online.realtime.RealtimeRooms
import dev.kevin.kevawale.domain.online.RoomTransport
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Le service en ligne du jeu (Supabase Realtime). La clé « anon » est publique par nature :
 * elle n'ouvre que les canaux de diffusion, aucune donnée n'est stockée côté serveur.
 * Tant que l'adresse ou la clé manque, le jeu en ligne reste indisponible proprement.
 */
object OnlineService {
    const val PROJECT_URL: String = ""
    const val ANON_KEY: String = ""

    fun rooms(
        projectUrl: String = PROJECT_URL,
        anonKey: String = ANON_KEY,
    ): RoomTransport =
        if (projectUrl.isBlank() || anonKey.isBlank()) {
            UnavailableRooms
        } else {
            RealtimeRooms(
                projectUrl = projectUrl,
                anonKey = anonKey,
                socket = KtorRealtimeSocket(HttpClient { install(WebSockets) }),
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            )
        }
}
