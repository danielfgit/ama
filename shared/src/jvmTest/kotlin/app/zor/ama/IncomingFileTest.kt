package app.zor.ama

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** GUIA.md section 8, "Abrir un fichero": size and extension are checked before the save check. */
class IncomingFileTest {
    @Test
    fun aFileOverOneMegabyteIsRejected() {
        assertEquals(FILE_TOO_BIG, checkFile("ama-partida.json", MAX_FILE_BYTES + 1L))
        assertNull(checkFile("ama-partida.json", MAX_FILE_BYTES.toLong()))
    }

    @Test
    fun aNameWithAnotherExtensionIsRejected() {
        assertEquals(NOT_A_GAME, checkFile("foto.jpg", 2_000))
        assertEquals(NOT_A_GAME, checkFile("partida.json.txt", 2_000))
    }

    @Test
    fun jsonPassesWhateverTheCaseOrTheRestOfTheName() {
        assertNull(checkFile("ama-partida.json", 2_000))
        assertNull(checkFile("ama-partida (1).json", 2_000))
        assertNull(checkFile("AMA.JSON", 2_000))
    }

    @Test
    fun aNameWithoutExtensionOrWithoutNamePasses() {
        // WhatsApp and email apps sometimes remove the extension: the save check decides.
        assertNull(checkFile("partida", 2_000))
        assertNull(checkFile("partida.", 2_000))
        assertNull(checkFile(null, 2_000))
    }

    @Test
    fun anUnknownSizePassesToTheBoundedRead() {
        assertNull(checkFile("ama-partida.json", null))
    }

    @Test
    fun theBoundedReadReturnsTheText() {
        val bytes = "{\"a\": \"ñ\"}".encodeToByteArray()
        val result = readBounded(feed(bytes))
        assertEquals("{\"a\": \"ñ\"}", assertIs<OpenedFile.Text>(result).text)
    }

    @Test
    fun theBoundedReadStopsOneByteOverTheLimit() {
        val atLimit = readBounded(feed(ByteArray(MAX_FILE_BYTES) { 'a'.code.toByte() }))
        assertIs<OpenedFile.Text>(atLimit)
        val over = readBounded(feed(ByteArray(MAX_FILE_BYTES + 1) { 'a'.code.toByte() }))
        assertEquals(FILE_TOO_BIG, assertIs<OpenedFile.Error>(over).message)
    }

    /** A source that gives [bytes] in pieces of at most 4096 bytes, like a stream. */
    private fun feed(bytes: ByteArray): (ByteArray, Int, Int) -> Int {
        var position = 0
        return { buffer, offset, length ->
            val count = minOf(length, 4096, bytes.size - position)
            if (count <= 0) {
                -1
            } else {
                bytes.copyInto(buffer, offset, position, position + count)
                position += count
                count
            }
        }
    }
}
