package app.zor.ama

/**
 * A text kept in one place. The app has these: the settings (GUIA.md section 10, improvement 25, the JSON of
 * `SettingsFormat`), the statistics (improvement 21) and the game of version 1.3 or older that moves to the library
 * (section 8). Each platform gives a file ([FileTextStore] in `androidMain` and `jvmMain`). The games themselves are in
 * a [GameLibrary].
 */
interface TextStore {
    /** The saved text, or null if there is none. */
    fun load(): String?

    /** Replaces the saved text with [text]. */
    fun save(text: String)

    /** Deletes the saved text. Nothing happens if there is none. */
    fun delete()
}

/** A store in memory, for tests and previews. */
class MemoryTextStore(var text: String? = null) : TextStore {
    override fun load(): String? = text

    override fun save(text: String) {
        this.text = text
    }

    override fun delete() {
        text = null
    }
}
