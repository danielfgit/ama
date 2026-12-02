package app.zor.ama

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.HelpExample
import app.zor.ama.core.HelpExamples
import app.zor.ama.core.PieceColor
import app.zor.ama.core.PieceType
import app.zor.ama.core.Square

/** The texts of the help screen (GUIA.md section 10, improvement 27). The rules are in the guide; this only copies them. */
internal object HelpText {
    /** Section 3: the mini board and the sentence of each piece. */
    val PIECES: List<Pair<HelpExample, String>> = listOf(
        HelpExamples.KING to "El rey se mueve una casilla en cualquier dirección.",
        HelpExamples.QUEEN to "La dama se mueve en línea recta o en diagonal, tantas casillas como quiera.",
        HelpExamples.ROOK to "La torre se mueve en línea recta, tantas casillas como quiera.",
        HelpExamples.BISHOP to "El alfil se mueve en diagonal, tantas casillas como quiera.",
        HelpExamples.KNIGHT to "El caballo salta en forma de L: dos casillas en una dirección y una de lado. " +
            "Salta por encima de las piezas. En el centro del tablero 3x3 no se puede mover.",
        HelpExamples.PAWN to "El peón se mueve una casilla hacia arriba o hacia abajo. Solo sale con la opción «Peones».",
    )

    /** Section 5: each aid of the game, its name and what it does (GUIA.md sections 6 and 7, improvements 14, 30 and 31). */
    val AIDS: List<Pair<String, String>> = listOf(
        "Pista" to "el juego hace por usted una jugada de la mejor solución. Cuenta como una jugada.",
        "Pista suave" to "(opción de Ajustes) primero señala la pieza. Pulse otra vez y la mueve.",
        "Mirar" to "(solo en una partida a ciegas) enseña el Reto 3 segundos. Suma 1 jugada.",
        "Deshacer" to "vuelve atrás la última jugada y la resta. Una pista deshecha sigue contando.",
        "Estrellas de cada reto" to "3 con el mínimo de jugadas, 2 con hasta 2 de más y 1 con más. Con alguna pista, 2 como máximo.",
    )

    private fun name(type: PieceType): String = when (type) {
        PieceType.KING -> "rey"
        PieceType.QUEEN -> "dama"
        PieceType.ROOK -> "torre"
        PieceType.BISHOP -> "alfil"
        PieceType.KNIGHT -> "caballo"
        PieceType.PAWN -> "peón"
    }

    private fun article(type: PieceType): String = if (type == PieceType.QUEEN || type == PieceType.ROOK) "la" else "el"

    /** "a2, a3, b1 y c1": the squares in reading order of the notation, column first. */
    private fun list(squares: Collection<Square>): String {
        val names = squares.sortedWith(compareBy({ it.col }, { it.row })).map { it.toString() }
        return if (names.size <= 1) names.joinToString() else names.dropLast(1).joinToString(", ") + " y " + names.last()
    }

    /**
     * What the screen reader says for a mini board, for example «Torre en a1, alfil en b1. La torre puede ir a a2 y a3.».
     * A 4x4 board says its size and its holes first.
     */
    fun describe(example: HelpExample): String {
        val board = example.board
        val shape = board.shape
        val parts = mutableListOf<String>()
        if (shape.side != 3) parts += "Tablero $shape."
        if (shape.holes.isNotEmpty()) parts += (if (shape.holes.size == 1) "Agujero en " else "Agujeros en ") + list(shape.holes) + "."
        val pieces = board.occupied.entries.sortedBy { if (it.key == example.piece) 0 else 1 }.joinToString(", ") { "${name(it.value)} en ${it.key}" }
        parts += pieces.replaceFirstChar { it.uppercase() } + "."
        parts += "${article(example.type).replaceFirstChar { it.uppercase() }} ${name(example.type)} puede ir a ${list(example.targets)}."
        return parts.joinToString(" ")
    }
}

/** The width of the text of the help: long lines are hard to read on a desktop window. */
private val CONTENT = Modifier.fillMaxWidth().widthIn(max = 680.dp)

/**
 * The help and "Acerca de" (GUIA.md section 10, improvement 27): how to play, with a mini board per piece, the aids, a
 * button to see the first steps again and the version. It scrolls, in portrait and in landscape. [firstStepsOn] says
 * that the explanation of the first steps (8) will come in the next game.
 */
@Composable
fun HelpScreen(
    appVersion: String,
    dedication: String,
    firstStepsOn: Boolean,
    onFirstStepsAgain: () -> Unit,
    onBack: () -> Unit,
    message: String? = null,
) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .amaBackground(p)
            .safeDrawingPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Ayuda",
            color = p.bannerTitle,
            fontFamily = AmaFonts.title(),
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        if (message != null) Text(message, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = CONTENT)
        // 1. The question every tester asked first, so it comes first and stands out.
        HelpSection("Las piezas no se comen", highlighted = true) {
            Body("Todas las piezas son del mismo equipo. No se puede mover a una casilla ocupada. Una pieza tampoco salta por encima de otra, salvo el caballo.")
            Example(HelpExamples.BLOCKED_ROOK, "La torre no puede ir a la casilla del alfil ni saltar por encima de él.")
        }
        HelpSection("El objetivo") {
            Body("Hay dos tableros. El Reto es el modelo y no se toca. El Juego es su tablero.")
            Body("Deje el Juego igual que el Reto, con los menos movimientos posibles.")
            Body("Dos piezas iguales valen igual: da lo mismo cuál de las dos torres va a cada casilla.")
        }
        HelpSection("Cómo se mueve cada pieza") {
            Body("Las casillas marcadas son las que puede elegir.")
            for ((example, sentence) in HelpText.PIECES) Example(example, sentence)
        }
        HelpSection("Tableros 4x4 y agujeros") {
            Body("En 4x4 puede haber agujeros: casillas que no existen. Ninguna pieza se para en un agujero.")
            Example(HelpExamples.HOLE_ROOK, "La dama, la torre y el alfil no cruzan un agujero.")
            Example(HelpExamples.HOLE_KNIGHT, "El caballo salta por encima.")
        }
        HelpSection("Ayudas en la partida") {
            for ((name, text) in HelpText.AIDS) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
                        append(if (text.startsWith("(")) " " else ": ")
                        append(text)
                    },
                    color = p.onCard,
                    fontSize = 20.sp,
                )
            }
        }
        Column(modifier = CONTENT, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmaButton("Ver los primeros pasos otra vez", onFirstStepsAgain, p.hint, p.onHint, Modifier.fillMaxWidth(), wrap = true)
            // A polite live region: TalkBack reads the line when it appears after the tap.
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                if (firstStepsOn) Text("Saldrán en la próxima partida.", color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
            }
        }
        HelpSection("Acerca de") {
            Body("AMA · Ajedrez Maestro y Aprendiz")
            Body("Versión $appVersion")
            if (dedication.isNotBlank()) {
                Text(dedication, color = p.onCard, fontFamily = AmaFonts.title(), fontSize = 22.sp, fontStyle = FontStyle.Italic)
            }
            Body("Letras: Nunito y Playfair Display, con licencia SIL Open Font License 1.1.")
        }
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}

/** A card with a title that the screen reader announces as a heading. [highlighted] adds a frame of the hint colour. */
@Composable
private fun HelpSection(title: String, highlighted: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalAmaPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = CONTENT
            .amaCard(p, shape)
            .let { if (highlighted) it.border(4.dp, p.hint, shape) else it }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            title,
            color = p.onCard,
            fontSize = if (highlighted) 26.sp else 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
private fun Body(text: String) {
    Text(text, color = LocalAmaPalette.current.onCard, fontSize = 20.sp)
}

/**
 * A mini board of [example] with its [sentence]: beside it on a wide screen, under it on a narrow one. The board cannot
 * be touched; the screen reader reads it as one sentence ([HelpText.describe]).
 */
@Composable
private fun Example(example: HelpExample, sentence: String) {
    val board = @Composable { modifier: Modifier ->
        BoardView(
            example.board,
            PieceColor.WHITE,
            modifier = modifier.clearAndSetSemantics { contentDescription = HelpText.describe(example) },
            selected = example.piece,
            targets = example.targets,
            animations = false,
        )
    }
    val text = @Composable { modifier: Modifier ->
        Text(sentence, color = LocalAmaPalette.current.onCard, fontSize = 20.sp, modifier = modifier)
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 480.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                board(Modifier.size(160.dp))
                text(Modifier.weight(1f))
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                board(Modifier.size(170.dp))
                text(Modifier.fillMaxWidth())
            }
        }
    }
}
