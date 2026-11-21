package app.zor.ama.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** The save text is not valid, has an unknown version or does not match the game it claims to continue. */
class SaveException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Small JSON text for a game in progress (GUIA.md section 8).
 * Boards, moves and ranges are plain text ("Ta1 Ca2", "a1-c2", "2-3"), so the file stays short and readable.
 * A hint move has a "*" after it, an undo is "<" (GUIA.md section 6) and a restart is "!" (section 10, improvement 18).
 */
object SaveFormat {
    const val VERSION = 1
    private const val HINT = "*"
    private const val UNDO = "<"
    private const val RESTART = "!"

    // Unknown fields are ignored, so a newer optional field never breaks an older reader (GUIA.md section 8).
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class Dto(
        val formatVersion: Int,
        val generatorVersion: Int,
        val seed: Long,
        val ranges: List<String>,
        val color: String,
        val firstBoard: String,
        val targets: List<String>,
        val minMoves: List<Int>,
        val currentChallenge: Int,
        val board: String,
        val moves: List<List<String>>,
        val timesMillis: List<Long>,
    )

    fun encode(saved: SavedGame): String = json.encodeToString(
        Dto.serializer(),
        Dto(
            formatVersion = VERSION,
            generatorVersion = saved.generatorVersion,
            seed = saved.seed,
            ranges = saved.ranges.map { "${it.first}-${it.last}" },
            color = saved.color.name,
            firstBoard = saved.firstBoard.toString(),
            targets = saved.targets.map { it.toString() },
            minMoves = saved.minMoves,
            currentChallenge = saved.currentChallenge,
            board = saved.board.toString(),
            moves = saved.history.map { list -> list.map(::eventToText) },
            timesMillis = saved.timesMillis,
        ),
    )

    private fun eventToText(event: HistoryEvent): String = when (event) {
        is HistoryEvent.Play -> event.move.toString() + if (event.hint) HINT else ""
        HistoryEvent.Undo -> UNDO
        HistoryEvent.Restart -> RESTART
    }

    private fun textToEvent(text: String): HistoryEvent = when {
        text == UNDO -> HistoryEvent.Undo
        text == RESTART -> HistoryEvent.Restart
        text.endsWith(HINT) -> HistoryEvent.Play(Move.parse(text.removeSuffix(HINT)), hint = true)
        else -> HistoryEvent.Play(Move.parse(text))
    }

    /**
     * Reads a save. Every problem in the text or in the fields is a [SaveException]. It does not repeat the
     * history or check the minimums with the BFS: [restore] does that, so call both ([GameSession.resume] does).
     */
    fun decode(text: String): SavedGame {
        try {
            val element = json.parseToJsonElement(text.removePrefix("\uFEFF")) // GUIA.md section 9: ignore a UTF-8 byte order mark
            // Read the version first: a newer file may have fields this version does not know.
            val version = element.jsonObject["formatVersion"]?.jsonPrimitive?.intOrNull
            // A save of an older version must always load (GUIA.md section 8). Version 1 is the first, so only a
            // newer one is unknown. When VERSION grows, the reader of each older version goes here.
            if (version != null && version !in 1..VERSION) {
                throw SaveException("Unknown save version $version. This game reads versions 1 to $VERSION")
            }
            val dto = json.decodeFromJsonElement(Dto.serializer(), element)
            return SavedGame(
                generatorVersion = dto.generatorVersion,
                seed = dto.seed,
                ranges = dto.ranges.map { range ->
                    val parts = range.split('-')
                    require(parts.size == 2) { "Invalid range: '$range'" }
                    parts[0].toInt()..parts[1].toInt()
                },
                color = PieceColor.valueOf(dto.color),
                firstBoard = Board.parse(dto.firstBoard),
                targets = dto.targets.map { Board.parse(it) },
                minMoves = dto.minMoves,
                currentChallenge = dto.currentChallenge,
                board = Board.parse(dto.board),
                history = dto.moves.map { list -> list.map(::textToEvent) },
                timesMillis = dto.timesMillis,
            )
        } catch (e: SaveException) {
            throw e
        } catch (e: IllegalArgumentException) { // Includes SerializationException and number format errors.
            throw SaveException("The save is not valid: ${e.message}", e)
        }
    }

    /**
     * Checks the saved progress against the saved challenges and returns the game. It does not run the generator,
     * so it is fast and a game saved with an older generator still loads (GUIA.md section 8).
     * The ranges, sizes, times and boards were checked when [saved] was built. Here: the minimums are the real
     * BFS distances, no target repeats a board, every completed challenge reaches its target, and the current one
     * reaches the saved board.
     */
    fun restore(saved: SavedGame): Game {
        val challenges = saved.challenges
        val boards = listOf(saved.firstBoard) + saved.targets
        if (boards.distinct().size != boards.size) throw SaveException("A challenge repeats a board of the game")
        for (challenge in challenges) {
            val real = Solver.solve(challenge.start, challenge.target)?.moves?.size
            if (real != challenge.minMoves) {
                throw SaveException("Challenge ${challenge.number}: the minimum is ${challenge.minMoves} but the target is $real moves away")
            }
        }
        for ((index, events) in saved.history.withIndex()) {
            val challenge = challenges[index]
            val reached = try {
                replay(challenge, events)
            } catch (e: IllegalArgumentException) {
                throw SaveException("Challenge ${index + 1}: ${e.message}", e)
            }
            val expected = if (index < saved.currentChallenge - 1) challenge.target else saved.board
            if (reached != expected) throw SaveException("The moves of challenge ${index + 1} do not lead to $expected")
        }
        return saved.toGame()
    }

    /**
     * Plays every event of [events] from the start of [challenge] and returns the final board. Each move is checked
     * when it is made, also one that is undone later, and no move and no undo is made once the board is the target (GUIA.md sections 6 and 8).
     */
    private fun replay(challenge: Challenge, events: List<HistoryEvent>): Board {
        var board = challenge.start
        val previous = ArrayList<Board>()
        for (event in events) when (event) {
            is HistoryEvent.Play -> {
                require(board != challenge.target) { "Move ${event.move} after the target was reached" }
                previous += board
                board = try { board.move(event.move) } catch (e: IllegalArgumentException) {
                    throw IllegalArgumentException("Illegal move ${event.move}: ${e.message}", e)
                }
            }
            HistoryEvent.Undo -> {
                require(board != challenge.target) { "Undo after the target was reached" }
                board = previous.removeLast()
            }
            HistoryEvent.Restart -> {
                require(board != challenge.target) { "Restart after the target was reached" }
                board = challenge.start
                previous.clear()
            }
        }
        return board
    }
}
