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
 * An undone move (GUIA.md section 6) has a "~" before it.
 */
object SaveFormat {
    const val VERSION = 1
    private const val UNDONE = "~"
    private val json = Json

    @Serializable
    private class Dto(
        val formatVersion: Int,
        val seed: Long,
        val ranges: List<String>,
        val currentChallenge: Int,
        val board: String,
        val moves: List<List<String>>,
        val timesMillis: List<Long>,
    )

    fun encode(saved: SavedGame): String = json.encodeToString(
        Dto.serializer(),
        Dto(
            formatVersion = VERSION,
            seed = saved.seed,
            ranges = saved.ranges.map { "${it.first}-${it.last}" },
            currentChallenge = saved.currentChallenge,
            board = saved.board.toString(),
            moves = saved.history.map { list -> list.map { (if (it.undone) UNDONE else "") + it.move } },
            timesMillis = saved.timesMillis,
        ),
    )

    fun decode(text: String): SavedGame {
        try {
            // Read the version first: a newer file may have fields this version does not know.
            val version = json.parseToJsonElement(text).jsonObject["formatVersion"]?.jsonPrimitive?.intOrNull
            if (version != null && version != VERSION) {
                throw SaveException("Unknown save version $version. This game reads version $VERSION")
            }
            val dto = json.decodeFromString(Dto.serializer(), text)
            return SavedGame(
                seed = dto.seed,
                ranges = dto.ranges.map { range ->
                    val parts = range.split('-')
                    require(parts.size == 2) { "Invalid range: '$range'" }
                    parts[0].toInt()..parts[1].toInt()
                },
                currentChallenge = dto.currentChallenge,
                board = Board.parse(dto.board),
                history = dto.moves.map { list ->
                    list.map { HistoryEntry(Move.parse(it.removePrefix(UNDONE)), undone = it.startsWith(UNDONE)) }
                },
                timesMillis = dto.timesMillis,
            )
        } catch (e: SaveException) {
            throw e
        } catch (e: IllegalArgumentException) { // Includes SerializationException and number format errors.
            throw SaveException("The save is not valid: ${e.message}", e)
        }
    }

    /**
     * Regenerates the game from the seed and checks that the saved progress fits it.
     * Every completed challenge must reach its target, and the current one must reach the saved board.
     */
    fun restore(saved: SavedGame): Game {
        val config = try {
            GeneratorConfig(saved.ranges)
        } catch (e: IllegalArgumentException) {
            throw SaveException("The save has invalid challenge ranges: ${e.message}", e)
        }
        val game = GameGenerator.generate(saved.seed, config)
        val current = saved.currentChallenge
        if (current !in 1..game.challenges.size) throw SaveException("Challenge $current is outside the game (1 to ${game.challenges.size})")
        if (saved.history.size != current || saved.timesMillis.size != current) {
            throw SaveException("History and times must have $current elements, found ${saved.history.size} and ${saved.timesMillis.size}")
        }
        if (saved.timesMillis.any { it < 0 }) throw SaveException("Negative time in the save")
        for ((index, entries) in saved.history.withIndex()) {
            val challenge = game.challenges[index]
            val reached = try {
                entries.filter { !it.undone }.fold(challenge.start) { board, entry -> board.move(entry.move.from, entry.move.to) }
            } catch (e: IllegalArgumentException) {
                throw SaveException("Illegal move in challenge ${index + 1}: ${e.message}", e)
            }
            val expected = if (index < current - 1) challenge.target else saved.board
            if (reached != expected) throw SaveException("The moves of challenge ${index + 1} do not lead to $expected")
        }
        return game
    }
}
