package app.zor.ama.core

/** One move in long coordinate notation, for example a1-c2 (GUIA.md section 9). */
data class Move(val from: Square, val to: Square) {
    override fun toString(): String = "$from-$to"
}
