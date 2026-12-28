package app.zor.ama

import androidx.compose.runtime.saveable.SaverScope
import app.zor.ama.core.DayDate
import app.zor.ama.core.LetterPart
import app.zor.ama.core.LogLevel
import app.zor.ama.core.SlidingPuzzle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvements 33 and 34: the secret corner, its letter and its puzzle, without Compose. */
class SecretStateTest {
    /** Personal files in memory. A missing file throws, like a missing resource. */
    private class FakePersonal(val files: Map<String, ByteArray>) : PersonalFiles {
        override suspend fun read(path: String): ByteArray = files[path] ?: throw IllegalStateException("missing $path")
    }

    /** A log that keeps the event codes of the errors and the text of every entry. */
    private class RecordingLog : AppLog {
        val errors = mutableListOf<String>()
        val texts = mutableListOf<String>()
        override fun configure(level: LogLevel, maxKb: Int) = Unit
        override fun always(event: String, vararg fields: Pair<String, Any?>) { texts += event + fields.toList() }
        override fun debug(event: String, main: String?, vararg fields: Pair<String, Any?>) { texts += event + main + fields.toList() }
        override fun info(event: String, main: String?, vararg fields: Pair<String, Any?>) { texts += event + main + fields.toList() }
        override fun error(event: String, error: Throwable?) { errors += event; texts += event + (error?.let { errorClassName(it) } ?: "") }
        override fun read(): String = texts.joinToString("\n")
        override fun tail(lines: Int): List<String> = texts.takeLast(lines)
        override fun clear() = texts.clear()
    }

    private val jpg = File("../personal-ejemplo/fotos/jardin.jpg").readBytes()

    private fun personal(vararg photos: String, letter: String? = "Hola\n\nAdiós") = FakePersonal(
        buildMap {
            put("fotos.txt", photos.joinToString("\n").encodeToByteArray())
            if (letter != null) put("carta.txt", letter.encodeToByteArray())
            photos.forEach { put("fotos/$it", jpg) }
        },
    )

    private fun state(files: PersonalFiles = personal("a.jpg"), restored: Restored = Restored(), log: AppLog = NoAppLog) = AppState(
        MemoryGameLibrary(), MemoryTextStore(), MemoryTextStore(), MemoryTextStore(), NoGameFiles,
        CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined, restored, log, files,
    )

    private fun AppState.tapTimes(vararg times: Long) = times.forEach { secretTap(it) }

    private fun AppState.taps(count: Int, from: Long = 1000L) = repeat(count) { secretTap(from + it * 300L) }

    @Test
    fun `GUIA 10-33 the halo follows the taps and goes off with a pause or on leaving`() {
        val s = state(personal())
        assertEquals(0, s.secretTapCount)
        s.taps(3)
        assertEquals(3, s.secretTapCount)
        s.secretTapsExpired()
        assertEquals(0, s.secretTapCount)
        s.taps(2, from = 10_000L)
        s.openSettings()
        assertEquals(0, s.secretTapCount)
        s.backToMenu()
        s.taps(7, from = 20_000L)
        assertEquals(Screen.SECRET, s.screen)
        assertEquals(0, s.secretTapCount)
    }

    @Test
    fun `GUIA 10-33 seven taps on the dedication open the secret corner`() {
        val s = state()
        s.taps(6)
        assertEquals(Screen.MENU, s.screen)
        s.secretTap(1000L + 6 * 300L)
        assertEquals(Screen.SECRET, s.screen)
    }

    @Test
    fun `GUIA 10-33 a pause of more than 2 s starts the count again`() {
        val s = state()
        s.tapTimes(1000, 1300, 1600, 1900, 2200, 2500, 4501)
        assertEquals(Screen.MENU, s.screen)
    }

    @Test
    fun `GUIA 10-33 leaving the menu forgets the taps`() {
        val s = state()
        s.taps(6)
        s.openSettings()
        s.leaveSettings()
        s.secretTap(3000L)
        assertEquals(Screen.MENU, s.screen)
    }

    @Test
    fun `GUIA 10-33 turning the phone forgets the taps`() {
        val old = state()
        old.taps(6)
        val back = turn(old)
        back.secretTap(1000L + 6 * 300L)
        assertEquals(Screen.MENU, back.screen)
    }

    @Test
    fun `GUIA 10-33 back from the corner goes to the menu, and from the letter to the corner`() {
        val s = state()
        s.taps(7)
        s.openLetter()
        assertEquals(Screen.LETTER, s.screen)
        s.backToSecret()
        assertEquals(Screen.SECRET, s.screen)
        s.backToMenu()
        assertEquals(Screen.MENU, s.screen)
    }

    @Test
    fun `GUIA 10-33 the letter has its paragraphs and photos`() = runBlocking {
        val s = state(personal("a.jpg", "b.jpg", letter = "Uno\n\nDos\n\nTres"))
        s.secret.loadLetter()
        val letter = assertIs<LetterState.Ready>(s.secret.letter)
        assertEquals(
            listOf(LetterPart.Paragraph("Uno"), LetterPart.Photo("a.jpg"), LetterPart.Paragraph("Dos"), LetterPart.Photo("b.jpg"), LetterPart.Paragraph("Tres")),
            letter.parts,
        )
        assertIs<PhotoState.Ready>(s.secret.loadPhoto("a.jpg"))
        Unit
    }

    @Test
    fun `GUIA 10-33 a missing or empty letter cannot be opened and the log has only the code`() = runBlocking {
        val log = RecordingLog()
        val missing = state(personal("a.jpg", letter = null), log = log)
        missing.secret.loadLetter()
        assertEquals(LetterState.Failed, missing.secret.letter)
        assertEquals(listOf(LogEvent.READ_PERSONAL), log.errors)
        assertFalse(log.read().contains("carta"), "the log names a file: ${log.read()}")
        val empty = state(personal("a.jpg", letter = "  \n\n "))
        empty.secret.loadLetter()
        assertEquals(LetterState.Failed, empty.secret.letter)
    }

    @Test
    fun `GUIA 10-33 a photo that cannot be read is not shown and its name is not logged`() = runBlocking {
        val log = RecordingLog()
        val broken = FakePersonal(mapOf("fotos.txt" to "roto.jpg".encodeToByteArray(), "fotos/roto.jpg" to byteArrayOf(1, 2, 3)))
        val s = state(broken, log = log)
        assertEquals(PhotoState.Failed, s.secret.loadPhoto("roto.jpg"))
        assertEquals(PhotoState.Failed, s.secret.loadPhoto("otra.jpg"))
        assertEquals(listOf(LogEvent.READ_PERSONAL, LogEvent.READ_PERSONAL), log.errors)
        assertFalse(log.read().contains("roto") || log.read().contains("otra"), "the log names a file: ${log.read()}")
    }

    @Test
    fun `GUIA 10-34 without photos the corner says so`() {
        val s = state(personal())
        s.taps(7)
        s.openPuzzle()
        assertEquals(Screen.SECRET, s.screen)
        assertEquals("No hay fotos para el puzle", s.message)
    }

    @Test
    fun `GUIA 10-34 with one photo the puzzle opens at once, shuffled`() {
        val s = state(personal("a.jpg"))
        s.taps(7)
        s.openPuzzle()
        assertEquals(Screen.PUZZLE, s.screen)
        assertEquals("a.jpg", s.secret.photo)
        val puzzle = assertNotNull(s.secret.puzzle)
        assertFalse(puzzle.isSolved)
        assertEquals(0, s.secret.moves)
    }

    @Test
    fun `GUIA 10-34 with several photos the player chooses one`() {
        val s = state(personal("b.jpg", "a.jpg"))
        s.taps(7)
        s.openPuzzle()
        assertEquals(Screen.PUZZLE_PICK, s.screen)
        assertEquals(listOf("a.jpg", "b.jpg"), s.secret.photos)
        s.choosePhoto("b.jpg", seed = 5L)
        assertEquals(Screen.PUZZLE, s.screen)
        assertEquals(SlidingPuzzle.shuffled(5L), s.secret.puzzle)
        s.backToSecret()
        assertEquals(Screen.SECRET, s.screen)
        assertNull(s.secret.puzzle, "leaving the puzzle forgets it")
    }

    @Test
    fun `GUIA 10-34 only a tile next to the hole moves, and each move counts`() {
        val s = state()
        s.choosePhoto("a.jpg", seed = 3L)
        val start = s.secret.puzzle!!
        val far = (1..8).first { !start.canMove(it) }
        assertFalse(s.secret.tap(far))
        assertEquals(start, s.secret.puzzle)
        assertEquals(0, s.secret.moves)
        assertTrue(s.secret.tap(start.moves().first()))
        assertEquals(1, s.secret.moves)
        assertTrue(s.secret.hint())
        assertEquals(2, s.secret.moves, "a hint counts as a move")
    }

    @Test
    fun `GUIA 10-34 the hints solve the puzzle, which then stops`() {
        val s = state()
        s.choosePhoto("a.jpg", seed = 9L)
        val distance = s.secret.puzzle!!.distance
        while (!s.secret.puzzle!!.isSolved) assertTrue(s.secret.hint())
        assertEquals(distance, s.secret.moves)
        assertTrue(s.secret.justSolved)
        assertFalse(s.secret.hint())
        assertFalse(s.secret.tap(s.secret.puzzle!!.moves().first()), "a solved puzzle does not move")
        s.secret.celebrated()
        assertFalse(s.secret.justSolved)
    }

    @Test
    fun `GUIA 10-34 Desordenar gives another shuffle and puts the counter at 0`() {
        val s = state()
        s.choosePhoto("a.jpg", seed = 1L)
        s.secret.hint()
        s.shufflePuzzle(seed = 2L)
        assertEquals(SlidingPuzzle.shuffled(2L), s.secret.puzzle)
        assertEquals(0, s.secret.moves)
        assertEquals("a.jpg", s.secret.photo)
    }

    @Test
    fun `GUIA 10-34 turning the phone keeps the puzzle and its moves`() {
        val old = state()
        old.choosePhoto("a.jpg", seed = 4L)
        old.secret.hint()
        old.secret.hint()
        val back = turn(old)
        assertEquals(Screen.PUZZLE, back.screen)
        assertEquals("a.jpg", back.secret.photo)
        assertEquals(old.secret.puzzle, back.secret.puzzle)
        assertEquals(2, back.secret.moves)
    }

    @Test
    fun `GUIA 10-34 a puzzle screen with no puzzle goes back to the corner`() {
        val s = state(restored = Restored(screen = Screen.PUZZLE))
        assertEquals(Screen.SECRET, s.screen)
    }

    @Test
    fun `GUIA 10-33 the corner never touches the games, the settings or the statistics`() {
        val library = MemoryGameLibrary()
        val stats = MemoryTextStore()
        val s = AppState(library, MemoryTextStore(), MemoryTextStore(), stats, NoGameFiles, CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined, personal = personal("a.jpg"))
        s.taps(7)
        s.openPuzzle()
        while (!s.secret.puzzle!!.isSolved) s.secret.hint()
        assertTrue(library.list().isEmpty())
        assertNull(stats.load())
    }

    private fun dates(text: String?) = FakePersonal(if (text == null) emptyMap() else mapOf("fechas.txt" to text.encodeToByteArray()))

    @Test
    fun `GUIA 10-35 on a date of the file the menu shows its greetings and the confetti falls once`() = runBlocking {
        val s = state(dates("# Fechas\n02-12 ¡Feliz cumpleaños!\n25-12 ¡Feliz Navidad!\n02-12 Segundo texto"))
        s.loadSurprise(DayDate(2026, 12, 2))
        assertEquals(listOf("¡Feliz cumpleaños!", "Segundo texto"), s.greetings)
        assertTrue(s.greetingConfetti)
        s.greetingConfettiDone()
        assertFalse(s.greetingConfetti)
        s.loadSurprise(DayDate(2026, 12, 2))
        assertFalse(s.greetingConfetti, "only once per start of the app")
        assertEquals(2, s.greetings.size)
    }

    @Test
    fun `GUIA 10-35 turning the phone keeps the greeting but not the confetti`() = runBlocking {
        val files = dates("02-12 ¡Hola!")
        val old = state(files)
        old.loadSurprise(DayDate(2026, 12, 2))
        val saver = appStateSaver { state(files, restored = it) }
        val back = saver.restore(with(saver) { SaverScope { true }.save(old) }!!)!!
        back.loadSurprise(DayDate(2026, 12, 2))
        assertEquals(listOf("¡Hola!"), back.greetings)
        assertFalse(back.greetingConfetti)
    }

    @Test
    fun `GUIA 10-35 another day, no file or no date gives no surprise`() = runBlocking {
        val other = state(dates("25-12 ¡Feliz Navidad!"))
        other.loadSurprise(DayDate(2026, 12, 2))
        assertEquals(emptyList(), other.greetings)
        assertFalse(other.greetingConfetti)
        val log = RecordingLog()
        val missing = state(dates(null), log = log)
        missing.loadSurprise(DayDate(2026, 12, 25))
        assertEquals(emptyList(), missing.greetings)
        assertEquals(listOf(LogEvent.READ_PERSONAL), log.errors)
        assertFalse(log.read().contains("fechas"))
        val noDay = state(dates("02-12 ¡Hola!"))
        noDay.loadSurprise(null)
        assertEquals(emptyList(), noDay.greetings)
    }

    @Test
    fun `GUIA 10-35 an app that stays open until another day shows the surprise of that day`() = runBlocking {
        val files = dates("24-12 ¡Feliz Nochebuena!\n25-12 ¡Feliz Navidad!")
        val s = state(files)
        s.loadSurprise(DayDate(2026, 12, 24))
        s.greetingConfettiDone()
        val saver = appStateSaver { state(files, restored = it) }
        val back = saver.restore(with(saver) { SaverScope { true }.save(s) }!!)!!
        for (app in listOf(s, back)) {
            app.loadSurprise(DayDate(2026, 12, 25))
            assertEquals(listOf("¡Feliz Navidad!"), app.greetings)
            assertTrue(app.greetingConfetti, "the confetti of the new day")
            app.greetingConfettiDone()
            app.loadSurprise(DayDate(2026, 12, 26))
            assertEquals(emptyList(), app.greetings)
            assertFalse(app.greetingConfetti)
        }
    }

    /** Files that never finish reading, as when the player leaves the screen first. */
    private object EndlessPersonal : PersonalFiles {
        override suspend fun read(path: String): ByteArray = awaitCancellation()
    }

    @Test
    fun `GUIA 10-25 leaving a screen while it reads its files is not an error in the log`() = runBlocking {
        val log = RecordingLog()
        val s = state(EndlessPersonal, log = log)
        for (read in listOf<suspend () -> Unit>({ s.secret.loadLetter() }, { s.secret.loadPhotos() }, { s.loadSurprise(DayDate(2026, 12, 25)) })) {
            launch(Dispatchers.Unconfined) { read() }.cancelAndJoin()
        }
        assertEquals(emptyList(), log.errors)
    }

    @Test
    fun `GUIA 10-34 leaving the corner while the photos are read opens no puzzle`() {
        val s = state(EndlessPersonal)
        s.taps(7)
        s.openPuzzle()
        assertTrue(s.busy)
        s.backToMenu()
        assertFalse(s.busy)
        assertEquals(Screen.MENU, s.screen)
    }

    private fun turn(old: AppState): AppState {
        val saver = appStateSaver { state(restored = it) }
        val texts = with(saver) { SaverScope { true }.save(old) }!!
        return saver.restore(texts)!!
    }
    // GUIA.md section 10, improvement 37: the personal video.
    @Test
    fun videoIsReadOnlyWhenThePhoneCanPlayIt() = runBlocking {
        val withVideo = state(FakePersonal(mapOf("video.mp4" to byteArrayOf(1, 2, 3)))).secret
        // Before it is read the video is Loading, so turning the phone on the video screen shows no error.
        assertIs<VideoState.Loading>(withVideo.video)
        withVideo.checkVideo(supported = true)
        assertIs<VideoState.Ready>(withVideo.video)

        val noPlayer = state(FakePersonal(mapOf("video.mp4" to byteArrayOf(1)))).secret
        noPlayer.checkVideo(supported = false)
        assertIs<VideoState.Absent>(noPlayer.video)
    }

    @Test
    fun aMissingVideoGivesNoButtonAndNoLog() = runBlocking {
        val log = RecordingLog()
        val secret = state(personal("a.jpg"), log = log).secret
        secret.checkVideo(supported = true)
        assertIs<VideoState.Absent>(secret.video)
        assertTrue(log.errors.isEmpty())
    }

    @Test
    fun aVideoThatCannotBePlayedLogsOnlyTheCode() = runBlocking {
        val log = RecordingLog()
        val secret = state(FakePersonal(mapOf("video.mp4" to byteArrayOf(1))), log = log).secret
        secret.checkVideo(supported = true)
        secret.videoFailed()
        assertIs<VideoState.Failed>(secret.video)
        assertEquals(listOf(LogEvent.READ_PERSONAL), log.errors)
    }
}
