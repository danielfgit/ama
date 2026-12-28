package app.zor.ama

import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.Settings
import app.zor.ama.core.SettingsFormat
import app.zor.ama.core.Solver
import app.zor.ama.core.StatsFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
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

        override fun sendLog(text: String) = true
    }

    private class FailingTextStore : TextStore {
        override fun load(): String? = null
        override fun save(text: String) = throw java.io.IOException("disk full")
        override fun delete() = Unit
    }

    /** A statistics file that exists but cannot be read now (an I/O error, a file locked by another program). */
    private class UnreadableTextStore : TextStore {
        override fun load(): String? = throw java.io.IOException("locked")
        override fun save(text: String) = Unit
        override fun delete() = Unit
    }

    /** A statistics file that cannot be read while it is [locked]. */
    private class LockedTextStore(var text: String?) : TextStore {
        var locked = true
        override fun load(): String? = if (locked) throw java.io.IOException("locked") else text
        override fun save(text: String) { this.text = text }
        override fun delete() { text = null }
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
        scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined),
    ) = AppState(lib, legacy, settingsStore, stats, files, scope, background, restored)

    private fun withName(name: String) = settingsStore.save(SettingsFormat.encode(Settings(playerName = name)))

    private fun newGame(id: String = "p-1-1111", seed: Long = 1L) = GameState(GameSession.start(GameGenerator.generate(seed)), id = id)

    /** Queues the work and runs it only when the test says so, so the state in between can be read. */
    private class ManualDispatcher : CoroutineDispatcher() {
        private val queue = ArrayDeque<Runnable>()
        override fun dispatch(context: CoroutineContext, block: Runnable) { queue.addLast(block) }
        fun runAll() { while (queue.isNotEmpty()) queue.removeFirst().run() }
    }

    @Test
    fun theHelpOpensFromTheMenuAndGoesBackToIt() {
        // GUIA.md section 10, improvements 26 and 27.
        val app = state()
        app.openHelp()
        assertEquals(Screen.HELP, app.screen)
        app.backToMenu()
        assertEquals(Screen.MENU, app.screen)
    }

    @Test
    fun theHelpSurvivesTurningThePhone() {
        val app = state()
        app.openHelp()
        val saver = appStateSaver { state(restored = it) }
        val texts = with(saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(app) }!!
        val again = saver.restore(texts)!!
        assertEquals(Screen.HELP, again.screen)
    }

    @Test
    fun theFirstStepsCanBeSeenAgainFromTheHelp() {
        // GUIA.md section 10, improvements 8 and 27: like the row «Explicación» of the settings.
        settingsStore.save(SettingsFormat.encode(Settings(tutorialSeen = true)))
        val app = state()
        app.openHelp()
        app.showFirstStepsAgain()
        assertFalse(app.settings.tutorialSeen)
        assertFalse(SettingsFormat.decode(settingsStore.load()!!).tutorialSeen)
        assertEquals(Screen.HELP, app.screen)
    }

    @Test
    fun theMenuKnowsWhileANewGameIsBeingMade() {
        val manual = ManualDispatcher()
        val s = state(scope = CoroutineScope(manual))
        s.newGame()
        assertTrue(s.busy)
        assertTrue(s.creatingGame, "the hourglass may show while the game is made")
        manual.runAll()
        assertFalse(s.creatingGame)
        assertFalse(s.busy)
        assertNotNull(s.game)
    }

    @Test
    fun aGameMadeWithPersonalizadoOnIsSavedAsCustom() {
        // GUIA.md section 10, improvement 11: such a game never counts for the medals, even with the values of its level.
        settingsStore.save(SettingsFormat.encode(Settings(custom = true)))
        val on = state().also { it.newGame() }
        assertTrue(on.game!!.toSaved().custom)
        settingsStore.save(SettingsFormat.encode(Settings(custom = false)))
        val off = state().also { it.newGame() }
        assertFalse(off.game!!.toSaved().custom)
    }

    @Test
    fun turningThePhoneWhileAGameIsMadeStillMakesIt() {
        // GUIA.md section 10, improvement 29: the activity is built again and the work of the old one never ends.
        val old = state(scope = CoroutineScope(ManualDispatcher()))
        old.newGame()
        val saver = appStateSaver { state(restored = it) }
        val texts = with(saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(old) }!!
        val back = saver.restore(texts)!!
        back.resumeCreation()
        assertNotNull(back.game)
        assertFalse(back.creatingGame)
    }

    @Test
    fun turningThePhoneInTheMenuMakesNoGame() {
        val saver = appStateSaver { state(restored = it) }
        val texts = with(saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(state()) }!!
        val back = saver.restore(texts)!!
        back.resumeCreation()
        assertNull(back.game)
    }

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
        assertEquals(1, s.libraryState.version)
    }

    @Test
    fun aGameWhoseTextIsInTheLibraryIsNotWrittenAgain() {
        val s = state()
        val g = newGame()
        g.playFirstMove()
        s.saveGame(g)
        val version = s.libraryState.version
        s.saveGame(g)
        assertEquals(version, s.libraryState.version)
        g.undo()
        s.saveGame(g)
        assertEquals(version + 1, s.libraryState.version)
    }

    @Test
    fun aFailedSaveTellsThePlayer() {
        val s = state(lib = FailingLibrary())
        val g = newGame()
        g.playFirstMove()
        s.saveGame(g)
        assertEquals("No se pudo guardar la partida", g.notice)
        assertEquals(0, s.libraryState.version)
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

    @Test
    fun aFinishedGameNeverErasesStatisticsThatCouldNotBeRead() {
        // GUIA.md section 10, improvement 21: the medals and the prizes come from this file.
        state().recordFinished(newGame("p-1-1111", 1L).also { it.finish() })
        val store = LockedTextStore(statsStore.text)
        val before = store.text
        val s = state(stats = store)
        val second = newGame("p-2-2222", 2L).also { it.finish() }
        s.recordFinished(second)
        assertEquals(before, store.text, "the games of before are still in the file")
        assertEquals("No se pudieron guardar las estadísticas", second.notice)
        store.locked = false
        s.recordFinished(newGame("p-3-3333", 3L).also { it.finish() })
        assertEquals(listOf("p-1-1111", "p-2-2222", "p-3-3333"), StatsFormat.decode(store.text!!).records.map { it.gameId })
    }

    @Test
    fun aGameLostByTimeAndPlayedAgainIsRepeated() {
        // GUIA.md section 10, improvement 11: the player already knows the challenges, so it gives no medals and no stars.
        val s = state()
        val time = TestTimeSource()
        val lost = GameState(GameSession.start(GameGenerator.generate(5L), TimeLimit.NORMAL), id = "p-1-1111", timeSource = time)
        s.bindGame(lost)
        val move = Solver.solve(lost.board, lost.challenge.target)!!.moves.first()
        lost.onTap(move.from); lost.onTap(move.to)
        lost.startClock()
        time += timeLimitMillis(lost.challenge.minMoves, TimeLimit.NORMAL).milliseconds
        lost.tick()
        assertTrue(lost.lost)
        s.recordFinished(newGame("p-2-2222", 5L).also { it.finish() })
        assertEquals(listOf<Boolean?>(false, true), s.stats.records.sortedBy { it.gameId }.map { it.repeated })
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
        assertNull(s.libraryState.cards)
        runBlocking { s.libraryState.refreshCards() }
        assertEquals(emptyList(), s.libraryState.cards)
        s.backToMenu()
        assertEquals(Screen.MENU, s.screen)
    }

    @Test
    fun deletingAGameRaisesTheLibraryVersion() {
        library.save("p-1-1111", SaveFormat.encode(newGame().toSaved()))
        val s = state()
        s.delete("p-1-1111")
        assertTrue(library.list().isEmpty())
        assertEquals(1, s.libraryState.version)
    }

    @Test
    fun changingSettingsSavesThemAndAFailureShowsAMessage() {
        val s = state()
        s.changeSettings(Settings(lightMode = true))
        assertTrue(s.settings.lightMode)
        assertNull(s.message)
        assertTrue(SettingsFormat.decode(settingsStore.text!!).lightMode)

        val failing = AppState(library, legacy, FailingTextStore(), statsStore, files, CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined)
        failing.changeSettings(Settings(lightMode = true))
        assertTrue(failing.settings.lightMode, "the option works until the app closes")
        assertEquals("No se pudieron guardar los ajustes", failing.message)
        failing.openSettings()
        failing.leaveSettings()
        assertNull(failing.message)
        assertEquals(Screen.MENU, failing.screen)
    }

    @Test
    fun continueOpensTheNewestUnfinishedGame() {
        val g = newGame()
        g.playFirstMove()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        val s = state()
        assertNull(s.libraryState.continueId, "the library is not read on the main thread when the app starts")
        runBlocking { s.libraryState.refreshContinue() }
        assertEquals(g.id, s.libraryState.continueId)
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
    fun aNewGameUsesNoLockedVariant() {
        // GUIA.md section 10, improvement 32: the new game takes the default, and so do the saved settings.
        val s = state()
        val chosen = s.settings.copy(boardSize = 4, holes = 2, pawns = true, blind = true)
        s.changeSettings(chosen)
        s.newGame()
        val locked = assertNotNull(s.game)
        assertEquals(3, locked.side)
        assertFalse(locked.blind)
        assertEquals(Settings(), s.settings)
        s.closeGame()
        s.changeSettings(chosen.copy(unlockAll = true))
        s.newGame()
        val open = assertNotNull(s.game)
        assertEquals(4, open.side)
        assertTrue(open.blind)
    }

    @Test
    fun turningAbrirTodoOffSavesTheLockedVariantsAtTheirDefaults() {
        // GUIA.md section 10, improvement 32: "Ningún premio se elige ni se activa solo".
        val s = state()
        s.changeSettings(Settings(unlockAll = true, boardSize = 4, blind = true, lightMode = true))
        assertEquals(4, s.settings.boardSize)
        s.changeSettings(s.settings.copy(unlockAll = false))
        assertEquals(Settings(lightMode = true), s.settings)
        assertEquals(Settings(lightMode = true), SettingsFormat.decode(settingsStore.load()!!))
    }

    @Test
    fun settingsOfAnOlderVersionWithALockedVariantAreSavedAtTheDefault() {
        // GUIA.md section 10, improvement 32: settings saved before the journey locked the variants.
        settingsStore.save(SettingsFormat.encode(Settings(boardSize = 4, pawns = true, playerName = "Ana")))
        val s = state()
        assertEquals(Settings(playerName = "Ana"), s.settings)
        assertEquals(Settings(playerName = "Ana"), SettingsFormat.decode(settingsStore.load()!!))
    }

    @Test
    fun anUnreadableStatsFileDoesNotEraseTheChosenVariants() {
        // Review of 1-12-2026, finding 7: a read that fails gives 0 stars, which is not the journey of the player.
        val chosen = Settings(boardSize = 4, holes = 2, playerName = "Ana")
        settingsStore.save(SettingsFormat.encode(chosen))
        val before = settingsStore.load()
        val s = state(stats = UnreadableTextStore())
        assertEquals(chosen, s.settings)
        assertEquals(before, settingsStore.load(), "the settings file is not written at the start")
        // A change in the same session does not erase them either.
        s.changeSettings(s.settings.copy(lightMode = true))
        assertEquals(chosen.copy(lightMode = true), SettingsFormat.decode(settingsStore.load()!!))
    }

    @Test
    fun aMissingStatsFileStillSavesTheLockedVariantsAtTheirDefaults() {
        // GUIA.md section 10, improvement 32: no file is no stars, not an error.
        settingsStore.save(SettingsFormat.encode(Settings(boardSize = 4, holes = 2)))
        assertNull(statsStore.load())
        assertEquals(Settings(), state().settings)
    }

    @Test
    fun leavingTheGameWhileItIsPlayedAgainDoesNotOpenAnotherGame() {
        // Review of 1-12-2026, finding 3: "Jugar otra vez" and then "Volver" before the new game is ready.
        val manual = ManualDispatcher()
        val s = state(restored = Restored(game = newGame()), scope = CoroutineScope(manual), background = manual)
        s.startAgain(assertNotNull(s.game).toSaved())
        assertTrue(s.busy)
        s.closeGame()
        manual.runAll()
        assertNull(s.game, "no game comes out of nowhere over the menu")
        assertFalse(s.busy)
    }

    @Test
    fun leavingMisPartidasWhileAGameOpensDropsIt() {
        val g = newGame()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        for (ask in listOf<(AppState) -> Unit>({ it.openFromLibrary(g.id) }, { it.againFromLibrary(g.id) })) {
            val queue = QueueDispatcher()
            val s = state(background = queue)
            s.openLibrary()
            queue.immediate = false
            ask(s)
            assertTrue(s.busy)
            s.backToMenu()
            queue.runAll()
            assertNull(s.game, "no game comes out of nowhere over the menu")
            assertFalse(s.busy)
        }
    }

    @Test
    fun leavingMisPartidasDoesNotCancelAReceivedFile() {
        val queue = QueueDispatcher()
        val s = state(background = queue)
        s.openLibrary()
        queue.immediate = false
        s.received { received(seed = 3L) }
        s.backToMenu()
        queue.runAll()
        assertNotNull(s.game)
    }

    @Test
    fun aGamePlayedAgainOpensWhenThePlayerStays() {
        val manual = ManualDispatcher()
        val s = state(restored = Restored(game = newGame()), scope = CoroutineScope(manual), background = manual)
        s.startAgain(assertNotNull(s.game).toSaved())
        manual.runAll()
        assertNotNull(s.game)
        assertFalse(s.busy)
    }

    @Test
    fun theDailyGameIsNeverBlind() {
        // GUIA.md section 10, improvement 30: "El reto del día nunca es a ciegas", even with the option on.
        val s = state()
        s.changeSettings(s.settings.copy(blind = true, unlockAll = true))
        s.daily()
        assertFalse(assertNotNull(s.game).blind)
        s.closeGame()
        s.newGame()
        assertTrue(assertNotNull(s.game).blind)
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
        val sent = newGame(seed = 3L).toSaved().asChallenge("Maica")
        s.received { OpenedFile.Text(SaveFormat.encode(sent)) }
        val g = assertNotNull(s.game)
        assertEquals("Ángel", g.toSaved().player, "who opens a challenge puts their name on it")
        assertEquals("Maica", g.toSaved().challengeFrom)
        assertEquals(listOf(g.id), library.list().map { it.id })
        assertEquals("Ángel", SaveFormat.decode(library.load(g.id)!!).player, "the name is saved with the game")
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
        assertNotNull(s.replay.saved)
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
        assertEquals("p-2-2222", back.replay.id)
        assertEquals("p-1-1111 p-2-2222", back.compare.key)
    }

    @Test
    fun aStateWithNoGameSurvivesTurningThePhone() {
        val saver = appStateSaver { state(restored = it) }
        val texts = with(saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(state()) }!!
        val back = saver.restore(texts)!!
        assertNull(back.game)
        assertEquals(Screen.MENU, back.screen)
        assertNull(back.replay.id)
        assertNull(back.compare.key)
    }

    // ---- corrections of the review of shared ----

    @Test
    fun playingAgainFromTheViewerKeepsTheViewerUntilTheNewGameIsReady() {
        val old = newGame()
        old.playFirstMove()
        library.save(old.id, SaveFormat.encode(old.toSaved()))
        // The restore waits in a queue, so the viewer is on screen while it works (as in the app) and no thread races.
        val queue = QueueDispatcher()
        val s = state(background = queue)
        s.viewReplay(old.id)
        runBlocking { s.loadReplay() }
        val viewed = assertNotNull(s.replay.saved)
        queue.immediate = false
        s.replayAgain(viewed)
        // The effect of the viewer runs again in the app while the game is being made: it must not fail.
        CoroutineScope(Dispatchers.Unconfined).launch { s.loadReplay() }
        queue.runLast()
        assertNull(s.message, "no error message when nothing failed")
        assertNull(s.game, "the new game is not ready yet")
        assertEquals(Screen.REPLAY, s.screen)
        assertNotNull(s.replay.saved)
        queue.runAll()
        assertNotNull(s.game)
        assertEquals(Screen.LIBRARY, s.screen)
        assertNull(s.replay.id)
        assertNull(s.replay.saved)
        assertNull(s.message)
        assertFalse(s.busy)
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
        val b = newGame(id = "p-2-2222")
        b.finish()
        b.openSummary()
        library.save(b.id, SaveFormat.encode(b.toSaved()))
        val s = state(restored = Restored(b))
        runBlocking { s.refreshOpponent() }
        // The same challenges, both finished: the other game is the opponent.
        assertEquals(a.id, s.opponentId)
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
        assertEquals(1, s.libraryState.version, "the time of the session is saved")
        assertNotEquals(library.load(g.id), SaveFormat.encode(g.toSaved()))
    }

    // ---- Review findings of version 2.1.4 ----

    /** A library whose files cannot be read (an I/O error, not a bad text). */
    private class UnreadableLibrary(private val inner: GameLibrary = MemoryGameLibrary()) : GameLibrary by inner {
        var readable = false
        override fun load(id: String): String? = if (readable) inner.load(id) else throw java.io.IOException("no permission")
    }

    /** Runs nothing until the test says so, to stop an operation halfway. */
    private class QueueDispatcher : kotlinx.coroutines.CoroutineDispatcher() {
        val queue = ArrayDeque<Runnable>()
        var immediate = true
        override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) { if (immediate) block.run() else queue.add(block) }
        fun runAll() { while (queue.isNotEmpty()) queue.removeFirst().run() }
        fun runLast() { queue.removeLast().run() }
    }

    @Test
    fun aLibraryFileThatCannotBeReadNeverBreaksTheApp() {
        val g = newGame()
        val lib = UnreadableLibrary().also { it.save(g.id, SaveFormat.encode(g.toSaved())) }
        val s = state(lib = lib, restored = Restored())
        s.openFromLibrary(g.id)
        assertEquals("La partida guardada no se puede abrir", s.message)
        assertFalse(s.busy)
        s.againFromLibrary(g.id)
        assertEquals("La partida guardada no se puede abrir", s.message)
        s.challengeFromLibrary(g.id)
        assertEquals("La partida guardada no se puede abrir", s.message)
        s.sendFromLibrary(g.id)
        assertEquals("No se pudo enviar la partida", s.message)
        assertFalse(s.busy)
        // "Continuar" knows the game (it was readable when the app started) and then the file cannot be read.
        lib.readable = true
        runBlocking { s.libraryState.refreshContinue() }
        assertEquals(g.id, s.libraryState.continueId)
        lib.readable = false
        s.continueGame()
        assertEquals("La partida guardada no se puede abrir", s.message)
        assertFalse(s.busy)
        assertNull(s.game)
    }

    @Test
    fun playingAgainReportsAFailureWhereThePlayerIs() {
        val s = state()
        val ok = newGame().toSaved()
        val broken = ok.copy(minMoves = ok.minMoves.toMutableList().also { it[6] = if (it[6] == 9) 8 else it[6] + 1 })
        var told: String? = null
        s.startAgain(broken) { told = it }
        assertEquals("No se puede empezar otra vez esa partida", told)
        assertNull(s.message, "the notice goes where the caller says, not to the menu")
        assertNull(s.game)
    }

    @Test
    fun aMessageBelongsToTheScreenWhereItAppeared() {
        val s = state()
        s.openSettings()
        s.received { OpenedFile.Text("not json") }
        assertEquals(Screen.SETTINGS, s.screen)
        assertEquals(NOT_A_GAME, s.message)
        s.leaveSettings()
        assertNull(s.message, "leaving the screen clears its message")
    }

    @Test
    fun leavingTheViewerWhileAGameIsStartingCancelsIt() {
        val queue = QueueDispatcher()
        val g = newGame(seed = 5L)
        g.playFirstMove()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        val s = state(background = queue)
        s.viewReplay(g.id)
        runBlocking { s.loadReplay() }
        assertNotNull(s.replay.saved)
        queue.immediate = false
        s.replayAgain(s.replay.saved!!)
        assertTrue(s.busy)
        s.replayBack()
        queue.runAll()
        assertNull(s.game, "the player left: no game appears out of nowhere")
        assertFalse(s.busy)
        assertEquals(Screen.LIBRARY, s.screen)
    }

    @Test
    fun aReceivedFileClosesTheComparisonAndTheViewer() {
        val a = newGame(id = "p-1-1111", seed = 1L).also { it.finish() }
        val b = newGame(id = "p-2-2222", seed = 1L).also { it.finish() }
        library.save(a.id, SaveFormat.encode(a.toSaved()))
        library.save(b.id, SaveFormat.encode(b.toSaved()))
        val s = state()
        s.viewReplay(a.id)
        runBlocking { s.loadReplay() }
        assertNotNull(s.replay.saved)
        s.compareFromLibrary(a.id, b.id)
        assertNotNull(s.compare.key)
        s.received { OpenedFile.Text(SaveFormat.encode(newGame(seed = 3L).toSaved())) }
        assertNull(s.compare.key)
        assertNull(s.compare.comparison)
        assertNull(s.replay.id)
        assertNull(s.replay.saved)
        assertNotNull(s.game)
        assertEquals(Screen.MENU, s.screen)
    }

    @Test
    fun aGameThatFailedToSaveIsStillUnsavedAfterTurningThePhone() {
        val g = newGame()
        val s = state(lib = FailingLibrary(), restored = Restored(game = g))
        g.playFirstMove()
        s.saveGame(g)
        assertNull(g.lastSavedText, "the save failed")
        with(appStateSaver { AppState(library, legacy, settingsStore, statsStore, files, CoroutineScope(Dispatchers.Unconfined), initial = it) }) {
            val texts = androidx.compose.runtime.saveable.SaverScope { true }.save(s)!!
            val restored = restore(texts)!!
            assertNotNull(restored.game)
            assertNull(restored.game!!.lastSavedText, "it must be written again")
        }
    }

    // ---- Review findings of version 2.1.6: one operation at a time ----

    private fun received(seed: Long) = OpenedFile.Text(SaveFormat.encode(newGame(seed = seed).toSaved()))

    @Test
    fun aFileThatArrivesWhileAGameIsBeingCreatedWins() {
        val queue = QueueDispatcher()
        val s = state(background = queue)
        queue.immediate = false
        s.newGame()
        assertTrue(s.busy)
        s.received { received(seed = 3L) }
        // The file is dealt with first and the older operation ends late: it must not replace the file.
        queue.runLast()
        queue.runAll()
        val g = assertNotNull(s.game)
        assertEquals(newGame(seed = 3L).toSaved().seed, g.toSaved().seed, "the received game, not the new one")
        assertEquals(listOf(g.id), library.list().map { it.id })
        assertFalse(s.busy)
    }

    @Test
    fun theNewestOperationCancelsTheOneBefore() {
        val g = newGame()
        library.save(g.id, SaveFormat.encode(g.toSaved()))
        val queue = QueueDispatcher()
        val s = state(background = queue)
        queue.immediate = false
        s.openFromLibrary(g.id)
        s.newGame()
        assertEquals(2, queue.queue.size)
        // The newest ends first and the older one ends late: its result is dropped.
        queue.runLast()
        queue.runAll()
        assertNotEquals(g.id, s.game?.id, "only the newest result is used")
        assertFalse(s.busy)
    }

    @Test
    fun playingAgainTwiceFromTheViewerStartsOneGame() {
        val old = newGame(seed = 5L)
        old.playFirstMove()
        library.save(old.id, SaveFormat.encode(old.toSaved()))
        val queue = QueueDispatcher()
        val s = state(background = queue)
        s.viewReplay(old.id)
        runBlocking { s.loadReplay() }
        val viewed = assertNotNull(s.replay.saved)
        queue.immediate = false
        s.replayAgain(viewed)
        s.replayAgain(viewed)
        assertEquals(1, queue.queue.size, "the second tap does nothing while the first game is being made")
        queue.runAll()
        assertNotNull(s.game)
    }

    @Test
    fun leavingTheViewerDoesNotCancelAReceivedFile() {
        val old = newGame(seed = 5L)
        old.playFirstMove()
        library.save(old.id, SaveFormat.encode(old.toSaved()))
        val queue = QueueDispatcher()
        val s = state(background = queue)
        s.viewReplay(old.id)
        runBlocking { s.loadReplay() }
        queue.immediate = false
        s.replayAgain(assertNotNull(s.replay.saved))
        s.received { received(seed = 3L) }
        s.replayBack()
        assertTrue(s.busy, "the received file is still being read")
        queue.runAll()
        assertEquals(newGame(seed = 3L).toSaved().seed, s.game?.toSaved()?.seed)
        assertFalse(s.busy)
    }

    // ---- Review findings of version 2.1.6: received files ----

    @Test
    fun aSaveThatFailsInAnUnexpectedWayIsNotAGame() {
        val result = readReceived({ OpenedFile.Text("{}") }, open = { _, _ -> throw IllegalStateException("not a save error") })
        assertEquals(NOT_A_GAME, (result as Received.Failed).message)
    }

    @Test
    fun aReceivedFileIsFlaggedAsHandledOnlyWhenItIsDealtWith() {
        val s = state()
        var handled = 0
        s.received(onHandled = { handled++ }) { OpenedFile.Text("not json") }
        assertEquals(1, handled, "a file that fails is dealt with")
        s.received(onHandled = { handled++ }) { received(seed = 3L) }
        assertEquals(2, handled)

        // The phone turns while the file is read: the scope dies and the file is not forgotten.
        val job = Job()
        val queue = QueueDispatcher()
        val turning = state(background = queue, scope = CoroutineScope(Dispatchers.Unconfined + job))
        queue.immediate = false
        turning.received(onHandled = { handled++ }) { received(seed = 4L) }
        job.cancel()
        queue.runAll()
        assertEquals(2, handled)
        assertNull(turning.game)
        assertFalse(turning.busy)
    }
}
