package app.zor.ama

/**
 * A text kept in one place. The app has two: the saved game (GUIA.md section 8, the JSON of `SaveFormat`; the v1 has
 * one saved game, several games are improvement 3) and the settings (section 10, improvement 25, the JSON of
 * `SettingsFormat`). Each platform gives a file ([FileTextStore] in `androidMain` and `jvmMain`).
 */
interface TextStore {
    /** The saved text, or null if there is none. */
    fun load(): String?

    /** Replaces the saved text with [text]. */
    fun save(text: String)
}

/** A store in memory, for tests and previews. */
class MemoryTextStore(var text: String? = null) : TextStore {
    override fun load(): String? = text

    override fun save(text: String) {
        this.text = text
    }
}
