package app.zor.ama

/** The name of the game in the title of the desktop window (GUIA.md section 10, improvement 39). */
private const val TITLE_START = "AMA: Ajedrez"
private const val TITLE_DEFAULT = "$TITLE_START Maestro y Aprendiz"

/**
 * The title of the desktop window: the name of the game and the [version]. With [names] (from `ama.title.names`, so the
 * names are never in the repository) the title is "AMA: Ajedrez" followed by them. Blank [names] give the usual name.
 */
fun windowTitle(names: String, version: String): String {
    val name = if (names.isBlank()) TITLE_DEFAULT else "$TITLE_START ${names.trim()}"
    return "$name — $version"
}
