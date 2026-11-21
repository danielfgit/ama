package app.zor.ama

/**
 * The vibration of the phone (GUIA.md section 10, improvement 20). An interface in `commonMain` with one
 * implementation per platform, passed to [App], because Android needs a `Context`. It never throws.
 */
interface Haptics {
    /** The device can vibrate. The option of the settings only shows when it is true. */
    val available: Boolean

    /** One short vibration, 30 ms. */
    fun vibrate()
}

/** No vibration: desktop, tests and previews. */
object NoHaptics : Haptics {
    override val available = false

    override fun vibrate() = Unit
}
