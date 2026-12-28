package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zor.ama.core.LetterPart
import app.zor.ama.core.SecretLetter
import app.zor.ama.core.SlidingPuzzle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.coroutines.CoroutineContext

/** The letter of the secret corner: still being read, read, or it cannot be opened. */
sealed interface LetterState {
    data object Loading : LetterState

    class Ready(val parts: List<LetterPart>) : LetterState

    data object Failed : LetterState
}

/** The personal video (GUIA.md section 10, improvement 37): not read yet, none, ready to play, or unable to play. */
sealed interface VideoState {
    /** Not read yet ([SecretState.checkVideo]): no button, and the video screen shows no error. */
    data object Loading : VideoState

    /** No video in personal/, or it cannot be read: the corner has no «Vídeo» button. */
    data object Absent : VideoState

    class Ready(val bytes: ByteArray) : VideoState

    data object Failed : VideoState
}

/** A photo of the secret corner: still being read, ready, or it cannot be read (then it is not shown). */
sealed interface PhotoState {
    data object Loading : PhotoState

    class Ready(val image: ImageBitmap) : PhotoState

    data object Failed : PhotoState
}

/**
 * The state of the secret corner (GUIA.md section 10, improvements 33 and 34): the photos, the letter and the puzzle.
 * Nothing of it is saved. The puzzle ([photo], [puzzle] and [moves]) survives turning the phone through [Restored].
 * The files are read away from the main thread ([background]). A file that fails only leaves an event code in the log,
 * never its name or its text (improvement 25).
 */
internal class SecretState(
    private val files: PersonalFiles,
    private val background: CoroutineContext,
    private val log: AppLog,
    initialPhoto: String? = null,
    initialPuzzle: SlidingPuzzle? = null,
    initialMoves: Int = 0,
) {
    /** The photos of the personal content, in alphabetical order; null until they are read. */
    var photos by mutableStateOf<List<String>?>(null)
        private set

    var letter by mutableStateOf<LetterState>(LetterState.Loading)
        private set

    /** The photo of the open puzzle, or null when no puzzle is open. */
    var photo by mutableStateOf(initialPuzzle?.let { initialPhoto })
        private set

    var puzzle by mutableStateOf(initialPhoto?.let { initialPuzzle })
        private set

    /** The moves of the open puzzle (a hint counts as one). */
    var moves by mutableStateOf(if (photo != null) initialMoves else 0)
        private set

    /** True from the move that solves the puzzle until the screen has celebrated it ([celebrated]). Not kept when the phone turns. */
    var justSolved by mutableStateOf(false)
        private set

    /** The personal video, read once by [checkVideo]. */
    var video by mutableStateOf<VideoState>(VideoState.Loading)
        private set

    /**
     * Reads personal/video.mp4 once, if the phone can play it ([supported]). A missing or unreadable video is
     * [VideoState.Absent]: no button and no log, as with a missing song.
     */
    suspend fun checkVideo(supported: Boolean = canPlayVideo) {
        if (video !is VideoState.Loading) return
        if (!supported) {
            video = VideoState.Absent
            return
        }
        video = withContext<VideoState>(background) {
            try {
                VideoState.Ready(files.read(PersonalPaths.VIDEO))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                VideoState.Absent
            }
        }
    }

    /** The player cannot play the video: the screen says so. The log gets the event code only (improvement 25). */
    fun videoFailed() {
        if (video !is VideoState.Ready) return
        video = VideoState.Failed
        log.error(LogEvent.READ_PERSONAL, null)
    }

    /** Reads the list of photos once. A list that cannot be read gives no photos. */
    suspend fun loadPhotos(): List<String> {
        photos?.let { return it }
        val read = withContext(background) {
            try {
                SecretLetter.photoList(files.read(PersonalPaths.PHOTOS).decodeToString())
            } catch (e: CancellationException) {
                throw e // The player left the screen: it is not a failure, so nothing goes to the log.
            } catch (e: Exception) {
                log.error(LogEvent.READ_PERSONAL, e)
                emptyList()
            }
        }
        photos = read
        return read
    }

    /** Reads the letter (GUIA.md section 10, improvement 33). A missing or empty letter cannot be opened. */
    suspend fun loadLetter() {
        if (letter is LetterState.Ready) return
        val names = loadPhotos()
        letter = withContext(background) {
            try {
                val text = files.read(PersonalPaths.LETTER).decodeToString()
                if (text.isBlank()) LetterState.Failed else LetterState.Ready(SecretLetter.parse(text, names))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.error(LogEvent.READ_PERSONAL, e)
                LetterState.Failed
            }
        }
    }

    /**
     * Reads and decodes the photo [name] away from the main thread. A photo that cannot be read is [PhotoState.Failed].
     * Any failure counts, also an error such as a photo too big for the memory: the corner never closes the app.
     */
    suspend fun loadPhoto(name: String): PhotoState = withContext(background) {
        try {
            PhotoState.Ready(files.read(PersonalPaths.photo(name)).decodeToImageBitmap())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            log.error(LogEvent.READ_PERSONAL, e)
            PhotoState.Failed
        }
    }

    /** Opens the puzzle of the photo [name], shuffled with [seed] (GUIA.md section 10, improvement 34). */
    fun startPuzzle(name: String, seed: Long) {
        photo = name
        puzzle = SlidingPuzzle.shuffled(seed)
        moves = 0
        justSolved = false
    }

    /** "Desordenar": a new shuffle of the same photo, and the counter back to 0. */
    fun shuffle(seed: Long) {
        val name = photo ?: return
        startPuzzle(name, seed)
    }

    /** A tap on [tile]. Only a tile next to the hole moves, and nothing moves once the puzzle is solved. True if it moved. */
    fun tap(tile: Int): Boolean {
        val now = puzzle ?: return false
        if (now.isSolved || !now.canMove(tile)) return false
        apply(now.move(tile))
        return true
    }

    /** "Pista": the move that brings the puzzle closest to the solution. True if it moved. */
    fun hint(): Boolean {
        val now = puzzle ?: return false
        val tile = now.hint() ?: return false
        apply(now.move(tile))
        return true
    }

    private fun apply(next: SlidingPuzzle) {
        puzzle = next
        moves++
        if (next.isSolved) justSolved = true
    }

    /** The screen has celebrated the solved puzzle. */
    fun celebrated() {
        justSolved = false
    }

    /** Leaving the puzzle forgets it: it is not saved. */
    fun closePuzzle() {
        photo = null
        puzzle = null
        moves = 0
        justSolved = false
    }

    /** Builds the table of the hints away from the main thread, so the first "Pista" does not wait (about 0.1 s on a PC). */
    suspend fun prepareHints() {
        withContext(background) { SlidingPuzzle.distanceTable() }
    }
}
