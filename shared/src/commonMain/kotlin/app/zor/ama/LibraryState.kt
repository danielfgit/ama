package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * What the app knows about the library of games (GUIA.md section 8, Mis partidas): the cards of the list and the game
 * that "Continuar" opens. Reading is away from the main thread. Each screen that needs a part of it reads it again
 * when [version] changes.
 */
internal class LibraryState(
    private val library: GameLibrary,
    private val background: CoroutineContext,
    private val log: AppLog = NoAppLog,
) {
    /** Grows with every save or delete of a game, so what depends on the library is read again. */
    var version by mutableIntStateOf(0)
        private set

    /** The cards of Mis partidas, null while they are being read (GUIA.md section 10, improvement 3). */
    var cards by mutableStateOf<List<LibraryCard>?>(null)
        private set

    /** The game that "Continuar" opens: the newest that is not finished (GUIA.md section 8). */
    var continueId by mutableStateOf<String?>(null)
        private set

    fun changed() {
        version++
    }

    fun clearCards() {
        cards = null
    }

    fun delete(id: String) {
        library.delete(id)
        changed()
    }

    suspend fun refreshCards() {
        cards = withContext(background) {
            log.attempt(LogEvent.LIST_LIBRARY) { libraryCards(libraryRows(library)) } ?: emptyList()
        }
    }

    suspend fun refreshContinue() {
        continueId = withContext(background) { log.attempt(LogEvent.LIST_LIBRARY) { latestUnfinished(library)?.id } }
    }

    /** The game of version 1.3 or older moves to the library the first time (GUIA.md section 8). */
    suspend fun migrate(legacyStore: TextStore) {
        if (withContext(background) { migrateLegacy(legacyStore, library, log) }) changed()
    }
}
