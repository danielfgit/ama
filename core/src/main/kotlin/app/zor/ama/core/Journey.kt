package app.zor.ama.core

import kotlinx.serialization.Serializable

/** A stage of the journey (GUIA.md section 10, improvement 32): [stars] open it. It never locks a board. */
enum class JourneyStage(val title: String, val stars: Int) {
    SMALL("Tablero 3x3", 0),
    LARGE("Tablero 4x4", 50),
    HOLES("4x4 con agujeros", 150),
}

/** A prize of the journey (improvement 32): a board theme or a variant of the game that [stars] open. */
sealed interface Prize {
    val title: String
    val stars: Int

    companion object {
        /** All the prizes, in the order they open. */
        val LADDER: List<Prize> by lazy { (BoardTheme.entries + Variant.entries).sortedBy { it.stars } }
    }
}

/** The look of the squares of the board. */
@Serializable
enum class BoardTheme(override val title: String, override val stars: Int) : Prize {
    BLUE("Azul", 0),
    WOOD("Madera", 15),
    MARBLE("Mármol", 100),
    TILE("Azulejo", 220),
}

/** An option of new games that is locked at the start. */
enum class Variant(override val title: String, override val stars: Int) : Prize {
    SIX_PIECES("6 piezas", 30),
    LARGE_BOARD("Tablero 4x4", 50),
    HOLES("Agujeros", 75),
    PAWNS("Peones", 130),
    BLIND("A ciegas", 170),
}

/**
 * Where the player is on the journey, from the [stars] of the games that count for medals. [openAll] is the option
 * "Abrir todo": every prize is open, with the same stars.
 */
data class Journey(val stars: Int, val openAll: Boolean = false) {
    fun isOpen(prize: Prize): Boolean = openAll || stars >= prize.stars

    /** Stars still needed to open [prize]; 0 when it is open. */
    fun missing(prize: Prize): Int = if (openAll) 0 else (prize.stars - stars).coerceAtLeast(0)

    fun isOpen(stage: JourneyStage): Boolean = stars >= stage.stars
    /** Stars still needed to open [stage]; 0 when it is open. */
    fun missing(stage: JourneyStage): Int = (stage.stars - stars).coerceAtLeast(0)

    /**
     * The theme to draw when the player chose [chosen]: that one if earned, else the usual one. With [highContrast] the
     * board is always the flat blue one (GUIA.md section 10, improvement 32).
     */
    fun themeFor(chosen: BoardTheme, highContrast: Boolean = false): BoardTheme =
        if (!highContrast && isOpen(chosen)) chosen else BoardTheme.BLUE
}
