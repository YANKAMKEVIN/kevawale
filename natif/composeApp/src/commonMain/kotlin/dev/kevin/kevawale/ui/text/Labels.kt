package dev.kevin.kevawale.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.Rank
import dev.kevin.kevawale.domain.model.StarGoal
import dev.kevin.kevawale.presentation.game.FriendPresence
import dev.kevin.kevawale.presentation.game.PlayerLabel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.goal_clean
import dev.kevin.kevawale.resources.goal_fast
import dev.kevin.kevawale.resources.goal_margin
import dev.kevin.kevawale.resources.goal_pure
import dev.kevin.kevawale.resources.goal_win
import dev.kevin.kevawale.resources.player_duo_north
import dev.kevin.kevawale.resources.player_duo_north_status
import dev.kevin.kevawale.resources.player_duo_north_status_portrait
import dev.kevin.kevawale.resources.player_duo_south
import dev.kevin.kevawale.resources.player_duo_south_status
import dev.kevin.kevawale.resources.player_duo_south_status_portrait
import dev.kevin.kevawale.resources.player_friend
import dev.kevin.kevawale.resources.player_friend_away
import dev.kevin.kevawale.resources.player_friend_left
import dev.kevin.kevawale.resources.player_friend_status
import dev.kevin.kevawale.resources.player_level_status
import dev.kevin.kevawale.resources.player_me
import dev.kevin.kevawale.resources.player_me_status
import dev.kevin.kevawale.resources.rank_elder
import dev.kevin.kevawale.resources.rank_golden
import dev.kevin.kevawale.resources.rank_harvester
import dev.kevin.kevawale.resources.rank_keeper
import dev.kevin.kevawale.resources.rank_sage
import dev.kevin.kevawale.resources.rank_seed
import dev.kevin.kevawale.resources.rank_sower
import dev.kevin.kevawale.resources.reason_famine
import dev.kevin.kevawale.resources.reason_resign
import dev.kevin.kevawale.resources.reason_stalled
import dev.kevin.kevawale.resources.store_description
import dev.kevin.kevawale.resources.store_description_me
import dev.kevin.kevawale.resources.streak_days
import dev.kevin.kevawale.resources.streak_next
import dev.kevin.kevawale.resources.streak_none
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Nom affiché d'un joueur. */
@Composable
fun playerName(label: PlayerLabel): String =
    when (label) {
        PlayerLabel.Me -> stringResource(Res.string.player_me)
        PlayerLabel.DuoSouth -> stringResource(Res.string.player_duo_south)
        PlayerLabel.DuoNorth -> stringResource(Res.string.player_duo_north)
        is PlayerLabel.Master -> label.name
        is PlayerLabel.Level -> label.name
        is PlayerLabel.Friend -> label.name.ifBlank { stringResource(Res.string.player_friend) }
    }

/**
 * Sous-titre d'un joueur (quand ce n'est pas son tour). À deux, il dit où sont ses cases :
 * rangées en paysage, colonnes en portrait (Sud à droite, Nord à gauche).
 */
@Composable
fun playerSubtitle(
    label: PlayerLabel,
    boardPortrait: Boolean = false,
): String =
    when (label) {
        PlayerLabel.Me -> stringResource(Res.string.player_me_status)
        PlayerLabel.DuoSouth ->
            stringResource(if (boardPortrait) Res.string.player_duo_south_status_portrait else Res.string.player_duo_south_status)
        PlayerLabel.DuoNorth ->
            stringResource(if (boardPortrait) Res.string.player_duo_north_status_portrait else Res.string.player_duo_north_status)
        is PlayerLabel.Master -> label.title
        is PlayerLabel.Level -> stringResource(Res.string.player_level_status, label.id, label.count)
        is PlayerLabel.Friend ->
            stringResource(
                when (label.presence) {
                    FriendPresence.ONLINE -> Res.string.player_friend_status
                    FriendPresence.AWAY -> Res.string.player_friend_away
                    FriendPresence.LEFT -> Res.string.player_friend_left
                },
            )
    }

/** Grenier d'un joueur pour le lecteur d'écran, accordé au nombre de graines. */
@Composable
fun storeDescription(
    label: PlayerLabel,
    seeds: Int,
): String =
    if (label == PlayerLabel.Me) {
        pluralStringResource(Res.plurals.store_description_me, seeds, seeds)
    } else {
        pluralStringResource(Res.plurals.store_description, seeds, playerName(label), seeds)
    }

@Composable
fun goalText(goal: StarGoal): String =
    when (goal) {
        StarGoal.Win -> stringResource(Res.string.goal_win)
        is StarGoal.Margin -> stringResource(Res.string.goal_margin, goal.min)
        StarGoal.Pure -> stringResource(Res.string.goal_pure)
        is StarGoal.Fast -> stringResource(Res.string.goal_fast, goal.maxPlies)
        is StarGoal.Clean -> stringResource(Res.string.goal_clean, goal.maxConceded)
    }

/** Raison de la fin de partie (rien pour une fin au score). */
@Composable
fun reasonText(reason: EndReason): String? =
    when (reason) {
        EndReason.FAMINE -> stringResource(Res.string.reason_famine)
        EndReason.STALLED -> stringResource(Res.string.reason_stalled)
        EndReason.RESIGN -> stringResource(Res.string.reason_resign)
        EndReason.SCORE -> null
    }

@Composable
fun rankName(rank: Rank): String =
    stringResource(
        when (rank) {
            Rank.SEED -> Res.string.rank_seed
            Rank.SOWER -> Res.string.rank_sower
            Rank.HARVESTER -> Res.string.rank_harvester
            Rank.KEEPER -> Res.string.rank_keeper
            Rank.ELDER -> Res.string.rank_elder
            Rank.SAGE -> Res.string.rank_sage
            Rank.GOLDEN -> Res.string.rank_golden
        },
    )

/** La série en une ligne : sa longueur, puis le prochain palier annoncé à l'avance. */
@Composable
fun streakLine(
    streak: Int,
    nextMilestone: Int?,
): String {
    if (streak <= 0) return stringResource(Res.string.streak_none)
    val days = pluralStringResource(Res.plurals.streak_days, streak, streak)
    return if (nextMilestone == null) days else days + " · " + stringResource(Res.string.streak_next, nextMilestone)
}
