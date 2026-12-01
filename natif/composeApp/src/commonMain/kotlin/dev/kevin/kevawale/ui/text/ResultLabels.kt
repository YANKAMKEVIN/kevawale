package dev.kevin.kevawale.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevawale.domain.model.NextReward
import dev.kevin.kevawale.domain.result.DefeatNote
import dev.kevin.kevawale.domain.result.Feat
import dev.kevin.kevawale.domain.result.VictoryTitle
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.defeat_big_capture
import dev.kevin.kevawale.resources.defeat_close
import dev.kevin.kevawale.resources.defeat_outpaced
import dev.kevin.kevawale.resources.defeat_resigned
import dev.kevin.kevawale.resources.feat_big_capture
import dev.kevin.kevawale.resources.feat_margin
import dev.kevin.kevawale.resources.feat_narrow
import dev.kevin.kevawale.resources.feat_plain
import dev.kevin.kevawale.resources.feat_pure
import dev.kevin.kevawale.resources.feat_shutout
import dev.kevin.kevawale.resources.feat_shutout_zero
import dev.kevin.kevawale.resources.reward_harder
import dev.kevin.kevawale.resources.reward_rank
import dev.kevin.kevawale.resources.reward_star
import dev.kevin.kevawale.resources.victory_fine_harvest
import dev.kevin.kevawale.resources.victory_flawless
import dev.kevin.kevawale.resources.victory_full_store
import dev.kevin.kevawale.resources.victory_on_the_wire
import dev.kevin.kevawale.resources.victory_photo_finish
import dev.kevin.kevawale.resources.victory_raid
import dev.kevin.kevawale.resources.victory_royal
import dev.kevin.kevawale.resources.victory_shutout
import dev.kevin.kevawale.resources.victory_sure_hand
import dev.kevin.kevawale.resources.victory_well_sown
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Le titre d'une victoire : dix mots, choisis selon la manière dont la partie a été gagnée. */
@Composable
fun victoryTitle(title: VictoryTitle): String =
    stringResource(
        when (title) {
            VictoryTitle.SHUTOUT -> Res.string.victory_shutout
            VictoryTitle.RAID -> Res.string.victory_raid
            VictoryTitle.ROYAL -> Res.string.victory_royal
            VictoryTitle.FULL_STORE -> Res.string.victory_full_store
            VictoryTitle.SURE_HAND -> Res.string.victory_sure_hand
            VictoryTitle.FLAWLESS -> Res.string.victory_flawless
            VictoryTitle.PHOTO_FINISH -> Res.string.victory_photo_finish
            VictoryTitle.ON_THE_WIRE -> Res.string.victory_on_the_wire
            VictoryTitle.FINE_HARVEST -> Res.string.victory_fine_harvest
            VictoryTitle.WELL_SOWN -> Res.string.victory_well_sown
        },
    )

/** La phrase qui nomme l'exploit de la partie. */
@Composable
fun featText(feat: Feat): String =
    when (feat) {
        is Feat.Shutout ->
            if (feat.conceded == 0) {
                stringResource(Res.string.feat_shutout_zero)
            } else {
                pluralStringResource(Res.plurals.feat_shutout, feat.conceded, feat.conceded)
            }
        is Feat.Margin -> stringResource(Res.string.feat_margin, feat.seeds)
        is Feat.BigCapture -> stringResource(Res.string.feat_big_capture, feat.seeds)
        Feat.Pure -> stringResource(Res.string.feat_pure)
        is Feat.Narrow -> pluralStringResource(Res.plurals.feat_narrow, feat.seeds, feat.seeds)
        Feat.Plain -> stringResource(Res.string.feat_plain)
    }

/** Une défaite courte et expliquée : ce qui a manqué, et quoi regarder la prochaine fois. */
@Composable
fun defeatText(note: DefeatNote): String =
    when (note) {
        is DefeatNote.Close -> pluralStringResource(Res.plurals.defeat_close, note.missing, note.missing)
        is DefeatNote.BigCapture -> stringResource(Res.string.defeat_big_capture, note.seeds)
        is DefeatNote.Outpaced -> stringResource(Res.string.defeat_outpaced, note.missing)
        DefeatNote.Resigned -> stringResource(Res.string.defeat_resigned)
    }

/** La prochaine récompense, annoncée au moment de la victoire. */
@Composable
fun rewardText(reward: NextReward): String =
    when (reward) {
        is NextReward.Star -> stringResource(Res.string.reward_star, goalText(reward.goal))
        is NextReward.RankUp -> pluralStringResource(Res.plurals.reward_rank, reward.remaining, reward.remaining, rankName(reward.rank))
        is NextReward.Harder -> stringResource(Res.string.reward_harder, reward.name)
    }
