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
 * A hint move has a "*" after it, an undo is "<" (GUIA.md section 6) and a restart is "!" (section 10, improvement 18) and a redo is ">" (improvement 22).
 */
object SaveFormat {
    const val VERSION = 1
    private const val HINT = "*"
    private const val UNDO = "<"
    private const val RESTART = "!"
    private const val REDO = ">"
    private const val LOOK = "?"
    private const val SOFT_HINT = "~"
    private const val LOST_BY_TIME = "lost-by-time"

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
        // Optional (GUIA.md section 8): a save of version 1.4 or older does not have them. A value that is not in the
        // lists of the guide is an error in format version 1.
        val timeLimit: String? = null,
        val outcome: String? = null,
        // Optional (GUIA.md section 8, version 2.1): the player and who sent the game as a challenge.
        val player: String? = null,
        val challengeFrom: String? = null,
        // Optional (GUIA.md section 8, version 3.0): "4x4". Without it the board is 3x3. ("board" is the Juego.)
        val size: String? = null,
        // Optional (version 3.0): the holes of a 4x4 board, for example "b2 c3".
        val holes: String? = null,
        // Optional (version 3.1): true in a blind game.
        val blind: Boolean? = null,
        // Optional (version 3.2.6): true in a game made with Personalizado.
        val custom: Boolean? = null,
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
            timeLimit = saved.timeLimit?.name,
            outcome = if (saved.lostByTime) LOST_BY_TIME else null,
            player = saved.player,
            challengeFrom = saved.challengeFrom,
            size = saved.shape.takeIf { it.side == BoardShape.LARGE_SIDE }?.toString(),
            blind = if (saved.blind) true else null,
            custom = if (saved.custom) true else null,
            holes = saved.shape.holes.sortedBy { it.index }.joinToString(" ").takeIf { it.isNotEmpty() },
        ),
    )

    private fun eventToText(event: HistoryEvent): String = when (event) {
        is HistoryEvent.Play -> event.move.toString() + if (event.hint) HINT else ""
        HistoryEvent.Undo -> UNDO
        HistoryEvent.Restart -> RESTART
        HistoryEvent.Redo -> REDO
        HistoryEvent.Look -> LOOK
        HistoryEvent.SoftHint -> SOFT_HINT
    }

    private fun textToEvent(text: String): HistoryEvent = when {
        text == UNDO -> HistoryEvent.Undo
        text == RESTART -> HistoryEvent.Restart
        text == REDO -> HistoryEvent.Redo
        text == LOOK -> HistoryEvent.Look
        text == SOFT_HINT -> HistoryEvent.SoftHint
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
            // Like a new time limit, a new size changes the game: in version 1 an unknown value is an error.
            val side = when (dto.size) {
                null -> BoardShape.SMALL_SIDE
                BoardShape.LARGE.toString() -> BoardShape.LARGE_SIDE
                else -> throw SaveException("Unknown board size '${dto.size}'")
            }
            val holes = dto.holes?.split(' ')?.map(Square::parse).orEmpty()
            require(holes.distinct().size == holes.size) { "A hole is repeated: '${dto.holes}'" }
            val shape = BoardShape.of(side, holes.toSet())
            return SavedGame(
                generatorVersion = dto.generatorVersion,
                seed = dto.seed,
                ranges = dto.ranges.map { range ->
                    val parts = range.split('-')
                    require(parts.size == 2) { "Invalid range: '$range'" }
                    parts[0].toInt()..parts[1].toInt()
                },
                color = PieceColor.valueOf(dto.color),
                firstBoard = Board.parse(dto.firstBoard, shape),
                targets = dto.targets.map { Board.parse(it, shape) },
                minMoves = dto.minMoves,
                currentChallenge = dto.currentChallenge,
                board = Board.parse(dto.board, shape),
                history = dto.moves.map { list -> list.map(::textToEvent) },
                timesMillis = dto.timesMillis,
                // A new value of these fields changes the rules of the game, so it needs a new format version: in
                // version 1 an unknown value is an error, never ignored (GUIA.md section 8).
                timeLimit = dto.timeLimit?.let { name ->
                    TimeLimit.entries.firstOrNull { it.name == name } ?: throw SaveException("Unknown time limit '$name'")
                },
                lostByTime = when (dto.outcome) {
                    null -> false
                    LOST_BY_TIME -> true
                    else -> throw SaveException("Unknown outcome '${dto.outcome}'")
                },
                // A name from an older file or from outside is cleaned, so the game still opens (GUIA.md section 10, improvement 25).
                player = dto.player?.let(Settings::cleanName)?.takeIf { it.isNotEmpty() },
                challengeFrom = dto.challengeFrom?.let(Settings::cleanName)?.takeIf { it.isNotEmpty() },
                blind = dto.blind == true,
                custom = dto.custom == true,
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
                replayChallenge(challenge, events).last().board
            } catch (e: IllegalArgumentException) {
                throw SaveException("Challenge ${index + 1}: ${e.message}", e)
            }
            val expected = if (index < saved.currentChallenge - 1) challenge.target else saved.board
            if (reached != expected) throw SaveException("The moves of challenge ${index + 1} do not lead to $expected")
        }
        return saved.toGame()
    }
}
