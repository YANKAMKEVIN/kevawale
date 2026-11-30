package dev.kevin.kevawale.domain.campaign

import dev.kevin.kevawale.domain.model.AiProfile
import dev.kevin.kevawale.domain.model.Master
import dev.kevin.kevawale.domain.model.Player
import dev.kevin.kevawale.domain.model.StarGoal

private fun p(
    depth: Int,
    timeMs: Int,
    noise: Double,
    blunder: Double,
    hoard: Double,
    pressure: Double,
) = AiProfile(depth, timeMs, noise, blunder, hoard, pressure)

/** La Route des Maîtres : huit Maîtres à travers le Cameroun, d'Ebolowa à Foumban. */
object Masters {
    val ALL: List<Master> =
        listOf(
            Master(
                id = "ngo",
                index = 1,
                name = "Mama Ngo",
                title = "La grand-mère du village",
                place = "Ebolowa, Sud",
                accent = 0xFFD9973F,
                portrait = "m1",
                profile = p(1, 0, 3.0, 0.5, 0.2, 0.1),
                starter = Player.SOUTH,
                intro =
                    "Assieds-toi, mon enfant. Prends les graines d’une de tes cases et sème-les une à une, case après case, " +
                        "dans le sens du jeu. Le reste viendra tout seul.",
                lesson = "Si ta dernière graine tombe chez l’adversaire et que la case compte 2 ou 3 graines, tu les prends.",
                onWin = "Ah ! Tes mains ont déjà compris ce que ta tête ignore encore. Va voir Tonton Ekané au marché.",
                onLose = "Ce n’est rien. Les graines reviennent toujours à celui qui revient.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(8), StarGoal.Pure),
            ),
            Master(
                id = "ekane",
                index = 2,
                name = "Tonton Ekané",
                title = "Le marchand de Mokolo",
                place = "Marché Mokolo, Yaoundé",
                accent = 0xFFE0603A,
                portrait = "m2",
                profile = p(2, 0, 1.5, 0.2, 0.2, 1.2),
                starter = Player.NORTH,
                intro =
                    "Ici au marché, tout se négocie, sauf mes captures ! Fais attention : quand je prends une case, " +
                        "je regarde aussi celles d’avant.",
                lesson = "Les captures se font en chaîne : après la dernière case, on remonte et on prend chaque case adverse à 2 ou 3.",
                onWin = "Tchié ! Tu m’as eu comme un client pressé. Le Capitaine Dibussi t’attend au port.",
                onLose = "Le marché est dur, petit. Reviens avec plus de monnaie dans tes cases.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(8), StarGoal.Clean(12)),
            ),
            Master(
                id = "dibussi",
                index = 3,
                name = "Capitaine Dibussi",
                title = "Le pêcheur du Wouri",
                place = "Port de pêche, Douala",
                accent = 0xFF3F8FB0,
                portrait = "m3",
                profile = p(3, 0, 1.0, 0.08, 0.9, 0.4),
                starter = Player.SOUTH,
                intro =
                    "La mer ne laisse jamais un pêcheur sans poisson, et je ne laisse jamais mon adversaire sans graines. " +
                        "C’est la loi.",
                lesson =
                    "Si l’adversaire n’a plus rien, tu dois le nourrir. Si tu ne peux pas, la partie s’arrête et chacun " +
                        "ramasse son camp.",
                onWin = "Bon vent, matelot. Descends la côte jusqu’à Kribi : Nya connaît des histoires que les graines racontent.",
                onLose = "La marée remonte toujours. Réessaie à la prochaine.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(6), StarGoal.Pure),
            ),
            Master(
                id = "nya",
                index = 4,
                name = "Nya la Conteuse",
                title = "Gardienne des chutes de la Lobé",
                place = "Plage de Kribi",
                accent = 0xFF2FA39A,
                portrait = "m4",
                profile = p(4, 0, 0.7, 0.03, 0.5, 0.7),
                starter = Player.NORTH,
                intro =
                    "On raconte qu’un roi voulut prendre toutes les graines de son rival en un seul coup. Les anciens le " +
                        "lui interdirent. Sais-tu pourquoi ?",
                lesson =
                    "Grand chelem : une capture qui viderait tout le camp adverse n’a pas lieu. On n’affame jamais " +
                        "complètement son adversaire.",
                onWin = "Ton histoire mérite d’être contée. Monte vers le Nord, Ardo Bello garde les plus vieux secrets.",
                onLose = "Chaque défaite est une histoire. Écris la suivante.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(6), StarGoal.Fast(70)),
            ),
            Master(
                id = "bello",
                index = 5,
                name = "Ardo Bello",
                title = "L’éleveur de la savane",
                place = "Sous le baobab, Garoua",
                accent = 0xFFC9A227,
                portrait = "m5",
                profile = p(5, 0, 0.4, 0.0, 1.1, 0.6),
                starter = Player.SOUTH,
                intro =
                    "Un bon éleveur ne disperse pas son troupeau. J’accumule, j’attends, et quand je frappe, je fais le " +
                        "tour du plateau.",
                lesson =
                    "Le grenier (kroo) : une case qui accumule 12 graines ou plus fait un tour complet et peut rafler " +
                        "plusieurs cases.",
                onWin = "Ton troupeau est plus grand que le mien aujourd’hui. La Reine-Mère Mafo veut te voir à la chefferie.",
                onLose = "La patience est un troupeau qui grandit. Reviens.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(5), StarGoal.Clean(16)),
            ),
            Master(
                id = "mafo",
                index = 6,
                name = "Mafo Ngassa",
                title = "Reine-Mère de la chefferie",
                place = "Chefferie des hauts plateaux, Ouest",
                accent = 0xFF7B5CC4,
                portrait = "m6",
                profile = p(7, 500, 0.2, 0.0, 0.6, 0.8),
                starter = Player.NORTH,
                intro = "À la chefferie, on mesure un joueur à sa retenue. Celui qui prend trop vite perd souvent tout.",
                lesson = "Avant de capturer, regarde ce que tu laisses derrière toi : les cases à 1 ou 2 graines sont des proies.",
                onWin = "Tu as la sagesse des notables. Le Sage Mbarga t’attend au cœur de la forêt du Dja.",
                onLose = "La retenue s’apprend. Reviens quand tes mains seront patientes.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(4), StarGoal.Pure),
            ),
            Master(
                id = "mbarga",
                index = 7,
                name = "Le Sage Mbarga",
                title = "L’ermite de la forêt du Dja",
                place = "Réserve du Dja, Est",
                accent = 0xFF3F9B55,
                portrait = "m7",
                profile = p(9, 800, 0.08, 0.0, 0.6, 0.9),
                starter = Player.SOUTH,
                intro = "Dans la forêt, chaque arbre voit loin. Moi aussi. Ton coup, je l’ai déjà joué dans ma tête il y a longtemps.",
                lesson = "Les grands joueurs comptent : combien de graines, jusqu’où elles vont, et ce que l’autre pourra répondre.",
                onWin = "La forêt s’incline. Il ne te reste qu’un adversaire : le Grand Maître du Palais.",
                onLose = "Les racines sont lentes, mais elles percent la pierre. Reviens.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(3), StarGoal.Fast(90)),
            ),
            Master(
                id = "ndam",
                index = 8,
                name = "Grand Maître Ndam",
                title = "Le Maître du Palais",
                place = "Palais royal, Foumban",
                accent = 0xFFC0392B,
                portrait = "m8",
                profile = p(20, 1300, 0.0, 0.0, 0.6, 0.9),
                starter = Player.NORTH,
                intro = "Tu as traversé le pays et battu sept maîtres. Ici, aucune graine ne tombe par hasard. Montre-moi qui tu es.",
                lesson = "Le Grand Maître ne commet pas d’erreur. Garde des graines en réserve et ne laisse jamais de proie facile.",
                onWin = "Le palais a un nouveau maître. Les graines d’or sont à toi.",
                onLose = "Aucun maître n’est né maître. Reviens t’asseoir face à moi.",
                stars = listOf(StarGoal.Win, StarGoal.Margin(2), StarGoal.Pure),
            ),
        )

    private val byId = ALL.associateBy { it.id }

    fun byId(id: String?): Master? = id?.let { byId[it] }
}
