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

/** GUIA.md section 8: save, load, and leaving a game with changes offers to save. */
class SaveTest {
    private fun newState() = GameState(GameSession.start(GameGenerator.generate(1L)))

    private fun GameState.playFirstMove() {
        val move = Solver.solve(board, challenge.target)!!.moves.first()
        onTap(move.from); onTap(move.to)
    }

    @Test
    fun aNewGameWithNoMovesHasNoUnsavedChanges() {
        assertFalse(newState().hasUnsavedChanges)
    }

    @Test
    fun aMoveIsAnUnsavedChangeUntilTheGameIsSaved() {
        val state = newState()
        state.playFirstMove()
        assertTrue(state.hasUnsavedChanges)
        state.markSaved(state.toSaved())
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun anUndoAfterSavingIsAChangeToo() {
        val state = newState()
        state.playFirstMove()
        state.markSaved(state.toSaved())
        state.undo()
        assertTrue(state.hasUnsavedChanges, "the history grew with the undo event")
    }

    @Test
    fun aGameThatIsNotInTheStoreAlwaysAsks() {
        val state = newState()
        state.forgetSaved()
        assertTrue(state.hasUnsavedChanges)
    }

    @Test
    fun saveAndOpenGiveTheSameGame() {
        val state = newState()
        state.playFirstMove()
        state.hint()
        val store = MemoryGameStore()
        store.save(SaveFormat.encode(state.toSaved()))
        val loaded = assertNotNull(openSave(store.load()!!))
        assertEquals(state.toSaved(), loaded.toSaved())
        assertEquals(state.moveCounter, loaded.moveCounter)
        assertEquals(state.hintCount, loaded.hintCount)
        assertFalse(loaded.hasUnsavedChanges, "the loaded game is the one in the store")
    }

    @Test
    fun aBrokenSaveDoesNotOpen() {
        assertNull(openSave("{}"))
        assertNull(openSave("not json"))
    }

    @Test
    fun theFileStoreWritesAndReadsTheSameText() {
        // Inside the build folder of the module (Gradle runs the tests there), never in the system temp folder.
        val dir = File("build/test-files/file-store")
        dir.deleteRecursively()
        val store = FileGameStore(dir.resolve("sub/partida.json"))
        assertNull(store.load())
        store.save("uno")
        store.save("dos")
        assertEquals("dos", store.load())
        assertFalse(dir.resolve("sub/partida.json.tmp").exists())
        dir.deleteRecursively()
    }
}
