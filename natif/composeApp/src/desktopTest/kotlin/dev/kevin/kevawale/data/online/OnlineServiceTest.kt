package dev.kevin.kevawale.data.online

import dev.kevin.kevawale.data.online.realtime.RealtimeRooms
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class OnlineServiceTest {
    @Test
    fun `sans adresse ni clé le jeu en ligne reste indisponible`() {
        assertSame(UnavailableRooms, OnlineService.rooms(projectUrl = "", anonKey = ""))
        assertSame(UnavailableRooms, OnlineService.rooms(projectUrl = "https://abc.supabase.co", anonKey = " "))
        assertFalse(OnlineService.rooms(projectUrl = "", anonKey = "").available)
    }

    @Test
    fun `avec adresse et clé les salons passent par Supabase`() {
        val rooms = OnlineService.rooms(projectUrl = "https://abc.supabase.co", anonKey = "cle-publique")
        assertIs<RealtimeRooms>(rooms)
        assertTrue(rooms.available)
    }

    @Test
    fun `le projet Supabase du jeu est renseigné`() {
        assertTrue(OnlineService.PROJECT_URL.startsWith("https://") && OnlineService.PROJECT_URL.endsWith(".supabase.co"))
        assertIs<RealtimeRooms>(OnlineService.rooms())
    }
}
