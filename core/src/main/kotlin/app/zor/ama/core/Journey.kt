package app.zor.ama.core

import kotlinx.serialization.Serializable

/** A stage of the journey (GUIA.md section 10, improvement 32): [stars] open it. It never locks a board. */
enum class JourneyStage(val title: String, val stars: Int) {
    SMALL("Tablero 3x3", 0),
    LARGE("Tablero 4x4", 50),
    HOLES("4x4 con agujeros", 150),
}

/** The look of the squares of the board, a prize of the journey (improvement 32): [stars] earn it. */
@Serializable
enum class BoardTheme(val title: String, val stars: Int) {
    BLUE("Azul", 0),
    WOOD("Madera", 20),
    MARBLE("Mármol", 50),
    TILE("Azulejo", 150),
}

/** Where the player is on the journey, from the [stars] of the games that count for medals. */
data class Journey(val stars: Int) {
    fun isOpen(stage: JourneyStage): Boolean = stars >= stage.stars

    fun isOpen(theme: BoardTheme): Boolean = stars >= theme.stars

    /** Stars still needed to open [stage]; 0 when it is open. */
    fun missing(stage: JourneyStage): Int = (stage.stars - stars).coerceAtLeast(0)

    /**
     * The theme to draw when the player chose [chosen]: that one if earned, else the usual one. With [highContrast] the
     * board is always the flat blue one (GUIA.md section 10, improvement 32).
     */
    fun themeFor(chosen: BoardTheme, highContrast: Boolean = false): BoardTheme =
        if (!highContrast && isOpen(chosen)) chosen else BoardTheme.BLUE
}
