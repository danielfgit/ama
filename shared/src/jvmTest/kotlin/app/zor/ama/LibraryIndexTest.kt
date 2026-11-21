package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 8 (Continuar) and section 10, improvements 3 and 16: reading the library without the BFS. */
class LibraryIndexTest {
    private var now = 0L
    private val library = MemoryGameLibrary { (++now) * 1000 }

    private fun session(seed: Long) = GameSession.start(GameGenerator.generate(seed))

    private fun GameSession.solveAll() {
        repeat(game.challenges.size) {
            repeat(challenge.minMoves) { hint() }
            if (status == GameStatus.CHALLENGE_SOLVED) next()
        }
    }

    private fun store(id: String, s: GameSession) = library.save(id, SaveFormat.encode(s.toSaved()))

    @Test
    fun rowsAreInOrderAndAGameThatDoesNotReadIsDamaged() {
        store("p-1-1111", session(1L))
        library.save("p-2-2222", "not json")
        store("p-3-3333", session(3L))
        val rows = libraryRows(library)
        assertEquals(listOf("p-3-3333", "p-2-2222", "p-1-1111"), rows.map { it.id })
        assertNotNull(rows[0].saved)
        assertNull(rows[1].saved, "a file that does not read is a damaged game")
        assertEquals(1L, rows[2].saved!!.seed)
    }

    @Test
    fun continueIsTheNewestGameThatIsNotFinished() {
        assertNull(latestUnfinished(library), "no games, no Continuar")
        store("p-1-1111", session(1L))
        store("p-2-2222", session(2L).also { it.solveAll() })
        assertEquals("p-1-1111", latestUnfinished(library)?.id, "the newest one is finished, so it is skipped")
        store("p-3-3333", session(3L))
        assertEquals("p-3-3333", latestUnfinished(library)?.id)
    }

    @Test
    fun continueSkipsDamagedGames() {
        store("p-1-1111", session(1L))
        library.save("p-2-2222", "{}")
        assertEquals("p-1-1111", latestUnfinished(library)?.id)
    }

    @Test
    fun onlyFinishedGamesMeansNoContinue() {
        store("p-1-1111", session(1L).also { it.solveAll() })
        assertNull(latestUnfinished(library))
    }

    @Test
    fun theDailyChallengeOfTodayIsTheNewestGameWithItsSeed() {
        store("p-1-1111", session(20261120L))
        store("p-2-2222", session(5L))
        store("p-3-3333", session(20261120L).also { it.solveAll() })
        store("p-4-4444", session(20261121L))
        assertEquals("p-3-3333", findBySeed(library, 20261120L)?.id, "also a finished one: the player sees it again")
        assertEquals("p-4-4444", findBySeed(library, 20261121L)?.id)
        assertNull(findBySeed(library, 20261122L))
    }

    @Test
    fun anOldSaveWithNoEventsIsStillAGame() {
        store("p-1-1111", session(1L))
        val row = libraryRows(library).single()
        assertFalse(row.saved!!.history.any { it.isNotEmpty() })
        assertTrue(row.saved!!.status == GameStatus.PLAYING)
    }

    @Test
    fun continueSkipsAGameLostByTime() {
        store("p-1-1111", session(1L))
        val lost = GameSession.start(GameGenerator.generate(2L), TimeLimit.HARD)
        lost.addTime(timeLimitMillis(lost.challenge.minMoves, TimeLimit.HARD))
        store("p-2-2222", lost)
        assertEquals("p-1-1111", latestUnfinished(library)?.id, "a lost game is over: it is not continued")
    }
}
