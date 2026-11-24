package app.zor.ama

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 25: what the name field does with an edit (security review 8c). */
class NameEditTest {
    private fun value(text: String, cursor: Int = text.length) = TextFieldValue(text, TextRange(cursor))

    @Test
    fun `an allowed edit is kept as it comes, with its cursor`() {
        val next = nameEdit(value("Maica"), value("Maiica", 3))
        assertEquals("Maiica", next.text)
        assertEquals(TextRange(3), next.selection)
    }

    @Test
    fun `a refused character is dropped and the cursor stays after the last letter typed`() {
        // "Ma" + space + "ica": the cursor is after the space (3). Without the space it is after "Ma" (2).
        val next = nameEdit(value("Maica"), value("Ma ica", 3))
        assertEquals("Maica", next.text)
        assertEquals(TextRange(2), next.selection)
    }

    @Test
    fun `a letter typed in the middle of a full name is refused and the last letter stays`() {
        val full = value("Maicaabcde", 0)
        val next = nameEdit(full, value("XMaicaabcde", 1))
        assertEquals(full, next)
    }

    @Test
    fun `a pasted text over the limit is refused`() {
        val old = value("Maica")
        assertEquals(old, nameEdit(old, value("MaicaGarciaLopez")))
    }

    @Test
    fun `a name of 10 letters can be written, and a letter can replace another`() {
        assertEquals("Maicaabcde", nameEdit(value("Maicaabcd"), value("Maicaabcde")).text)
        assertEquals("Maicaabcdx", nameEdit(value("Maicaabcde"), value("Maicaabcdx")).text)
    }

    @Test
    fun `deleting everything is allowed`() {
        assertEquals("", nameEdit(value("Maica"), value("")).text)
    }
}
