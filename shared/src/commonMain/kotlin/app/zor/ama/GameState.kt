package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zor.ama.core.Board
import app.zor.ama.core.Challenge
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.Square

/**
 * Makes a [GameSession] observable by Compose and holds the selection of the piece. It has no game rules: legality,
 * counter, undo and "solved" come from [GameSession]. Every change bumps [version], so each getter that reads it
 * makes the screen draw again.
 */
class GameState(private val session: GameSession) {
    private var version by mutableIntStateOf(0)

    /** Selected piece and its destinations. Always cleared when the board changes or the challenge is solved. */
    var selected by mutableStateOf<Square?>(null)
        private set
    var targets by mutableStateOf(emptySet<Square>())
        private set

    val seed: Long get() = session.game.seed
    val pieceColor get() = session.game.color

    val challenge: Challenge
        get() { version; return session.challenge }
    val board: Board
        get() { version; return session.board }
    val status: GameStatus
        get() { version; return session.status }
    val moveCounter: Int
        get() { version; return session.moveCounter }
    val canUndo: Boolean
        get() { version; return session.canUndo }

    /** The challenge is solved (waiting for "Siguiente", or the last one). The board is locked. */
    val solved: Boolean get() = status != GameStatus.PLAYING

    /** A tap on a square of the Juego board (GUIA.md section 6). */
    fun onTap(square: Square) {
        val result = tap(selected, square, board) { session.legalMoves(it) }
        when (result) {
            is TapResult.Select -> { selected = result.square; targets = result.targets }
            is TapResult.Move -> {
                session.play(result.from, result.to)
                changed()
            }
            TapResult.Deselect -> clearSelection()
            TapResult.Ignore -> Unit
        }
    }

    fun undo() {
        if (session.undo()) changed()
    }

    private fun changed() {
        version++
        clearSelection()
    }

    private fun clearSelection() {
        selected = null
        targets = emptySet()
    }
}
