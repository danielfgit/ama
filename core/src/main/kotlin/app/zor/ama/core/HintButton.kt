package app.zor.ama.core

/** The frame of the hint button. */
enum class HintFrame {
    /** Orange, like the piece the soft hint marks (GUIA.md section 10, improvement 31). */
    MARKED,
    /** Gold, for a stuck player (improvement 8). */
    GOLD,
    NONE,
}

/** What the hint button says and how it looks (GUIA.md section 10, improvements 8 and 31). */
object HintButton {
    /** "Mover" while a soft hint mark is on, so the player knows a second tap moves the piece; else "Pista". */
    fun text(marking: Boolean): String = if (marking) "Mover" else "Pista"

    /** The orange frame of the mark wins; a stuck player gets the gold frame, with or without animations. */
    fun frame(marking: Boolean, stuck: Boolean): HintFrame = when {
        marking -> HintFrame.MARKED
        stuck -> HintFrame.GOLD
        else -> HintFrame.NONE
    }

    /** The button beats for a stuck player, only with animations. */
    fun pulses(stuck: Boolean, animations: Boolean): Boolean = stuck && animations
}
