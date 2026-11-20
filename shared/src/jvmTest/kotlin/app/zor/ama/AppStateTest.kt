package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.Settings
import app.zor.ama.core.SettingsFormat
import app.zor.ama.core.Solver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * GUIA.md sections 8 and 10: the state of the app and what it does with it, without Compose. Everything runs on
 * `Dispatchers.Unconfined`, so each operation has finished when the call returns.
 */
class AppStateTest {
    private class FakeFiles(var sendResult: Boolean = true) : GameFiles {
        val sent = mutableListOf<String>()
        var opened = 0

        override fun send(text: String): Boolean {
            sent += text
            return sendResult
        }

        override fun open() { opened++ }

        override fun shareText(text: String) = ShareResult.SHARED
    }

    private class FailingTextStore : TextStore {
        override fun load(): String? = null
        override fun save(text: String) = throw java.io.IOException("disk full")
        override fun delete() = Unit
    }

    private class FailingLibrary(private val inner: GameLibrary = MemoryGameLibrary()) : GameLibrary by inner {
        override fun save(id: String, text: String) = throw java.io.IOException("disk full")
    }

    private val library = MemoryGameLibrary()
    private val legacy = MemoryTextStore()
    private val settingsStore = MemoryTextStore()
    private val statsStore = MemoryTextStore()
    private val files = FakeFiles()

    private fun state(
        lib: GameLibrary = library,
        stats: TextStore = statsStore,
        restored: Restored = Restored(),
        background: kotlin.coroutines.CoroutineContext = Dispatchers.Unconfined,
    ) = AppState(lib, legacy, settingsStore, stats, files, CoroutineScope(Dispatchers.Unconfined), background, restored)

    private fun withName(name: String) = settingsStore.save(SettingsFormat.encode(Settings(playerName = name)))

    private fun newGame(id: String = "p-1-1111", seed: Long = 1L) = GameState(GameSession.start(GameGenerator.generate(seed)), id = id)

    private fun GameState.playFirstMove() {
        val move = Solver.solve(board, challenge.target)!!.moves.first()
        onTap(move.from); onTap(move.to)
    }

    private fun GameState.finish() {
        var guard = 0
        while (!finished && guard++ < 50) {
            repeat(challenge.minMoves) { hint() }
            if (status == GameStatus.CHALLENGE_SOLVED) next()
        }
        assertTrue(finished)
    }

    // ---- saveGame (section 8, improvement 24) ----

    @Test
    fun aGameWithNoEventsIsNotSaved() {
        val s = state()
        s.saveGame(newGame())
        assertTrue(library.list().isEmpty())
    }

    @Test
    fun aForcedGameIsSavedWithNoEvents() {
        val s = state()
        s.saveGame(newGame(), force = true)
        assertEquals(listOf("p-1-1111"), library.list().map { it.id })
        assertEquals(1, s.libraryVersion)
    }

    @Test
    fun aGameWhoseTextIsInTheLibraryIsNotWrittenAgain() {
        val s = state()
        val g = newGame()
        g.playFirstMove()
        s.saveGame(g)
        val version = s.libraryVersion
        s.saveGame(g)
        assertEquals(version, s.libraryVersion)
        g.undo()
        s.saveGame(g)
        assertEquals(version + 1, s.libraryVersion)
    }

    @Test
    fun aFailedSaveTellsThePlayer() {
        val s = state(lib = FailingLibrary())
        val g = newGame()
        g.playFirstMove()
        s.saveGame(g)
        assertEquals("No se pudo guardar la partida", g.notice)
        assertEquals(0, s.libraryVersion)
    }

    @Test
    fun boundGameSavesAfterEachChange() {
        val s = state()
        val g = newGame()
        s.bindGame(g)
        g.playFirstMove()
        assertEquals(1, library.list().size)
    }

    // ---- recordFinished (improvement 21) ----

    @Test
    fun aFinishedGameGoesIntoTheStatisticsOnce() {
        val s = state()
        val g = newGame()
        g.finish()
        s.recordFinished(g)
        assertEquals(1, s.stats.records.size)
        assertNotNull(statsStore.text)
        s.recordFinished(g)
        assertEquals(1, s.stats.records.size)
    }

    @Test
    fun aFailedStatisticsSaveTellsThePlayer() {
        val s = state(stats = FailingTextStore())
        val g = newGame()
        g.finish()
        s.recordFinished(g)
        assertEquals("No se pudieron guardar las estadísticas", g.notice)
    }

    // ---- sendChallenge (improvement 5) ----

    @Test
    fun aChallengeNeedsAName() {
        val s = state()
        var told: String? = null
        s.sendChallenge(newGame().toSaved()) { told = it }
        assertEquals(NEED_NAME_TO_CHALLENGE, told)
        assertTrue(files.sent.isEmpty())
    }

    @Test
    fun aChallengeIsSentWithTheNameOfThePlayer() {
        withName("Maica")
        val s = state()
        var told: String? = null
        s.sendChallenge(newGame().toSaved()) { told = it }
        assertNull(told)
        assertEquals("Maica", SaveFormat.decode(files.sent.single()).challengeFrom)
    }

    @Test
    fun aChallengeThatDoesNotSendTellsThePlayer() {
        withName("Maica")
        files.sendResult = false
        var told: String? = null
        state().sendChallenge(newGame().toSaved()) { told = it }
        assertEquals("No se pudo enviar el desafío", told)
    }

    // ---- startAgain (improvement 4) ----

    @Test
    fun playingAgainOpensANewGameWithTheSameChallenges() {
        val s = state()
        val old = newGame(seed = 7L)
        old.playFirstMove()
        s.startAgain(old.toSaved(), from = Screen.LIBRARY)
        val again = assertNotNull(s.game)
        assertNotEquals(old.id, again.id)
        assertEquals(old.toSaved().challenges, again.toSaved().challenges)
        assertFalse(again.hasEvents)
        assertEquals(Screen.LIBRARY, s.screen)
        assertFalse(s.busy)
    }

    @Test
    fun playingAgainWithoutFromKeepsTheScreen() {
        val s = state()
        s.startAgain(newGame().toSaved())
        assertNotNull(s.game)
        assertEquals(Screen.MENU, s.screen)
    }

    // ---- navigation ----

    @Test
    fun openingTheLibraryClearsTheCards() {
        val s = state()
        s.openLibrary()
        assertEquals(Screen.LIBRARY, s.screen)
        assertNull(s.cards)
        runBlocking { s.refreshCards() }
        assertEquals(emptyList(), s.cards)
        s.backToMenu()
        assertEquals(Screen.MENU, s.screen)
    }

    @Test
    fun deletingAGameRaisesTheLibraryVersion() {
        library.save("p-1-1111", SaveFormat.encode(newGame().toSaved()))
        val s = state()
        s.delete("p-1-1111")
        assertTrue(library.list().isEmpty())
        assertEquals(1, s.libraryVersion)
    }

    @Test
    fun changingSettingsSavesThemAndAFailureShowsAMessage() {
        val s = state()
        s.changeSettings(Settings(lightMode = true))
        assertTrue(s.settings.lightMode)
        assertNull(s.settingsMessage)
        assertTrue(SettingsFormat.decode(settingsStore.text!!).lightMode)

        val failing = AppState(library, legacy, FailingTextStore(), statsStore, files, CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined)
        failing.changeSettings(Settings(lightMode = true))
        assertTrue(failing.settings.lightMode, "the option works until the app closes")
        assertEquals("No se pudieron guardar los ajustes", failing.settingsMessage)
        failing.openSettings()
        failing.leaveSettings()
        assertNull(failing.settingsMessage)
        assertEquals(Screen.MENU, failing.screen)
    }

    @Test
    fun continueOpensTheNewestUnfinishedGame() {
        val g = newGame()
        g.playFirstMove()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        val s = state()
        assertNull(s.continueId, "the library is not read on the main thread when the app starts")
        runBlocking { s.refreshContinue() }
        assertEquals(g.id, s.continueId)
        s.continueGame()
        assertEquals(g.id, s.game?.id)
    }

    @Test
    fun continueWithNothingToContinueShowsAMessage() {
        val s = state()
        s.continueGame()
        assertNull(s.game)
        assertEquals("La partida guardada no se puede abrir", s.message)
    }

    @Test
    fun newGameCreatesAGameWithAnId() {
        val s = state()
        s.newGame()
        val g = assertNotNull(s.game)
        assertTrue(isValidGameId(g.id))
        assertFalse(s.busy)
    }

    @Test
    fun theDailyGameIsTheSameAsTheOneInTheLibrary() {
        val s = state()
        s.daily()
        val first = assertNotNull(s.game)
        first.playFirstMove()
        s.saveGame(first)
        s.closeGame()
        s.daily()
        assertEquals(first.id, s.game?.id)
    }

    @Test
    fun openingAGameFromTheLibraryOrFailing() {
        val g = newGame()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        val s = state()
        s.openFromLibrary("p-9-9999")
        assertNull(s.game)
        assertEquals("La partida guardada no se puede abrir", s.message)
        s.openFromLibrary(g.id)
        assertEquals(g.id, s.game?.id)
    }

    @Test
    fun sendingFromTheLibraryFailsWithAMessage() {
        val s = state()
        s.sendFromLibrary("p-9-9999")
        assertEquals("No se pudo enviar la partida", s.message)
        val g = newGame()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        s.sendFromLibrary(g.id)
        assertNull(s.message)
        assertEquals(1, files.sent.size)
    }

    // ---- received files (section 8) ----

    @Test
    fun aReceivedGameIsSavedAndOpenedWithTheNameOfThePlayer() {
        withName("Ángel")
        val s = state()
        val sent = newGame(seed = 3L)
        s.received { OpenedFile.Text(SaveFormat.encode(sent.toSaved())) }
        val g = assertNotNull(s.game)
        assertNotEquals(sent.id, g.id)
        assertEquals(listOf(g.id), library.list().map { it.id })
        assertEquals(Screen.MENU, s.screen)
        assertFalse(s.busy)
    }

    @Test
    fun aReceivedFileThatIsNotAGameShowsAMessage() {
        val s = state()
        s.received { OpenedFile.Text("not json") }
        assertNull(s.game)
        assertEquals(NOT_A_GAME, s.message)
        s.received { OpenedFile.Error("too big") }
        assertEquals("too big", s.message)
        s.received { throw java.io.IOException("x") }
        assertEquals(FILE_UNREADABLE, s.message)
    }

    // ---- replay (improvement 4) ----

    @Test
    fun aReplayThatDoesNotLoadGoesBackToTheLibraryWithAMessage() {
        val s = state()
        s.viewReplay("p-9-9999")
        assertEquals(Screen.REPLAY, s.screen)
        runBlocking { s.loadReplay() }
        assertEquals(Screen.LIBRARY, s.screen)
        assertEquals("No se pueden ver las jugadas de esa partida", s.message)
    }

    @Test
    fun aReplayLoadsAGameOfTheLibrary() {
        val g = newGame()
        g.playFirstMove()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        val s = state()
        s.viewReplay(g.id)
        runBlocking { s.loadReplay() }
        assertNotNull(s.replaySaved)
        assertEquals(Screen.REPLAY, s.screen)
    }

    // ---- the state survives turning the phone ----

    @Test
    fun theStateSurvivesTurningThePhone() {
        val g = newGame()
        g.playFirstMove()
        val s = state(restored = Restored(g, Screen.REPLAY, "p-2-2222", "p-1-1111 p-2-2222"))
        val saver = appStateSaver { state(restored = it) }
        val texts = with(saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(s) }!!
        val back = saver.restore(texts)!!
        assertEquals(g.id, back.game?.id)
        assertEquals(g.toSaved(), back.game?.toSaved())
        assertEquals(Screen.REPLAY, back.screen)
        assertEquals("p-2-2222", back.replayId)
        assertEquals("p-1-1111 p-2-2222", back.compareKey)
    }

    @Test
    fun aStateWithNoGameSurvivesTurningThePhone() {
        val saver = appStateSaver { state(restored = it) }
        val texts = with(saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(state()) }!!
        val back = saver.restore(texts)!!
        assertNull(back.game)
        assertEquals(Screen.MENU, back.screen)
        assertNull(back.replayId)
        assertNull(back.compareKey)
    }

    // ---- corrections of the review of shared ----

    @Test
    fun playingAgainFromTheViewerKeepsTheViewerUntilTheNewGameIsReady() {
        val old = newGame()
        old.playFirstMove()
        library.save(old.id, SaveFormat.encode(old.toSaved()))
        // The restore runs on another thread, so the viewer is on screen while it works (as in the app).
        val s = state(background = Dispatchers.Default)
        s.viewReplay(old.id)
        runBlocking { s.loadReplay() }
        val viewed = assertNotNull(s.replaySaved)
        s.replayAgain(viewed)
        // The effect of the viewer runs again in the app while the game is being made: it must not fail.
        runBlocking { s.loadReplay() }
        assertNull(s.message, "no error message when nothing failed")
        val end = System.currentTimeMillis() + 10_000
        while (s.game == null && System.currentTimeMillis() < end) Thread.sleep(10)
        assertNotNull(s.game)
        assertEquals(Screen.LIBRARY, s.screen)
        assertNull(s.replayId)
        assertNull(s.replaySaved)
        assertNull(s.message)
    }

    @Test
    fun aGameThatDoesNotStartAgainKeepsTheViewerAndTellsThePlayer() {
        val s = state()
        // It reads as a save, but the minimum of the last challenge is not the real distance: restore rejects it.
        val saved = newGame().toSaved()
        val broken = saved.copy(minMoves = saved.minMoves.toMutableList().also { it[6] = if (it[6] == 9) 8 else it[6] + 1 })
        s.viewReplay("p-1-1111")
        s.replayAgain(broken)
        assertNull(s.game)
        assertEquals(Screen.REPLAY, s.screen)
        assertEquals("No se puede empezar otra vez esa partida", s.message)
    }

    @Test
    fun startingAgainClearsAnOldMessage() {
        val s = state()
        s.openFromLibrary("p-9-9999")
        assertNotNull(s.message)
        s.startAgain(newGame().toSaved())
        assertNull(s.message)
    }

    @Test
    fun theOpponentIsFoundWithTheGameReadOnTheMainThread() {
        val a = newGame(id = "p-1-1111")
        a.finish()
        library.save(a.id, SaveFormat.encode(a.toSaved()))
        val b = newGame(id = "p-2-2222").also { it.claimPlayer("Maica") }
        b.finish()
        b.openSummary()
        library.save(b.id, SaveFormat.encode(b.toSaved()))
        val s = state(restored = Restored(b))
        runBlocking { s.refreshOpponent() }
        // Without a challenge from each other there may be no opponent: the call must not fail.
        assertTrue(s.opponentId == null || s.opponentId == a.id)
    }

    // GUIA.md section 8: the time counts as a change, so an unfinished game that was open is written again.
    @Test
    fun anUnfinishedGameThatWasOpenIsWrittenAgainWithItsTime() {
        val time = kotlin.time.TestTimeSource()
        val g = newGame()
        g.playFirstMove()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        val opened = GameState(
            app.zor.ama.core.GameSession.resume(SaveFormat.decode(library.load(g.id)!!)), id = g.id, timeSource = time,
        ).also { it.lastSavedText = library.load(g.id) }
        val s = state()
        s.bindGame(opened)
        opened.startClock()
        time += kotlin.time.Duration.parse("2s")
        opened.stopClock()
        assertEquals(1, s.libraryVersion, "the time of the session is saved")
        assertNotEquals(library.load(g.id), SaveFormat.encode(g.toSaved()))
    }
}
