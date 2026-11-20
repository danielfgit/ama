package app.zor.ama.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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
) {
    companion object {
        /** The most characters of a name (GUIA.md section 10, improvement 17). */
        const val NAME_MAX = 20

        /** [raw] without spaces around it and cut to [NAME_MAX] characters, never in the middle of one character. */
        fun cleanName(raw: String): String = raw.trim().take(NAME_MAX).dropLastWhile { it.isHighSurrogate() }.trimEnd()
    }
}

/** The settings file as JSON. It never fails: a missing option takes its default and a broken file gives [Settings]. */
object SettingsFormat {
    // Unknown options are ignored (a newer app wrote them); the defaults are written too, so the file is readable.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(settings: Settings): String = json.encodeToString(Settings.serializer(), settings)

    fun decode(text: String): Settings = try {
        // A name in the file is cleaned like one typed in the app.
        json.decodeFromString(Settings.serializer(), text).let { it.copy(playerName = Settings.cleanName(it.playerName)) }
    } catch (e: Exception) {
        Settings()
    }
}
