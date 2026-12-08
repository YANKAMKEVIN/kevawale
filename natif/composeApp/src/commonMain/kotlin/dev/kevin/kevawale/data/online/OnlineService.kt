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
    const val PROJECT_URL: String = "https://osqwnhpakqoxjsdlorfa.supabase.co"
    const val ANON_KEY: String =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9." +
            "eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im9zcXduaHBha3FveGpzZGxvcmZhIiwicm9sZS" +
            "I6ImFub24iLCJpYXQiOjE3OTY3Mzk4MTYsImV4cCI6MjExMjMxNTgxNn0." +
            "BV9XW5OaMy1C4piSHv5CfYfNQV-LQ5Nc4yZQL6nSWoo"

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
