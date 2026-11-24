package app.zor.ama

import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.SavedGame

/**
 * A game of the library with its text read. [saved] is null when the file does not read: a damaged game that can only
 * be deleted (GUIA.md section 8, Mis partidas).
 */
internal class LibraryRow(val id: String, val modifiedMillis: Long, val saved: SavedGame?)

/**
 * Reads the save of the game [id] without running the BFS (that is `GameSession.resume`, when the game opens). Null if it
 * does not read: a bad text or a file that cannot be read (GUIA.md section 8: one damaged file never breaks the rest).
 */
private fun readEntry(library: GameLibrary, id: String): SavedGame? = try {
    library.load(id)?.let(SaveFormat::decode)
} catch (e: Exception) {
    null
}

/** Every game of [library], the newest first, each with its text read. */
internal fun libraryRows(library: GameLibrary): List<LibraryRow> =
    library.list().map { LibraryRow(it.id, it.modifiedMillis, readEntry(library, it.id)) }

/** The newest game that is not over (GUIA.md section 8, "Continuar"), or null. Damaged and lost games are skipped. */
internal fun latestUnfinished(library: GameLibrary): LibraryRow? {
    for (entry in library.list()) {
        val saved = readEntry(library, entry.id) ?: continue
        if (saved.status != GameStatus.FINISHED && saved.status != GameStatus.LOST) return LibraryRow(entry.id, entry.modifiedMillis, saved)
    }
    return null
}

/**
 * The newest game with this [seed] that is [player]'s own, finished or not (GUIA.md section 10, improvement 16: the game
 * of today). A game of another player (a result or a challenge that came in a file) is skipped: the player of the game
 * must be the same ([player] null matches a game with no name).
 */
internal fun findBySeed(library: GameLibrary, seed: Long, player: String? = null): LibraryRow? {
    for (entry in library.list()) {
        val saved = readEntry(library, entry.id) ?: continue
        if (saved.seed == seed && saved.player == player) return LibraryRow(entry.id, entry.modifiedMillis, saved)
    }
    return null
}

/**
 * Moves the game of version 1.3 or older (`partida.json`) to the library (GUIA.md section 8). True if it moved. Only a
 * game that opens is moved: a broken file stays where it is. Then the old file is deleted (a failed delete does not undo the move). It never throws.
 */
internal fun migrateLegacy(legacy: TextStore, library: GameLibrary, log: AppLog = NoAppLog): Boolean = try {
    val text = legacy.load()
    val id = newGameId()
    if (text != null && openSave(text, id, log = log, event = LogEvent.MIGRATE) != null) {
        library.save(id, text)
        // The game is in the library now. If the old file cannot be deleted, the next start would copy it again.
        runCatching { legacy.delete() }
        true
    } else {
        false
    }
} catch (e: Exception) {
    log.error(LogEvent.MIGRATE, e)
    false
}

/**
 * A new game with the same challenges as [saved], from challenge 1, as the game [id] (GUIA.md section 10, improvement
 * 4: "Jugar otra vez"). It uses the saved first board and challenges, not the generator, so it works even if the
 * generator has changed, and the game keeps its seed and its generator version. It runs the BFS of the restore, so
 * call it away from the main thread.
 */
internal fun playAgain(saved: SavedGame, id: String, player: String? = null): GameState {
    // The player is who plays now (GUIA.md section 10, improvement 5), not the one of the original game.
    return GameState(GameSession.resume(saved.restarted().copy(player = player)), id = id)
}
