package dev.kevin.kevawale.presentation.online

import dev.kevin.kevawale.data.online.InMemoryRooms
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.presentation.FakeProgressRepository
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import dev.kevin.kevawale.presentation.twoPlayersViewModel
import dev.kevin.kevawale.presentation.withMain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TwoPlayersViewModelTest {
    private val rooms = InMemoryRooms()

    private fun room() = OnlineRoom(rooms, CoroutineScope(Dispatchers.Main))

    private fun nav() = AppNavigator().apply { open(Route.TwoPlayers) }

    @Test
    fun `creer un salon montre un code - l'ami le rejoint et les deux passent a la partie`() =
        withMain {
            val hostNav = nav()
            val hostRepo = FakeProgressRepository()
            val host = twoPlayersViewModel(hostRepo, hostNav, room())
            host.onEvent(TwoPlayersEvent.NameChanged("Kévin"))
            host.onEvent(TwoPlayersEvent.CreateClicked)
            val shown = host.state.value
            assertEquals(LobbyStep.HOSTING, shown.step)
            assertEquals(LobbyStatus.WAITING_FRIEND, shown.status)
            val code = assertNotNull(shown.roomCode)
            assertEquals(' ', code[3], "code espacé pour être lu : $code")
            assertEquals("Kévin", hostRepo.progress.value.playerName)

            val guestNav = nav()
            val guest = twoPlayersViewModel(FakeProgressRepository(), guestNav, room())
            guest.onEvent(TwoPlayersEvent.JoinClicked)
            assertEquals(LobbyStep.JOINING, guest.state.value.step)
            guest.onEvent(TwoPlayersEvent.CodeChanged(code.lowercase()))
            assertTrue(guest.state.value.canJoin)
            guest.onEvent(TwoPlayersEvent.JoinConfirmed)

            assertEquals(Route.Game(GameLaunch.Online), hostNav.current)
            assertEquals(Route.Game(GameLaunch.Online), guestNav.current)
        }

    @Test
    fun `la saisie du code ne garde que des caracteres possibles`() =
        withMain {
            val vm = twoPlayersViewModel(FakeProgressRepository(), nav(), room())
            vm.onEvent(TwoPlayersEvent.JoinClicked)
            vm.onEvent(TwoPlayersEvent.CodeChanged("kq7-4"))
            assertEquals("KQ74", vm.state.value.codeInput)
            assertFalse(vm.state.value.canJoin)
            vm.onEvent(TwoPlayersEvent.CodeChanged("kq7 4m"))
            assertTrue(vm.state.value.canJoin)
            vm.onEvent(TwoPlayersEvent.CodeChanged("KQ7 4MZZZZZ"))
            assertFalse(vm.state.value.canJoin)
        }

    @Test
    fun `annuler ferme le salon - retour revient au choix puis quitte l'ecran`() =
        withMain {
            val nav = nav()
            val room = room()
            val vm = twoPlayersViewModel(FakeProgressRepository(), nav, room)
            vm.onEvent(TwoPlayersEvent.CreateClicked)
            val code = room.state.value.code!!
            assertEquals(1, rooms.occupants(code))
            vm.onEvent(TwoPlayersEvent.BackClicked)
            assertEquals(LobbyStep.CHOOSE, vm.state.value.step)
            assertEquals(0, rooms.occupants(code))
            assertNull(vm.state.value.roomCode)
            vm.onEvent(TwoPlayersEvent.BackClicked)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `sans service en ligne - seuls les salons sont indisponibles`() =
        withMain {
            val nav = nav()
            val vm = twoPlayersViewModel(FakeProgressRepository(Progress(playerName = "Awa")), nav)
            assertFalse(vm.state.value.onlineAvailable)
            assertEquals("Awa", vm.state.value.name)
            vm.onEvent(TwoPlayersEvent.CreateClicked)
            vm.onEvent(TwoPlayersEvent.JoinClicked)
            assertEquals(LobbyStep.CHOOSE, vm.state.value.step)
            vm.onEvent(TwoPlayersEvent.LocalClicked)
            assertEquals(Route.Game(GameLaunch.Duo), nav.current)
        }

    @Test
    fun `un nom vide part sous un nom par defaut`() =
        withMain {
            val room = room()
            val vm = twoPlayersViewModel(FakeProgressRepository(), nav(), room)
            vm.onEvent(TwoPlayersEvent.CreateClicked)
            val guest = room()
            guest.join(room.state.value.code!!, "Awa")
            assertEquals(TwoPlayersViewModel.DEFAULT_NAME, guest.state.value.opponentName)
        }

    @Test
    fun `le nom tape est garde meme si on repart sans ouvrir de salon`() =
        withMain {
            val repo = FakeProgressRepository()
            val vm = twoPlayersViewModel(repo, nav(), room())
            vm.onEvent(TwoPlayersEvent.NameChanged("Emu"))
            vm.onEvent(TwoPlayersEvent.BackClicked)
            assertEquals("Emu", repo.progress.value.playerName)
        }
}
