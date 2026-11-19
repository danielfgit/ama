package app.zor.ama.core

fun sq(s: String): Square = Square.parse(s)

fun squares(vararg s: String): Set<Square> = s.map { Square.parse(it) }.toSet()

/** Builds a board from entries such as "Ta1 Ca2 Ab2 Db3 Rc1" (Spanish letters, GUIA.md section 9). */
fun board(text: String): Board = Board.parse(text)

// Boards that several test files share. Tests that check the text of a board (parsing, toString) keep their own literal.

/** The example challenge of notas/AMA.txt (GUIA.md section 9). */
val EXAMPLE_CHALLENGE: Board = board("Ta1 Ca2 Ab2 Db3 Rc1")

/** Two rooks, two bishops and a king. */
val TWO_ROOKS_TWO_BISHOPS: Board = board("Ta1 Tb1 Ac3 Aa3 Rb2")

/** Two bishops, two knights and a queen. */
val TWO_BISHOPS_TWO_KNIGHTS: Board = board("Aa1 Ab1 Ca2 Cb2 Dc3")

/** Five starts of different piece sets. Their BFS reaches 12930 boards in total (GUIA.md section 3). */
val SAMPLE_STARTS: List<Board> = listOf(
    EXAMPLE_CHALLENGE,
    TWO_ROOKS_TWO_BISHOPS,
    board("Ca1 Cb1 Tc3 Aa3 Db2"),
    board("Ta1 Tb1 Ca2 Cb2 Rc3"),
    TWO_BISHOPS_TWO_KNIGHTS,
)

/** Boards reached by `Solver.levels` from every board of [SAMPLE_STARTS]. It depends only on the movement rules. */
const val SAMPLE_STARTS_STATES = 12930
