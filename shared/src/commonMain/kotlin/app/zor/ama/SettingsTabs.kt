package app.zor.ama

import app.zor.ama.core.BoardShape
import app.zor.ama.core.Settings
import app.zor.ama.core.Variant

/** The three tabs of the settings (GUIA.md section 10, improvement 25). The settings open on the first one. */
enum class SettingsTab(val title: String) {
    GAME("Partida"),
    HELP("Ayudas"),
    LOOK("Aspecto"),
}

/**
 * The rows of the settings, with the short title and the help line of each one (GUIA.md section 10, improvement 25).
 * The order of the entries is the order on the screen.
 */
internal enum class SettingsRow(val tab: SettingsTab, val title: String, val help: String) {
    BOARD(SettingsTab.GAME, "Tablero", "Tamaño del tablero."),
    PIECES(SettingsTab.GAME, "Piezas", "Cuántas piezas."),
    HOLES(SettingsTab.GAME, "Agujeros", "Casillas que no se usan."),
    DIFFICULTY(SettingsTab.GAME, "Dificultad", "Para partidas nuevas."),
    CUSTOM(SettingsTab.GAME, "Personalizado", "Elegir retos y tiempo. Si cambian, sin medallas."),
    CHALLENGES(SettingsTab.GAME, "Retos", "Cuántos por partida."),
    TIME(SettingsTab.GAME, "Tiempo", "Límite en cada reto."),
    PACE(SettingsTab.GAME, "Ritmo", "60 s + 30 s por jugada. Relajado: doble. Difícil: mitad."),
    PAWNS(SettingsTab.GAME, "Peones", "Salen en partidas nuevas."),
    BLIND(SettingsTab.GAME, "A ciegas", "El Reto se tapa a los 5 s."),
    NAME(SettingsTab.GAME, "Tu nombre", "Solo letras y números, hasta ${Settings.NAME_MAX}"),
    MARK_PLACED(SettingsTab.HELP, "En su sitio", "Marca las piezas colocadas."),
    MINIMUM(SettingsTab.HELP, "Mínimo", "Jugadas mínimas del reto."),
    MOVES_LEFT(SettingsTab.HELP, "Faltan", "Jugadas para resolver."),
    SOFT_HINT(SettingsTab.HELP, "Pista suave", "Primero señala la pieza."),
    EXPLANATION(SettingsTab.HELP, "Explicación", "Sale en la próxima partida."),
    SOUND(SettingsTab.LOOK, "Sonido", "Efectos y canción."),
    ANIMATIONS(SettingsTab.LOOK, "Animaciones", "Piezas y celebraciones."),
    VIBRATION(SettingsTab.LOOK, "Vibración", "Vibra al mover."),
    LIGHT_MODE(SettingsTab.LOOK, "Modo claro", "Fondo claro."),
    HIGH_CONTRAST(SettingsTab.LOOK, "Alto contraste", "Manda sobre el modo claro."),
}

/** The variant that [row] turns on, or null. Such a row is locked until the journey opens it (improvement 32). */
internal fun variantOf(row: SettingsRow): Variant? = when (row) {
    SettingsRow.BOARD -> Variant.LARGE_BOARD
    SettingsRow.PIECES -> Variant.SIX_PIECES
    SettingsRow.HOLES -> Variant.HOLES
    SettingsRow.PAWNS -> Variant.PAWNS
    SettingsRow.BLIND -> Variant.BLIND
    else -> null
}

/** The help line of [row] with these [settings]: on 4x4 Personalizado only chooses the time (improvement 29). */
internal fun rowHelp(row: SettingsRow, settings: Settings): String =
    if (row == SettingsRow.CUSTOM && settings.boardSize == BoardShape.LARGE_SIDE) "Elegir el tiempo. Si cambia, sin medallas." else row.help

/**
 * The rows that [tab] shows with these [settings]. The options by hand only show with Personalizado, and vibration only
 * where the device can vibrate ([showVibration]).
 */
internal fun settingsRows(tab: SettingsTab, settings: Settings, showVibration: Boolean): List<SettingsRow> =
    SettingsRow.entries.filter { row ->
        row.tab == tab && when (row) {
            // On 4x4 the game has 5 pieces and the level fixes the challenges (improvement 29).
            SettingsRow.PIECES -> settings.boardSize == BoardShape.SMALL_SIDE
            SettingsRow.HOLES -> settings.boardSize == BoardShape.LARGE_SIDE
            SettingsRow.CHALLENGES -> settings.custom && settings.boardSize == BoardShape.SMALL_SIDE
            SettingsRow.TIME -> settings.custom
            SettingsRow.PACE -> settings.custom && settings.timeLimitOn
            SettingsRow.VIBRATION -> showVibration
            else -> true
        }
    }
