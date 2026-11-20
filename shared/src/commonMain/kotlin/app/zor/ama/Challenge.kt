package app.zor.ama

import app.zor.ama.core.SaveFormat
import app.zor.ama.core.SavedGame
import app.zor.ama.core.Settings

/** The notice when the player has not written a name yet (GUIA.md section 10, improvement 5). */
const val NEED_NAME_TO_CHALLENGE = "Para desafiar, escribe tu nombre en Ajustes"

/** The name of the player in the settings, cleaned, or null when there is none. It is the player of a new game. */
internal fun playerNameOf(settings: Settings): String? = Settings.cleanName(settings.playerName).takeIf { it.isNotEmpty() }

/**
 * The text to send [saved] as a challenge from [name] (GUIA.md section 10, improvement 5): the same challenges from
 * challenge 1. Null when [name] is empty: a challenge needs the name of who sends it.
 */
internal fun challengeText(saved: SavedGame, name: String): String? =
    if (Settings.cleanName(name).isEmpty()) null else SaveFormat.encode(saved.asChallenge(name))

/** "Desafío de Maica", the line that tells who sent a game as a challenge; null for any other game. */
internal fun challengeLine(from: String?): String? = from?.let { "Desafío de $it" }
