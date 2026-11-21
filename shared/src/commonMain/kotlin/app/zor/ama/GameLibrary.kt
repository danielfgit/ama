package app.zor.ama

import kotlin.random.Random

/**
 * A saved game in the library: its [id] and when it was last saved. On the platforms this is the modification time of
 * the file, because the save format has no save time.
 */
class LibraryEntry(val id: String, val modifiedMillis: Long)

/**
 * The saved games, "Mis partidas" (GUIA.md section 8 and section 10, improvement 3). Each game is a text of its own
 * (the JSON of `SaveFormat`) under an id from [newGameId]. Each platform keeps them as files ([FileGameLibrary] in
 * `androidMain` and `jvmMain`).
 */
interface GameLibrary {
    /**
     * The saved games, the one saved last first. Games with the same time (for example after a backup restore) are
     * ordered by id, and an id from [newGameId] sorts by creation time.
     */
    fun list(): List<LibraryEntry>

    /** The text of the game [id], or null if there is none (or [id] is not a valid id). */
    fun load(id: String): String?

    /** Saves [text] as the game [id], replacing the one that was there. [id] must be valid ([isValidGameId]). */
    fun save(id: String, text: String)

    /** Deletes the game [id]. Nothing happens if it is not there. */
    fun delete(id: String)
}

/** A library in memory, for tests and previews. [clock] gives the time of each save, in milliseconds. */
class MemoryGameLibrary(private val clock: () -> Long = ::nowMillis) : GameLibrary {
    private class Item(val text: String, val modifiedMillis: Long)

    private val items = LinkedHashMap<String, Item>()

    override fun list(): List<LibraryEntry> = items.entries
        .map { LibraryEntry(it.key, it.value.modifiedMillis) }
        .sortedWith(compareByDescending<LibraryEntry> { it.modifiedMillis }.thenByDescending { it.id })

    override fun load(id: String): String? = items[id]?.text

    override fun save(id: String, text: String) {
        require(isValidGameId(id)) { "Invalid game id: $id" }
        items[id] = Item(text, clock())
    }

    override fun delete(id: String) {
        items.remove(id)
    }
}

/**
 * An id for a new game: `p-<milliseconds>-<4 digits>`. It is not a game rule and it is not part of the save text. It
 * names the file of the game, so a game keeps its id for ever.
 */
internal fun newGameId(): String = "p-${nowMillis()}-${Random.nextInt(1000, 10000)}"

private val GAME_ID = Regex("[A-Za-z0-9][A-Za-z0-9-]{0,63}")

/** True for an id that is safe as a file name: letters, digits and hyphens, no dots and no slashes. */
internal fun isValidGameId(id: String): Boolean = GAME_ID.matches(id)
