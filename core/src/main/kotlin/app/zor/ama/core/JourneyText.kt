package app.zor.ama.core

/** The texts of the journey and of the locked options (GUIA.md section 10, improvement 32). */
object JourneyText {
    /** "1 estrella" or "N estrellas". */
    fun stars(n: Int): String = if (n == 1) "1 estrella" else "$n estrellas"

    /** "Faltan N estrellas" for a locked [prize], or null when it is open. */
    fun locked(journey: Journey, prize: Prize): String? = when (val missing = journey.missing(prize)) {
        0 -> null
        1 -> "Falta 1 estrella"
        else -> "Faltan $missing estrellas"
    }

    /** What the screen reader says of a locked option: that it is locked, and the [locked] text. */
    fun lockedState(locked: String): String = "Bloqueado. $locked"

    /** The line of a variant: the stars still needed, or where to turn it on. */
    fun variant(journey: Journey, variant: Variant): String = locked(journey, variant) ?: "Abierto. Se activa en «Ajustes»."

    /** The line of a theme: chosen, ready to choose, or the stars that earn it. */
    fun theme(journey: Journey, theme: BoardTheme, chosen: BoardTheme): String = when {
        !journey.isOpen(theme) -> "Se gana con ${stars(theme.stars)}"
        theme == chosen -> "Elegido"
        else -> "Sin elegir"
    }

    /** The title of a theme: a locked theme is a surprise and does not say its name. */
    fun themeTitle(journey: Journey, theme: BoardTheme): String = if (journey.isOpen(theme)) "Tema ${theme.title}" else "Nuevo tema"
}
