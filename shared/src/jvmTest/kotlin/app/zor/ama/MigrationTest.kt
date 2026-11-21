package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 8: the only game of version 1.3 or older (`partida.json`) moves to Mis partidas. */
class MigrationTest {
    private val library = MemoryGameLibrary()

    private fun validText(): String {
        val session = GameSession.start(GameGenerator.generate(7L))
        session.hint()
        return SaveFormat.encode(session.toSaved())
    }

    @Test
    fun aValidOldGameMovesToTheLibraryAndTheOldFileGoes() {
        val legacy = MemoryTextStore(validText())
        assertTrue(migrateLegacy(legacy, library))
        assertNull(legacy.load(), "partida.json is deleted")
        val entry = library.list().single()
        assertEquals(validText(), library.load(entry.id), "the text is copied as it is")
        assertTrue(isValidGameId(entry.id))
    }

    @Test
    fun noOldGameChangesNothing() {
        val legacy = MemoryTextStore(null)
        assertFalse(migrateLegacy(legacy, library))
        assertEquals(emptyList(), library.list())
    }

    @Test
    fun aBrokenOldGameStaysWhereItIs() {
        for (text in listOf("not json", "{}", "")) {
            val legacy = MemoryTextStore(text)
            assertFalse(migrateLegacy(legacy, library), text)
            assertEquals(text, legacy.load(), "a broken file is left where it is")
        }
        assertEquals(emptyList(), library.list())
    }

    @Test
    fun anOldGameThatDoesNotRestoreIsNotMoved() {
        // It reads as a save, but the minimum of the last challenge is not the real distance: restore rejects it.
        val saved = GameSession.start(GameGenerator.generate(7L)).toSaved()
        val wrong = saved.minMoves.toMutableList().also { it[6] = if (it[6] == 9) 8 else it[6] + 1 }
        val text = SaveFormat.encode(saved.copy(minMoves = wrong))
        val legacy = MemoryTextStore(text)
        assertFalse(migrateLegacy(legacy, library))
        assertEquals(text, legacy.load())
        assertEquals(emptyList(), library.list())
    }

    @Test
    fun aStoreThatCannotReadStopsTheMigrationWithoutFailing() {
        val broken = object : TextStore {
            override fun load(): String = throw java.io.IOException("no disk")
            override fun save(text: String) = Unit
            override fun delete() = Unit
        }
        assertFalse(migrateLegacy(broken, library))
    }

    @Test
    fun anOldGameThatCannotBeDeletedIsStillMovedOnce() {
        val legacy = object : TextStore {
            override fun load() = validText()
            override fun save(text: String) = Unit
            override fun delete() = throw java.io.IOException("locked")
        }
        assertTrue(migrateLegacy(legacy, library), "the game is in the library, so it counts as moved")
        assertEquals(1, library.list().size)
    }
}
