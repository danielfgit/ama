package app.zor.ama

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.zor.ama.core.Board
import app.zor.ama.core.Search
import app.zor.ama.core.Solver
import app.zor.ama.core.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * The BFS of "Faltan", of the soft hint mark and of the viewer runs on Dispatchers.Default, never in the composition:
 * on 4x4 it can take 66 ms on the test phone (review 3.0 point 3 and review 3.1 point 8; the limit is 50 ms).
 */

/** The result of a search of "Faltan", with the game and the challenge it was made for. */
internal class MovesLeftValue(val game: GameState, val challenge: Int, val movesLeft: Int?)

/**
 * The value of "Faltan" to show for [game] at [challenge]: the stored one only if it was found for that very game and
 * challenge. A new game (for example "Jugar otra vez") never shows the value of the game before.
 */
internal fun shownMovesLeft(stored: MovesLeftValue?, game: GameState, challenge: Int): Int? =
    stored?.takeIf { it.game === game && it.challenge == challenge }?.movesLeft

/**
 * "Faltan" for [game], or null with the option off or before the first search of this challenge ends. While a new
 * search runs, the last value of the same game and challenge stays on screen; a value of another game or of the
 * challenge before never shows.
 */
@Composable
internal fun rememberMovesLeft(game: GameState, enabled: Boolean): Int? {
    val search = game.search
    val challenge = game.challengeNumber
    val value by produceState<MovesLeftValue?>(null, game, search, enabled) {
        value = if (enabled) MovesLeftValue(game, challenge, withContext(Dispatchers.Default) { search.movesLeft() }) else null
    }
    return if (enabled) shownMovesLeft(value, game, challenge) else null
}

/**
 * The square the soft hint marks on [game], or null. With no mark on it is null at once, so an old mark never stays
 * after a move.
 */
@Composable
internal fun rememberMarkedSquare(game: GameState): Square? {
    val search = game.search
    val value by produceState<Pair<Search, Square?>?>(null, search) {
        value = if (search.playing && search.marking) search to withContext(Dispatchers.Default) { search.markedSquare() } else null
    }
    // Only the result of this very copy of the game: a mark found for the board before the last move is not shown.
    return value?.takeIf { it.first == search }?.second
}

/** The square a soft hint marked at a step of the viewer: the first move of a shortest solution from [board]. */
@Composable
internal fun rememberReplayMark(board: Board, target: Board, softHint: Boolean): Square? {
    val value by produceState<Pair<Board, Square?>?>(null, board, target, softHint) {
        value = if (softHint) board to withContext(Dispatchers.Default) { Solver.solve(board, target)?.moves?.firstOrNull()?.from } else null
    }
    return value?.takeIf { softHint && it.first == board }?.second
}
