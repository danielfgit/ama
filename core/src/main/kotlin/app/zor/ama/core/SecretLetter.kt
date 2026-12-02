package app.zor.ama.core

/** A piece of the letter of the secret corner: a paragraph, or a photo by its file name. */
sealed interface LetterPart {
    data class Paragraph(val text: String) : LetterPart

    data class Photo(val name: String) : LetterPart
}

/** The letter of the secret corner (GUIA.md section 10, improvement 33): its paragraphs and where its photos go. */
object SecretLetter {
    /** A paragraph that only says `[foto: nombre.jpg]`. */
    private val MARKER = Regex("""\[\s*foto\s*:\s*(.+?)\s*]""", RegexOption.IGNORE_CASE)

    /**
     * The letter [text] with the [photos] of the personal content. A blank line separates two paragraphs; a single line
     * break stays inside the paragraph. A marker paragraph puts its photo there, and then only the named photos show. With
     * no marker, every photo shows, in alphabetical order, spread evenly: photo j (1 to F) after paragraph j × P ÷ (F + 1),
     * rounded down and at least 1.
     */
    fun parse(text: String, photos: List<String>): List<LetterPart> {
        val blocks = paragraphs(text)
        val available = photos.toSet()
        if (blocks.any { MARKER.matches(it) }) {
            return blocks.mapNotNull { block ->
                val marker = MARKER.matchEntire(block)
                when {
                    marker == null -> LetterPart.Paragraph(block)
                    marker.groupValues[1] in available -> LetterPart.Photo(marker.groupValues[1])
                    else -> null
                }
            }
        }
        val sorted = photos.sorted()
        val count = blocks.size
        if (count == 0) return sorted.map(LetterPart::Photo)
        val after = sorted.withIndex().groupBy({ (j, _) -> maxOf(1, (j + 1) * count / (sorted.size + 1)) }, { it.value })
        return blocks.withIndex().flatMap { (i, block) ->
            listOf(LetterPart.Paragraph(block)) + after[i + 1].orEmpty().map(LetterPart::Photo)
        }
    }

    /** The paragraphs of [text]: lines without their spaces at the ends, split by blank lines. */
    private fun paragraphs(text: String): List<String> {
        val result = mutableListOf<String>()
        val current = mutableListOf<String>()
        for (raw in text.removePrefix("\uFEFF").lines()) {
            val line = raw.trim()
            if (line.isEmpty()) {
                if (current.isNotEmpty()) result += current.joinToString("\n")
                current.clear()
            } else {
                current += line
            }
        }
        if (current.isNotEmpty()) result += current.joinToString("\n")
        return result
    }

    /** The photos of fotos.txt, the list the build writes: one name per line, in alphabetical order. */
    fun photoList(text: String): List<String> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.sorted()
}
