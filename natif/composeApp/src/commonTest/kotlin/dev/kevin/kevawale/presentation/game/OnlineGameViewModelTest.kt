package dev.kevin.kevawale.presentation.game

import dev.kevin.kevawale.data.online.InMemoryRooms
import dev.kevin.kevawale.domain.match.Match
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.MatchMode
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.model.Tally
import dev.kevin.kevawale.domain.usecase.ChooseAiMoveUseCase
import dev.kevin.kevawale.domain.usecase.GetHintUseCase
import dev.kevin.kevawale.domain.usecase.MarkTutorialSeenUseCase
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.domain.usecase.RecordMatchResultUseCase
import dev.kevin.kevawale.domain.usecase.RecordVictoryUseCase
import dev.kevin.kevawale.domain.usecase.ResumeMatchUseCase
import dev.kevin.kevawale.domain.usecase.SaveCurrentMatchUseCase
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.FakeEngagementRepository
import dev.kevin.kevawale.presentation.FakeProgressRepository
import dev.kevin.kevawale.presentation.feedbackFor
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.GameLaunch
import dev.kevin.kevawale.presentation.navigation.Route
import dev.kevin.kevawale.presentation.online.OnlineRoom
import dev.kevin.kevawale.presentation.withMain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Deux téléphones dans le même test, reliés par un salon en mémoire : chacun a sa progression, sa navigation, son écran. */
class OnlineGameViewModelTest {
    private val rooms = InMemoryRooms()

    private inner class Phone(
        saved: Progress = Progress(),
    ) {
        val repo = FakeProgressRepository(saved)
        val engagement = FakeEngagementRepository()
        val nav = AppNavigator()
        val room = OnlineRoom(rooms, CoroutineScope(Dispatchers.Main), Random(11))
        var vm: GameViewModel? = null

        /** Ouvre l'écran de jeu que la navigation montre (comme le ferait l'appli). */
        fun screen(): GameViewModel {
            val launch = assertIs<Route.Game>(nav.current).launch
            val deps =
                GameDeps(
                    config = AppConfig(fast = true),
                    navigator = nav,
                    observeProgress = ObserveProgressUseCase(repo),
                    saveCurrent = SaveCurrentMatchUseCase(repo),
                    resume = ResumeMatchUseCase(repo),
                    chooseAiMove = ChooseAiMoveUseCase(Dispatchers.Main),
                    hint = GetHintUseCase(Dispatchers.Main),
                    feedback = feedbackFor(repo),
                    extras =
                        GameExtras(
                            RecordMatchResultUseCase(repo),
                            RecordVictoryUseCase(engagement),
                            MarkTutorialSeenUseCase(repo),
                            room,
                        ),
                )
            return GameViewModel(launch, deps).also { vm = it }
        }
    }

    /** L'hôte crée le salon, l'invité le rejoint, chacun ouvre l'écran de jeu. */
    private fun start(hostSaved: Progress = Progress()): Pair<Phone, Phone> {
        val host = Phone(hostSaved)
        val guest = Phone()
        host.room.create("Kévin")
        guest.room.join(host.room.state.value.code!!, "Awa")
        for (p in listOf(host, guest)) {
            p.nav.open(Route.Game(GameLaunch.Online))
            p.screen()
        }
        return host to guest
    }

    private fun Phone.state() = vm!!.state.value

    private fun Phone.myTurn() = state().board.legal.isNotEmpty()

    @Test
    fun `une partie en ligne se joue jusqu'au bout - meme plateau des deux cotes`() =
        withMain {
            val (host, guest) = start()
            val starter = if (host.myTurn()) host else guest
            assertFalse((if (starter === host) guest else host).myTurn(), "un seul des deux peut jouer")
            assertEquals(MatchMode.ONLINE, host.state().mode)
            assertEquals(PlayerLabel.Friend("Awa"), host.state().players[1].label)
            assertEquals(PlayerLabel.Friend("Kévin"), guest.state().players[1].label)
            assertFalse(host.state().canUndo || host.state().canHint, "ni retour arrière ni conseil en ligne")
            assertTrue(host.state().canResign)

            var guard = 0
            while (host.state().result == null && guard++ < 400) {
                val mover = if (host.myTurn()) host else guest
                mover.vm!!.onEvent(
                    GameEvent.PitTapped(
                        mover
                            .state()
                            .board.legal
                            .min(),
                    ),
                )
                // Les deux écrans montrent la même position, chacun depuis son bord.
                val h =
                    host
                        .state()
                        .board.position.pits
                val g =
                    guest
                        .state()
                        .board.position.pits
                assertEquals(h, h.indices.map { g[(it + 6) % 12] })
            }
            val hr = assertNotNull(host.state().result)
            val gr = assertNotNull(guest.state().result)
            assertEquals(hr.scores, gr.scores.reversed())
            val expected =
                when (hr.kind) {
                    ResultKind.VICTORY -> ResultKind.DEFEAT
                    ResultKind.DEFEAT -> ResultKind.VICTORY
                    else -> ResultKind.DRAW
                }
            assertEquals(expected, gr.kind)
            assertEquals(
                1,
                host.repo.progress.value.online
                    .let { it.wins + it.losses + it.draws },
            )
            assertEquals(0, host.engagement.engagement.value.victories, "le rang ne compte que les victoires contre l'ordinateur")
        }

    @Test
    fun `un coup hors tour est refuse et explique`() =
        withMain {
            val (host, guest) = start()
            val waiting = if (host.myTurn()) guest else host
            waiting.vm!!.onEvent(GameEvent.PitTapped(0))
            assertEquals(ToastMessage.NotYourTurn, waiting.state().toast?.message)
            assertTrue(
                host.room.state.value.moves
                    .isEmpty(),
            )
        }

    @Test
    fun `l'abandon de l'ami fait gagner - la partie seule mise de cote reste intacte`() =
        withMain {
            val saved = Match.start(MatchMode.QUICK, Player.SOUTH, level = 2).apply(1).toSaved()
            val (host, guest) = start(Progress(current = saved))
            guest.vm!!.onEvent(GameEvent.MenuClicked)
            guest.vm!!.onEvent(GameEvent.ResignClicked)
            assertEquals(ResultKind.DEFEAT, guest.state().result?.kind)
            val r = assertNotNull(host.state().result)
            assertEquals(ResultKind.VICTORY, r.kind)
            assertEquals(EndReason.RESIGN, r.reason)
            assertEquals(Tally(wins = 1), host.repo.progress.value.online)
            assertEquals(saved, host.repo.progress.value.current)
        }

    @Test
    fun `revanche - elle part quand les deux la veulent et l'autre commence`() =
        withMain {
            val (host, guest) = start()
            val hostStarted = host.myTurn()
            host.vm!!.onEvent(GameEvent.ResignClicked)
            host.vm!!.onEvent(GameEvent.AgainClicked)
            assertTrue(host.state().online!!.iWantRematch)
            assertTrue(guest.state().online!!.opponentWantsRematch)
            val before =
                listOf(host, guest).map {
                    it.nav.entries.value
                        .last()
                        .id
                }
            assertEquals(Route.Game(GameLaunch.Online), host.nav.current)
            guest.vm!!.onEvent(GameEvent.AgainClicked)
            // Chaque écran est remplacé par la nouvelle partie.
            val after =
                listOf(host, guest).map {
                    it.nav.entries.value
                        .last()
                        .id
                }
            assertTrue(before.zip(after).all { (b, a) -> a != b })
            assertEquals(Route.Game(GameLaunch.Online), guest.nav.current)
            host.screen()
            guest.screen()
            assertNull(host.state().result)
            assertEquals(!hostStarted, host.myTurn())
            assertEquals(1, host.room.state.value.game)
        }

    @Test
    fun `quitter previent l'ami - son bandeau le dit`() =
        withMain {
            val (host, guest) = start()
            guest.vm!!.onEvent(GameEvent.MenuClicked)
            guest.vm!!.onEvent(GameEvent.QuitClicked)
            assertEquals(Route.Title, guest.nav.current)
            assertEquals(1, guest.nav.entries.value.size, "le salon fermé ne rouvre pas d'écran de partie")
            val online = assertNotNull(host.state().online)
            assertTrue(online.opponentLeft)
            assertTrue(online.isInterrupted)
            // L'ami parti : sa carte le dit, et plus personne ne joue dans le vide.
            assertEquals(PlayerLabel.Friend("Awa", FriendPresence.LEFT), host.state().players[1].label)
            assertFalse(host.myTurn())
            assertTrue(host.state().players.none { it.status == PlayerStatus.YOUR_TURN })
            val before = host.state().board.position
            host.vm!!.onEvent(GameEvent.PitTapped(0))
            assertEquals(before, host.state().board.position)
        }

    @Test
    fun `la carte de l'ami suit sa presence - en ligne - hors ligne - parti`() =
        withMain {
            val (host, _) = start()
            val game = OnlineGame(host.room)
            val here = host.room.state.value
            assertEquals(FriendPresence.ONLINE, game.presence(here))
            assertEquals(FriendPresence.AWAY, game.presence(here.copy(opponentPresent = false)))
            assertEquals(FriendPresence.AWAY, game.presence(here.copy(connected = false)))
            assertEquals(FriendPresence.LEFT, game.presence(here.copy(opponentPresent = false, opponentLeft = true)))
        }

    @Test
    fun `un salon ferme ne relance pas de partie vide a l'ecran`() =
        withMain {
            val (_, guest) = start()
            val shown =
                guest.nav.entries.value
                    .last()
                    .id
            guest.room.leave()
            assertEquals(
                shown,
                guest.nav.entries.value
                    .last()
                    .id,
            )
        }
}
