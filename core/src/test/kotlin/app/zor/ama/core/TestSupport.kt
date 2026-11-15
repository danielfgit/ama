package app.zor.ama.core

fun sq(s: String): Square = Square.parse(s)

fun squares(vararg s: String): Set<Square> = s.map { Square.parse(it) }.toSet()

/** Builds a board from entries such as "Ta1 Ca2 Ab2 Db3 Rc1" (Spanish letters, GUIA.md section 9). */
fun board(text: String): Board = Board.parse(text)
