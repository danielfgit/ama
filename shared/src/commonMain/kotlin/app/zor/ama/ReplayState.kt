package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.SavedGame
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * The state of the viewer of a game (GUIA.md section 10, improvement 4). Its [id] survives turning the phone and the
 * game is read again from it.
 */
internal class ReplayState(
    private val library: GameLibrary,
    private val background: CoroutineContext,
    initialId: String? = null,
) {
    var id by mutableStateOf(initialId)
        private set

    /** The game being viewed, null while it is being read. */
    var saved by mutableStateOf<SavedGame?>(null)
        private set

    fun view(gameId: String) {
        saved = null
        id = gameId
    }

    fun clear() {
        saved = null
        id = null
    }

    /**
     * Reads the game [id] and checks it with the BFS of the restore, away from the main thread. A game that does not
     * restore is not viewed. [stillViewing] tells if the player is still in the viewer when the reading ends: if not,
     * the result is dropped. False if the game cannot be viewed.
     */
    suspend fun load(stillViewing: () -> Boolean): Boolean {
        val wanted = id
        val loaded = withContext(background) {
            runCatching { wanted?.let { library.load(it) }?.let { SaveFormat.decode(it).also(SaveFormat::restore) } }.getOrNull()
        }
        if (id != wanted || !stillViewing()) return true
        saved = loaded
        return loaded != null
    }
}
