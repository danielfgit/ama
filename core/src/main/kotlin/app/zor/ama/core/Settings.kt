package app.zor.ama.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/**
 * The options of the player (GUIA.md section 10, improvement 25). They live in a file apart from the games, so
 * opening a game never changes them. The options that give information are off by default.
 */
@Serializable
data class Settings(
    /** Improvement 15: mark the pieces of the Juego that are already in place. */
    val markPlaced: Boolean = false,
    /** Improvement 1: show the minimum moves of the challenge being played. */
    val showMinimum: Boolean = false,
    /** Improvement 13: light colours instead of the dark ones. */
    val lightMode: Boolean = false,
    /** Improvement 9: all the sounds and the song of the presentation. On by default. */
    val sound: Boolean = true,
    /** Improvement 9: all the animations, also the sliding of the pieces. On by default. */
    val animations: Boolean = true,
    /** Improvement 19: show the moves left from the Juego to the Reto. Gives information, so off by default. */
    val showMovesLeft: Boolean = false,
    /** Improvement 17: the name that goes in the result the player shares. Empty by default, see [cleanName]. */
    val playerName: String = "",
    /** Improvement 2: how many challenges a new game has, 1 to [MAX_CHALLENGES]. Only "Nueva partida" uses it. */
    val challengeCount: Int = 7,
    /** Improvement 2: new games have a time limit. Off by default. */
    val timeLimitOn: Boolean = false,
    /** Improvement 2: the level of the time limit of new games. */
    val timeLimit: TimeLimit = TimeLimit.NORMAL,
    /** Improvement 20: the phone vibrates with every change of the board (Android only). On by default. */
    val vibration: Boolean = true,
    /** Improvement 20: the high contrast palette. Off by default. */
    val highContrast: Boolean = false,
    /** Improvement 28: the level of new games. Easy is the game of versions 1.x. */
    val difficulty: Difficulty = Difficulty.EASY,
    /** Improvement 28: "Personalizado". The challenge count and the time limit by hand replace those of the level. */
    val custom: Boolean = false,
    /** Improvement 7: pawns can come out in new games. Off by default. */
    val pawns: Boolean = false,
    /** Improvement 29: the pieces of new games on 3x3, 5 or 6. */
    val pieceCount: Int = Board.DEFAULT_PIECES,
    /** Improvement 29: the side of the board of new games, 3 or 4. */
    val boardSize: Int = BoardShape.SMALL_SIDE,
    /** Improvement 29: the holes of new 4x4 games, 0 to 2. */
    val holes: Int = 0,
    /** Improvement 30: new games cover the Reto after a few seconds. */
    val blind: Boolean = false,
    /** Improvement 31: "Pista" marks the piece first and only moves it when asked again. */
    val softHint: Boolean = false,
    /** Improvement 32: the theme of the board, chosen on the journey. */
    val boardTheme: BoardTheme = BoardTheme.BLUE,
    /** Improvement 32: "Abrir todo", every prize of the journey is open. For the author. Off by default. */
    val unlockAll: Boolean = false,
    /** Improvement 25: what the error log writes. ERROR (only failures) by default. */
    val logLevel: LogLevel = LogLevel.ERROR,
    /** Improvement 25: the most KB of each of the two log files, one of [LOG_SIZES]. */
    val logSizeKb: Int = 200,
    /** Improvement 8: the explanation in 3 steps was seen. It shows in the next game while this is false. */
    val tutorialSeen: Boolean = false,
) {
    /**
     * "Restablecer ajustes" (improvement 25): every option takes its default. The name stays: it identifies the player in
     * the challenges and in the daily challenge. The explanation seen (improvement 8) stays too: it is not an option.
     */
    fun resetKeepingName(): Settings = Settings(playerName = playerName, tutorialSeen = tutorialSeen)

    /**
     * These settings with each variant and the board theme that [journey] has not opened at their default
     * (improvement 32). A new game uses this copy; [savedFor] gives the settings to save.
     */
    fun allowedBy(journey: Journey): Settings {
        fun open(variant: Variant) = unlockAll || journey.isOpen(variant)
        return copy(
            boardTheme = if (unlockAll || journey.isOpen(boardTheme)) boardTheme else BoardTheme.BLUE,
            pieceCount = if (open(Variant.SIX_PIECES)) pieceCount else Board.DEFAULT_PIECES,
            boardSize = if (open(Variant.LARGE_BOARD)) boardSize else BoardShape.SMALL_SIDE,
            holes = if (open(Variant.HOLES)) holes else 0,
            pawns = pawns && open(Variant.PAWNS),
            blind = blind && open(Variant.BLIND),
        )
    }

    /**
     * The settings to save (improvement 32): each variant and the board theme that [journey] has not opened at their
     * default, so a prize never turns itself on when it is earned. With "Abrir todo" on, the settings keep what the author chose.
     */
    fun savedFor(journey: Journey): Settings = if (unlockAll) this else allowedBy(journey)

    /**
     * The generator config of a new game (improvements 7, 28 and 29): the level, [challengeCount] if [custom], the pawns,
     * the pieces and the board. On 4x4 the level fixes the challenges and the game has 5 pieces.
     */
    fun newGameConfig(): GeneratorConfig {
        val large = boardSize == BoardShape.LARGE_SIDE
        return GeneratorConfig.forLevel(
            difficulty,
            if (custom && !large) challengeCount.coerceIn(1, difficulty.maxChallenges) else difficulty.packChallenges,
            if (pawns) GeneratorConfig.WITH_PAWNS else GeneratorConfig.V1_PIECE_TYPES,
            if (large) Board.DEFAULT_PIECES else pieceCount,
            boardSize,
            if (large) holes else 0,
        )
    }

    /** The time limit rule of a new game (improvement 28): that of the level, or the one by hand if [custom]. */
    fun newGameTimeLimit(): TimeLimit? = if (custom) gameTimeLimit else difficulty.packTime

    /** The time limit rule of a new game: the chosen level when the option is on, else none. */
    private val gameTimeLimit: TimeLimit? get() = if (timeLimitOn) timeLimit else null

    companion object {
        /** The most challenges of a game (GUIA.md section 10, improvement 2). */
        const val MAX_CHALLENGES = GeneratorConfig.MAX_RANGES

        /** The sizes the player can choose for each log file, in KB (improvement 25). The second one is the default. */
        val LOG_SIZES = listOf(100, 200, 500, 1000)

        /** The most characters of a name (GUIA.md section 10, improvements 17 and 25: defect D6 of phase 8b). */
        const val NAME_MAX = 10

        /** The letters of a name besides A-Z: the accented vowels, ñ and ü (GUIA.md section 10, improvement 25). */
        private const val SPANISH_LETTERS = "áéíóúÁÉÍÓÚñÑüÜ"

        private fun isNameChar(c: Char): Boolean = c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in SPANISH_LETTERS

        /** Letter + combining mark (decomposed Unicode) and the letter they make: á é í ó ú ñ ü, with their capitals. */
        private val COMPOSITIONS = listOf(
            Triple('\u0301', "AEIOUaeiou", "ÁÉÍÓÚáéíóú"),
            Triple('\u0303', "Nn", "Ññ"),
            Triple('\u0308', "Uu", "Üü"),
        )

        /** [raw] with the letters of the rule that came decomposed (A + U+0301) in one character (Á). Kotlin only, no Normalizer. */
        private fun composeLetters(raw: String): String {
            var text = raw
            for ((mark, bases, composed) in COMPOSITIONS) {
                if (mark !in text) continue
                for (i in bases.indices) text = text.replace("${bases[i]}$mark", composed[i].toString())
            }
            return text
        }

        /**
         * The characters of [raw] that a name allows, with no limit of length (GUIA.md section 10, improvement 25). The text
         * field uses it to know if an edit goes over [NAME_MAX]: such an edit is refused, not cut at the end.
         */
        fun nameChars(raw: String): String = composeLetters(raw).filter(::isNameChar)

        /**
         * The characters of [raw] that a name allows, at most [NAME_MAX] (GUIA.md section 10, improvement 25). It does not
         * change the case: changing the text under a keyboard that is composing a word makes the keyboard lose the next letter.
         */
        fun filterName(raw: String): String = nameChars(raw).take(NAME_MAX)

        /**
         * [raw] as a name (GUIA.md section 10, improvement 25): only letters and digits, at most [NAME_MAX] characters, the
         * first character in capital (a digit has none). Anything else is dropped, so it is safe for a name read from a file too.
         */
        fun cleanName(raw: String): String = filterName(raw).replaceFirstChar { it.uppercaseChar() }
    }
}

/** The settings file as JSON. It never fails: a missing option takes its default and a broken file gives [Settings]. */
object SettingsFormat {
    // Unknown options are ignored (a newer app wrote them); the defaults are written too, so the file is readable.
    private val json = Json {
        ignoreUnknownKeys = true
        // A value of an option that this version does not know (for example a new time level) takes the default.
        coerceInputValues = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(settings: Settings): String = json.encodeToString(Settings.serializer(), settings)

    fun decode(text: String): Settings = try {
        // A file of version 1.6 or older has no difficulty: its own challenge count and time limit become "Personalizado".
        val hasDifficulty = json.parseToJsonElement(text).jsonObject.containsKey("difficulty")
        // A name in the file is cleaned like one typed in the app.
        json.decodeFromString(Settings.serializer(), text).let {
            it.copy(
                playerName = Settings.cleanName(it.playerName),
                challengeCount = it.challengeCount.coerceIn(1, Settings.MAX_CHALLENGES),
                pieceCount = it.pieceCount.coerceIn(Board.DEFAULT_PIECES, Board.MAX_PIECES),
                holes = it.holes.coerceIn(0, BoardShape.MAX_HOLES),
                boardSize = if (it.boardSize == BoardShape.LARGE_SIDE) BoardShape.LARGE_SIDE else BoardShape.SMALL_SIDE,
                logSizeKb = if (it.logSizeKb in Settings.LOG_SIZES) it.logSizeKb else Settings().logSizeKb,
                custom = if (hasDifficulty) it.custom else it.challengeCount != 7 || it.timeLimitOn,
            )
        }
    } catch (e: Exception) {
        Settings()
    }
}
