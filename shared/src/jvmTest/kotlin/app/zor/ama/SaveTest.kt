package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.Solver
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 8: the games are saved and open again as they were. */
class SaveTest {
    private fun newState(id: String = "p-1-1111") = GameState(GameSession.start(GameGenerator.generate(1L)), id = id)

    private fun GameState.playFirstMove() {
        val move = Solver.solve(board, challenge.target)!!.moves.first()
        onTap(move.from); onTap(move.to)
    }

    @Test
    fun aGameOpenedFromTheLibraryKnowsItsTextAndOneReceivedDoesNot() {
        val state = newState()
        state.playFirstMove()
        val text = SaveFormat.encode(state.toSaved())
        // From the library the text is already saved, so the screen does not write it again (GUIA.md section 8).
        assertEquals(SaveFormat.encode(state.toSaved()), openSave(text, state.id, onDisk = true)!!.lastSavedText)
        // A received game has a new id and is not on disk: it must be written whatever its text.
        assertNull(openSave(text, "p-2-2222")!!.lastSavedText)
        // After a change its text is another one.
        val opened = openSave(text, state.id, onDisk = true)!!
        opened.undo()
        assertTrue(SaveFormat.encode(opened.toSaved()) != opened.lastSavedText)
    }

    @Test
    fun aNewGameWithNoMovesHasNothingToSave() {
        assertFalse(newState().hasEvents)
    }

    @Test
    fun aMoveGivesTheGameSomethingToSave() {
        val state = newState()
        state.playFirstMove()
        assertTrue(state.hasEvents)
    }

    @Test
    fun anUndoIsAnEventToo() {
        val state = newState()
        state.playFirstMove()
        state.undo()
        assertTrue(state.hasEvents, "the history grew with the undo event")
    }

    @Test
    fun saveAndOpenGiveTheSameGame() {
        val state = newState()
        state.playFirstMove()
        state.hint()
        val library = MemoryGameLibrary()
        library.save(state.id, SaveFormat.encode(state.toSaved()))
        val loaded = assertNotNull(openSave(library.load(state.id)!!, state.id))
        assertEquals(state.toSaved(), loaded.toSaved())
        assertEquals(state.moveCounter, loaded.moveCounter)
        assertEquals(state.hintCount, loaded.hintCount)
        assertEquals(state.id, loaded.id)
    }

    @Test
    fun aBrokenSaveDoesNotOpen() {
        assertNull(openSave("{}", "p-1-1111"))
        assertNull(openSave("not json", "p-1-1111"))
    }

    @Test
    fun theFileStoreWritesAndReadsTheSameText() {
        // Inside the build folder of the module (Gradle runs the tests there), never in the system temp folder.
        val dir = File("build/test-files/file-store")
        dir.deleteRecursively()
        val store = FileTextStore(dir.resolve("sub/partida.json"))
        assertNull(store.load())
        store.save("uno")
        store.save("dos")
        assertEquals("dos", store.load())
        assertFalse(dir.resolve("sub/partida.json.tmp").exists())
        store.delete()
        assertNull(store.load())
        store.delete() // Deleting what is not there is not an error.
        dir.deleteRecursively()
    }
}
