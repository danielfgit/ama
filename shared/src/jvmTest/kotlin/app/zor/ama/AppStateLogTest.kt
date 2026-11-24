package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.LogLevel
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.Settings
import app.zor.ama.core.SettingsFormat
import app.zor.ama.core.Solver
import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/** GUIA.md section 10, improvement 25: what the app writes in the error log, and what it never writes. */
class AppStateLogTest {
    private class FakeFiles(var sendResult: Boolean = true) : GameFiles {
        val sent = mutableListOf<String>()

        override fun send(text: String): Boolean {
            sent += text
            return sendResult
        }

        override fun open() = Unit

        override fun shareText(text: String) = ShareResult.SHARED

        override fun sendLog(text: String) = true
    }

    private class FailingStore(private val failOnLoad: Boolean = false) : TextStore {
        override fun load(): String? = if (failOnLoad) throw java.io.IOException("secret path /home/Maica") else null
        override fun save(text: String) = throw java.io.IOException("disk full for Maica")
        override fun delete() = Unit
    }

    private class FailingLibrary(private val inner: GameLibrary = MemoryGameLibrary()) : GameLibrary by inner {
        override fun save(id: String, text: String) = throw java.io.IOException("disk full for Maica")
    }

    private val time = "T"
    private val log = MemoryAppLog { time }
    private val library = MemoryGameLibrary()
    private val settingsStore = MemoryTextStore()
    private val statsStore = MemoryTextStore()
    private val files = FakeFiles()

    private fun state(
        lib: GameLibrary = library,
        settings: TextStore = settingsStore,
        stats: TextStore = statsStore,
    ) = AppState(
        lib, MemoryTextStore(), settings, stats, files, CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined, log = log,
    )

    private fun setLevel(level: LogLevel) = settingsStore.save(SettingsFormat.encode(Settings(logLevel = level)))

    private fun newGame(id: String = "p-1-1111", seed: Long = 1L) = GameState(GameSession.start(GameGenerator.generate(seed)), id = id)

    private fun GameState.finish() {
        var guard = 0
        while (!finished && guard++ < 50) {
            repeat(challenge.minMoves) { hint() }
            if (status == GameStatus.CHALLENGE_SOLVED) next()
        }
        assertTrue(finished)
    }

    private fun lines() = log.read().lines().filter { it.startsWith("$time ") }

    // ---- The level and the size come from the settings ----

    @Test
    fun theSettingsFileSetsTheLevelOfTheLogAtStart() {
        setLevel(LogLevel.DEBUG)
        state()
        log.debug("won")
        assertEquals(1, lines().size)
    }

    @Test
    fun withTheDefaultLevelOnlyErrorsAreWritten() {
        state()
        log.debug("won"); log.info("medal")
        assertEquals("", log.read())
    }

    @Test
    fun changingTheSettingsChangesTheLevelAtOnce() {
        val s = state()
        s.changeSettings(s.settings.copy(logLevel = LogLevel.INFO))
        log.info("medal"); log.debug("won")
        assertEquals(1, lines().size)
    }

    // ---- ERROR: the failures ----

    @Test
    fun aFailedGameSaveIsLoggedWithoutItsMessage() {
        val s = state(lib = FailingLibrary())
        val g = newGame()
        s.bindGame(g)
        val move = Solver.solve(g.board, g.challenge.target)!!.moves.first()
        g.onTap(move.from); g.onTap(move.to)
        assertEquals("$time ERROR save-game java.io.IOException", lines().first())
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aFailedStatisticsSaveIsLogged() {
        val s = state(stats = FailingStore())
        val g = newGame()
        g.finish()
        s.recordFinished(g)
        assertTrue(lines().any { it == "$time ERROR save-stats java.io.IOException" })
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aFailedSettingsSaveIsLogged() {
        val s = state(settings = FailingStore())
        s.changeSettings(s.settings.copy(sound = false))
        assertTrue(lines().any { it == "$time ERROR save-settings java.io.IOException" })
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aSettingsFileThatCannotBeReadIsLogged() {
        state(settings = FailingStore(failOnLoad = true))
        assertTrue(lines().any { it == "$time ERROR read-settings java.io.IOException" })
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aSavedGameThatDoesNotOpenIsLoggedWithTheClassOfTheError() {
        library.save("p-9-9999", """{"secret": "Maica"}""")
        val s = state()
        s.openFromLibrary("p-9-9999")
        assertEquals("La partida guardada no se puede abrir", s.message)
        assertTrue(lines().any { it == "$time ERROR open-saved app.zor.ama.core.SaveException" }, log.read())
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aReceivedFileThatIsNotAGameIsLoggedWithoutItsContent() {
        val s = state()
        s.received { OpenedFile.Text("""{"player": "Maica"}""") }
        assertEquals(NOT_A_GAME, s.message)
        assertTrue(lines().any { it.startsWith("$time ERROR receive-file app.zor.ama.core.SaveException") }, log.read())
        assertFalse("Maica" in log.read())
    }

    @Test
    fun noErrorMeansNoLine() {
        val s = state()
        val g = newGame()
        s.saveGame(g, force = true)
        s.changeSettings(s.settings.copy(sound = false))
        assertEquals("", log.read())
    }

    // ---- INFO: medals and challenges ----

    @Test
    fun aMedalIsLoggedAtInfoLevel() {
        setLevel(LogLevel.INFO)
        val s = state()
        val g = newGame()
        g.finish()
        s.recordFinished(g)
        val expected = s.stats.medalsEarnedBy(g.id).map { "$time INFO medal ${it.id}" }
        assertTrue(expected.isNotEmpty(), "a first game gives at least one medal")
        assertEquals(expected.toSet(), lines().filter { " medal " in it }.toSet())
        assertTrue(lines().none { " DEBUG " in it }, "no DEBUG at INFO level")
    }

    @Test
    fun aMedalIsNotLoggedAtErrorLevel() {
        val s = state()
        val g = newGame()
        g.finish()
        s.recordFinished(g)
        assertEquals("", log.read())
    }

    @Test
    fun aSentChallengeIsLoggedWithItsSeedAndWithoutTheName() {
        setLevel(LogLevel.INFO)
        settingsStore.save(SettingsFormat.encode(Settings(playerName = "Maica", logLevel = LogLevel.INFO)))
        val s = state()
        s.sendChallenge(newGame(seed = 7L).toSaved()) {}
        assertEquals(listOf("$time INFO challenge-sent seed=7"), lines())
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aChallengeThatCannotBeSentIsNotLoggedAsSent() {
        settingsStore.save(SettingsFormat.encode(Settings(playerName = "Maica", logLevel = LogLevel.INFO)))
        files.sendResult = false
        val s = state()
        s.sendChallenge(newGame(seed = 7L).toSaved()) {}
        assertTrue(lines().none { "challenge-sent" in it })
    }

    @Test
    fun aReceivedChallengeIsLoggedWithItsSeedAndWithoutTheNames() {
        settingsStore.save(SettingsFormat.encode(Settings(playerName = "Angel", logLevel = LogLevel.INFO)))
        val s = state()
        val sent = newGame(seed = 3L).toSaved().asChallenge("Maica")
        s.received { OpenedFile.Text(SaveFormat.encode(sent)) }
        assertEquals(listOf("$time INFO challenge-received seed=3"), lines())
        assertFalse("Maica" in log.read() || "Angel" in log.read())
    }

    @Test
    fun aReceivedGameThatIsNotAChallengeIsNotLogged() {
        settingsStore.save(SettingsFormat.encode(Settings(logLevel = LogLevel.INFO)))
        val s = state()
        s.received { OpenedFile.Text(SaveFormat.encode(newGame(seed = 3L).toSaved())) }
        assertEquals("", log.read())
    }

    // ---- DEBUG: a game won or lost ----

    @Test
    fun aWonGameIsLoggedAtDebugLevelWithItsFiguresAndNoName() {
        settingsStore.save(SettingsFormat.encode(Settings(playerName = "Maica", logLevel = LogLevel.DEBUG)))
        val s = state()
        val g = newGame(seed = 1L)
        g.finish()
        s.recordFinished(g)
        val won = lines().single { " DEBUG won" in it }
        assertTrue(Regex("""T DEBUG won seed=1 level=\S+ challenges=7 moves=\d+ min=\d+ hints=\d+ time=\d+""").matches(won), won)
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aWonGameIsNotLoggedAtInfoLevel() {
        setLevel(LogLevel.INFO)
        val s = state()
        val g = newGame()
        g.finish()
        s.recordFinished(g)
        assertTrue(lines().none { " DEBUG " in it })
    }

    @Test
    fun aGameCountedTwiceIsLoggedOnce() {
        setLevel(LogLevel.DEBUG)
        val s = state()
        val g = newGame()
        g.finish()
        s.recordFinished(g)
        s.recordFinished(g)
        assertEquals(1, lines().count { " DEBUG won" in it })
    }

    @Test
    fun aGameLostByTimeIsLoggedAsLostAtDebugLevel() {
        settingsStore.save(SettingsFormat.encode(Settings(playerName = "Maica", logLevel = LogLevel.DEBUG)))
        val s = state()
        val time = TestTimeSource()
        val g = GameState(GameSession.start(GameGenerator.generate(5L), TimeLimit.NORMAL), id = "p-2-2222", timeSource = time)
        s.bindGame(g)
        // A move first: a game lost before its first event is not saved, so it is not counted either.
        val move = Solver.solve(g.board, g.challenge.target)!!.moves.first()
        g.onTap(move.from); g.onTap(move.to)
        g.startClock()
        time += timeLimitMillis(g.challenge.minMoves, TimeLimit.NORMAL).milliseconds
        g.tick()
        assertTrue(g.lost)
        val lost = lines().single { " DEBUG lost" in it }
        assertTrue(Regex("""T DEBUG lost seed=5 level=\S+ challenges=7 moves=\d+ min=\d+ hints=\d+ time=\d+""").matches(lost), lost)
        assertFalse("Maica" in log.read())
    }
}
