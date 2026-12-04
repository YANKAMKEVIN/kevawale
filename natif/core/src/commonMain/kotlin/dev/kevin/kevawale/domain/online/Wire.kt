package dev.kevin.kevawale.domain.online

/** Qui a ouvert le salon (l'hôte, qui arbitre en cas de désaccord) et qui l'a rejoint. */
enum class Role(
    val code: String,
) {
    HOST("h"),
    GUEST("g"),
    ;

    val other: Role get() = if (this == HOST) GUEST else HOST

    companion object {
        fun fromCode(code: String): Role? = entries.firstOrNull { it.code == code }
    }
}

/**
 * Les messages échangés dans un salon. Les cases sont toujours écrites du point de vue de l'hôte
 * (l'hôte au Sud, cases 0 à 5) : chaque appareil les retourne ensuite pour son propre écran.
 */
sealed interface Wire {
    /** Je suis là (à l'arrivée, puis à chaque reconnexion). */
    data class Hello(
        val role: Role,
        val name: String,
    ) : Wire

    /** L'état d'une partie, envoyé par l'hôte au départ et à chaque reconnexion, ou par l'invité s'il avait un coup d'avance. */
    data class Sync(
        val game: Int,
        val hostStarts: Boolean,
        val moves: List<Int>,
        val resigned: Role?,
    ) : Wire

    /** Un coup : le demi-coup [ply] de la partie [game], case [pit] vue de l'hôte. */
    data class Move(
        val game: Int,
        val ply: Int,
        val pit: Int,
    ) : Wire

    /** Abandon de la partie [game]. */
    data class Resign(
        val game: Int,
        val role: Role,
    ) : Wire

    /** Envie de rejouer après la partie [game]. */
    data class Rematch(
        val game: Int,
        val role: Role,
    ) : Wire

    /** Départ volontaire du salon. */
    data class Bye(
        val role: Role,
    ) : Wire
}

/**
 * Format texte des messages : « kev1|type|champs ». Lisible dans un journal, sans dépendance, et
 * versionné : un appareil qui reçoit une autre version le sait tout de suite au lieu de se désynchroniser.
 */
object WireCodec {
    const val VERSION = "kev1"
    private const val SEP = '|'
    const val MAX_NAME = 24
    private const val MAX_MOVES = 400

    fun encode(w: Wire): String = (listOf(VERSION) + fields(w)).joinToString("$SEP")

    private fun fields(w: Wire): List<String> =
        when (w) {
            is Wire.Hello -> listOf("hello", w.role.code, cleanName(w.name))
            is Wire.Sync ->
                listOf(
                    "sync",
                    "${w.game}",
                    if (w.hostStarts) "1" else "0",
                    w.moves.joinToString(","),
                    w.resigned?.code ?: "-",
                )
            is Wire.Move -> listOf("move", "${w.game}", "${w.ply}", "${w.pit}")
            is Wire.Resign -> listOf("resign", "${w.game}", w.role.code)
            is Wire.Rematch -> listOf("rematch", "${w.game}", w.role.code)
            is Wire.Bye -> listOf("bye", w.role.code)
        }

    /** Résultat du décodage : le message, ou pourquoi on n'a pas pu le lire. */
    sealed interface Decoded {
        data class Ok(
            val wire: Wire,
        ) : Decoded

        /** L'autre appareil n'a pas la même version du jeu. */
        data class OtherVersion(
            val version: String,
        ) : Decoded

        data object Garbled : Decoded
    }

    fun decode(text: String): Decoded {
        val f = text.split(SEP)
        if (f.size < 2) return Decoded.Garbled
        if (f[0] != VERSION) return if (f[0].startsWith("kev")) Decoded.OtherVersion(f[0]) else Decoded.Garbled
        return parse(f.drop(1))?.let { Decoded.Ok(it) } ?: Decoded.Garbled
    }

    private fun parse(f: List<String>): Wire? =
        runCatching {
            when (f[0]) {
                "hello" -> Wire.Hello(role(f[1]), f[2].take(MAX_NAME))
                "sync" -> Wire.Sync(nat(f[1]), f[2] == "1", moves(f[3]), if (f[4] == "-") null else role(f[4]))
                "move" -> Wire.Move(nat(f[1]), nat(f[2]), pit(f[3]))
                "resign" -> Wire.Resign(nat(f[1]), role(f[2]))
                "rematch" -> Wire.Rematch(nat(f[1]), role(f[2]))
                "bye" -> Wire.Bye(role(f[1]))
                else -> null
            }
        }.getOrNull()

    private fun role(s: String): Role = requireNotNull(Role.fromCode(s))

    private fun nat(s: String): Int = s.toInt().also { require(it >= 0) }

    private fun pit(s: String): Int = s.toInt().also { require(it in 0 until PITS) }

    private fun moves(s: String): List<Int> =
        if (s.isEmpty()) {
            emptyList()
        } else {
            s
                .split(
                    ",",
                ).map(::pit)
                .also { require(it.size <= MAX_MOVES) }
        }

    /** Un nom tel qu'il peut circuler et s'afficher : sans caractères de contrôle ni séparateur, 24 caractères au plus. */
    fun cleanName(name: String): String = name.filter { it != SEP && !it.isISOControl() }.trim().take(MAX_NAME)

    private const val PITS = 12
}
