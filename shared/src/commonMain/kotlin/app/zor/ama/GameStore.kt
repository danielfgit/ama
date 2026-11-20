package app.zor.ama

/**
 * The place of the saved game (GUIA.md section 8). The v1 has one saved game; several games are improvement 3.
 * The text is the JSON of `SaveFormat`. Each platform gives a file ([FileGameStore] in `androidMain` and `jvmMain`).
 */
interface GameStore {
    /** The saved text, or null if there is no saved game. */
    fun load(): String?

    /** Replaces the saved game with [text]. */
    fun save(text: String)
}

/** A store in memory, for tests and previews. */
class MemoryGameStore(var text: String? = null) : GameStore {
    override fun load(): String? = text

    override fun save(text: String) {
        this.text = text
    }
}
