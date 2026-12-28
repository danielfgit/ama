package app.zor.ama.core

import app.zor.ama.core.LetterPart.Paragraph
import app.zor.ama.core.LetterPart.Photo
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 33: the paragraphs and the photos of the letter. */
class SecretLetterTest {
    private fun paragraphs(n: Int) = (1..n).joinToString("\n\n") { "P$it" }

    @Test
    fun `GUIA 10-33 a blank line separates two paragraphs and a single line break stays`() {
        val parts = SecretLetter.parse("Querida familia:\n\nPrimera línea\nsegunda línea\n\n\n\nFin", emptyList())
        assertEquals(listOf(Paragraph("Querida familia:"), Paragraph("Primera línea\nsegunda línea"), Paragraph("Fin")), parts)
    }

    @Test
    fun `GUIA 10-33 spaces, Windows line ends and a BOM do not make paragraphs`() {
        val parts = SecretLetter.parse("\uFEFFUno  \r\n   \r\nDos\r\n", emptyList())
        assertEquals(listOf(Paragraph("Uno"), Paragraph("Dos")), parts)
    }

    @Test
    fun `GUIA 10-33 without markers the photos are spread evenly, in alphabetical order`() {
        // 6 paragraphs and 2 photos: after paragraphs 2 and 4.
        val parts = SecretLetter.parse(paragraphs(6), listOf("b.jpg", "a.jpg"))
        assertEquals(
            listOf(Paragraph("P1"), Paragraph("P2"), Photo("a.jpg"), Paragraph("P3"), Paragraph("P4"), Photo("b.jpg"), Paragraph("P5"), Paragraph("P6")),
            parts,
        )
    }

    @Test
    fun `GUIA 10-33 with more photos than paragraphs they go after the first paragraph at least`() {
        val parts = SecretLetter.parse(paragraphs(1), listOf("a.jpg", "b.jpg", "c.jpg"))
        assertEquals(listOf(Paragraph("P1"), Photo("a.jpg"), Photo("b.jpg"), Photo("c.jpg")), parts)
        val two = SecretLetter.parse(paragraphs(2), listOf("a.jpg", "b.jpg", "c.jpg"))
        assertEquals(listOf(Paragraph("P1"), Photo("a.jpg"), Photo("b.jpg"), Photo("c.jpg"), Paragraph("P2")), two)
    }

    @Test
    fun `GUIA 10-33 a letter with no text shows only the photos`() {
        assertEquals(listOf(Photo("a.jpg")), SecretLetter.parse("  \n\n", listOf("a.jpg")))
        assertEquals(emptyList(), SecretLetter.parse("", emptyList()))
    }

    @Test
    fun `GUIA 10-33 a marker puts its photo there and only named photos show`() {
        val text = "Hola\n\n[foto: b.jpg]\n\nAdiós\n\n[Foto:a.jpg]"
        val parts = SecretLetter.parse(text, listOf("a.jpg", "b.jpg", "c.jpg"))
        assertEquals(listOf(Paragraph("Hola"), Photo("b.jpg"), Paragraph("Adiós"), Photo("a.jpg")), parts)
    }

    @Test
    fun `GUIA 10-33 a marker of a photo that is not there shows nothing`() {
        val parts = SecretLetter.parse("Hola\n\n[foto: otra.jpg]\n\nAdiós", listOf("a.jpg"))
        assertEquals(listOf(Paragraph("Hola"), Paragraph("Adiós")), parts)
    }

    @Test
    fun `GUIA 10-33 a marker inside a paragraph is plain text`() {
        val parts = SecretLetter.parse("Mira [foto: a.jpg] aquí", listOf("a.jpg"))
        assertEquals(listOf(Paragraph("Mira [foto: a.jpg] aquí"), Photo("a.jpg")), parts)
    }

    @Test
    fun `GUIA 10-33 the list of photos has one name per line, in alphabetical order`() {
        assertEquals(listOf("a.jpg", "b c.png"), SecretLetter.photoList("b c.png\r\n\na.jpg\n  \n"))
        assertEquals(emptyList(), SecretLetter.photoList(""))
    }
}
