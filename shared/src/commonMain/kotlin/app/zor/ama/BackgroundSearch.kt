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

/**
 * "Faltan" for [game], or null with the option off or before the first search of this challenge ends. While a new
 * search runs, the last value of the same challenge stays on screen; a value of the challenge before never shows.
 */
@Composable
internal fun rememberMovesLeft(game: GameState, enabled: Boolean): Int? {
    val search = game.search
    val challenge = game.challengeNumber
    val value by produceState<Pair<Int, Int?>?>(null, search, enabled) {
        value = if (enabled) challenge to withContext(Dispatchers.Default) { search.movesLeft() } else null
    }
    return if (enabled) value?.takeIf { it.first == challenge }?.second else null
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
