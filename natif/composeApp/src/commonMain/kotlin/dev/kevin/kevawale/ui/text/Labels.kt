package dev.kevin.kevawale.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevawale.domain.model.EndReason
import dev.kevin.kevawale.domain.model.StarGoal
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
import dev.kevin.kevawale.resources.player_level_status
import dev.kevin.kevawale.resources.player_me
import dev.kevin.kevawale.resources.player_me_status
import dev.kevin.kevawale.resources.reason_famine
import dev.kevin.kevawale.resources.reason_resign
import dev.kevin.kevawale.resources.reason_stalled
import dev.kevin.kevawale.resources.store_description
import dev.kevin.kevawale.resources.store_description_me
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
