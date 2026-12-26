package app.zor.ama

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.zor.ama.core.BoardShape
import app.zor.ama.core.BoardTheme
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.Difficulty
import app.zor.ama.core.EarnedMedal
import app.zor.ama.core.Medal
import app.zor.ama.core.Journey
import app.zor.ama.core.Prize
import app.zor.ama.core.Variant
import app.zor.ama.core.MedalTier
import app.zor.ama.core.SavedGame
import app.zor.ama.core.Settings
import app.zor.ama.core.Solver
import app.zor.ama.core.Square
import app.zor.ama.core.Statistics
import app.zor.ama.core.StatsRecord
import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import java.io.File
import kotlin.test.Test
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import app.zor.ama.core.PieceColor
import app.zor.ama.core.PieceType
import org.jetbrains.skia.EncodedImageFormat
import androidx.compose.ui.graphics.toComposeImageBitmap

/**
 * Design tool, not a test of the game: draws the game screen in several states and writes PNG files to `tmp/`.
 * It only runs with the environment variable AMA_SHOTS set, so `./gradlew test` skips it.
 */
class DesignShots {
    @OptIn(ExperimentalComposeUiApi::class)
    private fun shot(
        file: String,
        width: Int,
        height: Int,
        settings: Settings = Settings(),
        seed: Long = 1L,
        session: GameSession = GameSession.start(GameGenerator.generate(seed)),
        newMedals: List<EarnedMedal> = emptyList(),
        newMarks: Map<Medal, List<String>> = emptyMap(),
        marksOfOlderMedals: Map<Medal, List<String>> = emptyMap(),
        newPrizes: List<Prize> = emptyList(),
        theme: BoardTheme = BoardTheme.BLUE,
        tutorialStep: Int? = null,
        fontScale: Float = 1f,
        setup: (GameState) -> Unit,
    ) {
        val state = GameState(session, id = "p-1-1111")
        setup(state)
        // Animations off: the scene does not run the animation clock, so a board that "appears" would stay invisible.
        val drawn = settings.copy(animations = false)
        val scene = ImageComposeScene(width, height, Density(3f, fontScale)) { AmaTheme { CompositionLocalProvider(LocalBoardTheme provides theme) { GameContent(state, onBack = {}, palette = AmaPalettes.of(drawn.lightMode, drawn.highContrast), onSend = {}, onShareResult = { ShareResult.SHARED }, onAgain = {}, settings = drawn, newMedals = newMedals, newMarks = newMarks, marksOfOlderMedals = marksOfOlderMedals, newPrizes = newPrizes, showTutorial = tutorialStep != null, firstTutorialStep = tutorialStep ?: 0) } } }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load before the frame that is written.
            Thread.sleep(500)
            scene.render(100_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            val out = File("../tmp/$file")
            out.parentFile.mkdirs()
            out.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    private fun selectFirstPiece(state: GameState) =
        state.onTap(Solver.solve(state.board, state.challenge.target)!!.moves.first().from)

    private fun illegalTap(state: GameState) {
        selectFirstPiece(state)
        state.onTap(BoardShape.SMALL.squares.first { state.board.pieceAt(it) == null && it !in state.targets })
    }

    private fun solve(state: GameState) = repeat(state.challenge.minMoves) { state.hint() }

    /** Solves the challenge with the moves of the solution, without hints: 3 stars. */
    private fun solveByHand(state: GameState) {
        for (move in Solver.solve(state.board, state.challenge.target)!!.moves) {
            state.onTap(move.from)
            state.onTap(move.to)
        }
    }

    private fun finish(state: GameState) {
        repeat(state.challengeCount - 1) { solve(state); state.next() }
        solve(state)
    }

    /** Draws the main menu, with and without a saved game. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun menuShot(file: String, width: Int, height: Int, hasSave: Boolean, lightMode: Boolean = false, highContrast: Boolean = false, creating: Boolean = false) {
        val scene = ImageComposeScene(width, height, Density(3f)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(lightMode, highContrast)) {
                MenuScreen(hasSave = hasSave, busy = creating, creating = creating, message = null, onNew = {}, onContinue = {}, onDaily = {}, onLibrary = {}, onSettings = {})
            } }
        }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load.
            Thread.sleep(300)
            scene.render(50_000_000L)
            // The picture is a resource: give it time to load before the frame that is written.
            Thread.sleep(500)
            scene.render(100_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            val out = File("../tmp/$file")
            out.parentFile.mkdirs()
            out.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    /** Draws the settings screen with [settings]. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun settingsShot(file: String, width: Int, height: Int, settings: Settings, tab: SettingsTab = SettingsTab.GAME) {
        val scene = ImageComposeScene(width, height, Density(3f)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(settings.lightMode, settings.highContrast)) {
                SettingsScreen(settings = settings, message = null, onChange = {}, onBack = {}, showVibration = true, tab = tab)
            } }
        }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load.
            Thread.sleep(300)
            scene.render(50_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File("../tmp/$file").apply { parentFile.mkdirs() }.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    /** Draws Mis partidas with [cards]. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun libraryShot(file: String, width: Int, height: Int, cards: List<LibraryCard>?, lightMode: Boolean = false) {
        val scene = ImageComposeScene(width, height, Density(3f)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(lightMode)) {
                LibraryScreen(
                    cards = cards, busy = false, message = null,
                    onOpen = {}, onView = {}, onAgain = {}, onCompare = { _, _ -> }, onChallenge = {}, onSend = {}, onDelete = {}, onStats = {}, onMedals = {}, onOpenFile = {}, onBack = {},
                )
            } }
        }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load.
            Thread.sleep(300)
            scene.render(50_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File("../tmp/$file").apply { parentFile.mkdirs() }.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    /** Draws the medals screen with the [earned] medals. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun medalsShot(file: String, width: Int, height: Int, earned: Map<Medal, MedalTier>, lightMode: Boolean = false, highContrast: Boolean = false, marks: Map<Medal, List<String>> = emptyMap()) {
        val scene = ImageComposeScene(width, height, Density(3f)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(lightMode, highContrast)) {
                MedalsScreen(earned, onBack = {}, marks = marks)
            } }
        }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load.
            Thread.sleep(300)
            scene.render(50_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File("../tmp/$file").apply { parentFile.mkdirs() }.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    /** Draws the statistics screen. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun statsShot(file: String, width: Int, height: Int, statistics: Statistics, lightMode: Boolean = false) {
        val scene = ImageComposeScene(width, height, Density(3f)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(lightMode)) {
                StatsScreen(statistics, onBack = {})
            } }
        }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load.
            Thread.sleep(300)
            scene.render(50_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File("../tmp/$file").apply { parentFile.mkdirs() }.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    /** Draws the viewer of a game at a challenge and a step. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun replayShot(file: String, width: Int, height: Int, saved: SavedGame, challenge: Int, step: Int, lightMode: Boolean = false) {
        val scene = ImageComposeScene(width, height, Density(3f)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(lightMode)) {
                ReplayScreen(saved, animations = false, onBack = {}, onAgain = {}, initialChallenge = challenge, initialStep = step)
            } }
        }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load.
            Thread.sleep(300)
            scene.render(50_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File("../tmp/$file").apply { parentFile.mkdirs() }.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    private fun sampleRecord(id: String, extra: Int, hints: Int, at: Long) = StatsRecord(
        gameId = id, seed = 1L, challenges = 7, totalMoves = 36 + extra, totalMinMoves = 36, hints = hints,
        stars = 17 - extra, threeStarChallenges = 5 - extra / 2, finishedAtMillis = at,
    )

    private val sampleCards = listOf(
        LibraryCard("p-4", "Reto del día 20-11-2026", "20-11-2026 14:23", "Reto 3 / 7", finished = false, damaged = false),
        LibraryCard("p-3", "Partida", "19-11-2026 21:05", "Terminada · 41 jugadas · 17 de 21 estrellas", finished = true, damaged = false),
        LibraryCard("p-2", "Partida", "19-11-2026 18:40", "Reto 6 / 7", finished = false, damaged = false),
        LibraryCard("p-1", "Partida dañada", "18-11-2026 10:00", "Solo se puede borrar", finished = false, damaged = true),
    )

    /** Two moves of the first pieces that can move, and an undo: both "Deshacer" and "Rehacer" are on. */
    private fun twoMovesAndUndo(state: GameState) {
        val a = BoardShape.SMALL.squares.first { state.board.legalMoves(it).isNotEmpty() }
        val aTo = state.board.legalMoves(a).first()
        state.onTap(a); state.onTap(aTo)
        val b = BoardShape.SMALL.squares.first { it != aTo && state.board.legalMoves(it).isNotEmpty() }
        state.onTap(b); state.onTap(state.board.legalMoves(b).first())
        state.undo()
    }

    /** Plays the first move of the solution, so at least one piece is usually in place. */
    private fun playFirstMove(state: GameState) {
        val move = Solver.solve(state.board, state.challenge.target)!!.moves.first()
        state.onTap(move.from)
        state.onTap(move.to)
    }

    /**
     * The game screen for the design steps (docs/DISENO.md section 10): portrait and landscape, the three palettes, a
     * selected piece and a solved challenge. Writes `tmp/diseno/<AMA_DESIGN>-*.png`, for example AMA_DESIGN=paso2.
     */
    @Test
    fun writeDesignShots() {
        val tag = System.getenv("AMA_DESIGN") ?: return
        val placed = Settings(markPlaced = true)
        shot("diseno/$tag-vertical.png", 1080, 2340, placed) { playFirstMove(it); selectFirstPiece(it) }
        shot("diseno/$tag-vertical-resuelto.png", 1080, 2340) { solve(it) }
        shot("diseno/$tag-apaisado.png", 2340, 1080, placed) { playFirstMove(it); selectFirstPiece(it) }
        shot("diseno/$tag-claro.png", 1080, 2340, placed.copy(lightMode = true)) { playFirstMove(it); selectFirstPiece(it) }
        shot("diseno/$tag-contraste.png", 1080, 2340, placed.copy(highContrast = true)) { playFirstMove(it); selectFirstPiece(it) }
        shot("diseno/$tag-negras.png", 1080, 2340, placed, seed = 2L) { playFirstMove(it); selectFirstPiece(it) }
    }


    /**
     * A sketch of a 4x4 polished board, drawn without the game, made before version 3.0 had 4x4 (its 6 pieces are not
     * a legal 4x4 game). It shows how the frame and the squares of docs/DISENO.md look at that size.
     */
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun writeSketch4x4() {
        if (System.getenv("AMA_DESIGN") == null) return
        val pieces = mapOf(
            (0 to 0) to PieceType.ROOK, (0 to 2) to PieceType.BISHOP, (1 to 1) to PieceType.QUEEN,
            (1 to 3) to PieceType.KNIGHT, (2 to 2) to PieceType.KING, (3 to 1) to PieceType.ROOK,
        )
        for ((file, color) in listOf("garnet" to PieceColor.BLACK, "marfil" to PieceColor.WHITE)) {
            val scene = ImageComposeScene(1080, 1080, Density(3f)) {
                AmaTheme {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.fillMaxSize().background(AmaPalettes.Noche.background),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        val frame = AmaTokens.FrameActiveWidth
                        androidx.compose.foundation.layout.Box(
                            androidx.compose.ui.Modifier.size(300.dp)
                                .shadow(BOARD_ELEVATION, RoundedCornerShape(AmaTokens.BoardRadius), clip = false)
                                .drawWithCache { val f = goldFrame(true, frame.toPx(), AmaTokens.BoardRadius.toPx()); onDrawBehind { f(this) } }
                                .padding(frame)
                                .drawWithCache { val s = polishedSquares(4) { r, c -> r == 3 && c == 1 }; onDrawBehind { s(this) } },
                        ) {
                            androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxSize()) {
                                for (r in 0 until 4) androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.weight(1f)) {
                                    for (c in 0 until 4) androidx.compose.foundation.layout.Box(
                                        androidx.compose.ui.Modifier.weight(1f).fillMaxSize(),
                                        contentAlignment = androidx.compose.ui.Alignment.Center,
                                    ) {
                                        val type = pieces[r to c]
                                        if (type != null) androidx.compose.foundation.Image(
                                            androidx.compose.ui.graphics.vector.rememberVectorPainter(PieceIcons.piece(type, BoardColors.piecesOf(color), BoardColors.outlineOf(color), BoardColors.shadingOf(color))!!),
                                            contentDescription = null,
                                            modifier = androidx.compose.ui.Modifier.fillMaxSize(PIECE_SIZE_FRACTION),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            try {
                scene.render(0)
                Thread.sleep(300)
                val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File("../tmp/diseno/${System.getenv("AMA_DESIGN")}-4x4-$file.png").apply { parentFile.mkdirs() }.writeBytes(png)
            } finally {
                scene.close()
            }
        }
    }

    /** One frame of each celebration light (DISENO.md, step 5), drawn without the animation clock. */
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun writeCelebrationShots() {
        val tag = System.getenv("AMA_DESIGN") ?: return
        for ((file, frame) in listOf("destellos" to 0.45f, "confeti" to 0.45f)) {
            val scene = ImageComposeScene(1080, 1080, Density(3f)) {
                AmaTheme {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.fillMaxSize().background(AmaPalettes.Noche.background),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        val frameWidth = AmaTokens.FrameActiveWidth
                        androidx.compose.foundation.layout.Box(
                            androidx.compose.ui.Modifier.size(240.dp)
                                .drawWithContent {
                                    drawContent()
                                    if (file == "destellos") drawSparkles(frame) else drawConfetti(frame)
                                }
                                .drawWithCache { val f = goldFrame(true, frameWidth.toPx(), AmaTokens.BoardRadius.toPx()); onDrawBehind { f(this) } }
                                .padding(frameWidth)
                                .drawWithCache { val s = polishedSquares(3) { _, _ -> false }; onDrawBehind { s(this) } },
                        )
                    }
                }
            }
            try {
                scene.render(0)
                Thread.sleep(300)
                val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File("../tmp/diseno/$tag-$file.png").apply { parentFile.mkdirs() }.writeBytes(png)
            } finally {
                scene.close()
            }
        }
    }

    /**
     * The other screens for design step 6 (docs/DISENO.md): menu, settings, Mis partidas, medals, statistics, viewer
     * and summary, dark and light. Writes `tmp/diseno/<AMA_DESIGN>-*.png`.
     */
    @Test
    fun writeScreenShots() {
        val tag = System.getenv("AMA_DESIGN") ?: return
        val d = "diseno/$tag"
        val stats = Statistics(listOf(
            sampleRecord("a", 5, 0, 1_795_000_000_000L), sampleRecord("b", 1, 2, 1_795_100_000_000L),
            sampleRecord("c", 0, 0, 1_795_200_000_000L), sampleRecord("d", 8, 4, 1_795_300_000_000L),
        ))
        val medals = mapOf(Medal.PERFECT_NORMAL to MedalTier.SILVER, Medal.GAMES_1 to MedalTier.BRONZE, Medal.GOLD_1 to MedalTier.GOLD, Medal.DAILY_DONE to MedalTier.BADGE)
        val viewed = GameSession.start(GameGenerator.generate(1L)).also {
            repeat(it.challenge.minMoves) { _ -> it.hint() }
            it.next()
            it.hint()
        }.toSaved()
        val all = Settings(difficulty = Difficulty.HARD)
        menuShot("$d-menu.png", 1080, 2340, hasSave = true)
        menuShot("$d-menu-claro.png", 1080, 2340, hasSave = true, lightMode = true)
        menuShot("$d-menu-apaisado.png", 2340, 1080, hasSave = true)
        // The hourglass while a new game is made (GUIA.md section 10, improvement 29).
        menuShot("$d-menu-espera.png", 1080, 2340, hasSave = true, creating = true)
        menuShot("$d-menu-espera-claro.png", 1080, 2340, hasSave = true, lightMode = true, creating = true)
        menuShot("$d-menu-espera-contraste.png", 1080, 2340, hasSave = true, highContrast = true, creating = true)
        menuShot("$d-menu-espera-apaisado.png", 2340, 1080, hasSave = true, creating = true)
        settingsShot("$d-ajustes.png", 1080, 2340, all)
        settingsShot("$d-ajustes-claro.png", 1080, 2340, all.copy(lightMode = true))
        libraryShot("$d-mis-partidas.png", 1080, 2340, sampleCards)
        libraryShot("$d-mis-partidas-claro.png", 1080, 2340, sampleCards, lightMode = true)
        medalsShot("$d-medallas.png", 1080, 2340, medals)
        medalsShot("$d-medallas-claro.png", 1080, 2340, medals, lightMode = true)
        // Distintivos (GUIA.md section 10, improvements 11 and 29) with sample data: no mark, one, the two, and a medal without a mark.
        val marked = mapOf(Medal.PERFECT_EASY to MedalTier.BRONZE, Medal.PERFECT_NORMAL to MedalTier.SILVER, Medal.PERFECT_HARD to MedalTier.GOLD, Medal.PERFECT_EXPERT to MedalTier.PLATINUM)
        val sampleMarks = mapOf(Medal.PERFECT_NORMAL to listOf("4x4"), Medal.PERFECT_HARD to listOf("Peón"), Medal.PERFECT_EXPERT to listOf("4x4", "Peón"))
        medalsShot("$d-medallas-distintivos.png", 1080, 2340, marked, marks = sampleMarks)
        medalsShot("$d-medallas-distintivos-contraste.png", 1080, 2340, marked, highContrast = true, marks = sampleMarks)
        statsShot("$d-estadisticas.png", 1080, 2340, stats)
        replayShot("$d-visor.png", 1080, 2340, viewed, challenge = 0, step = 1)
        shot("$d-resumen.png", 1080, 2340, newMedals = listOf(EarnedMedal(Medal.PERFECT_NORMAL, MedalTier.SILVER))) { finish(it); it.openSummary() }
        // A new medal with its distintivo and distintivos added to an earned medal, with sample data. Tall: all in one shot.
        shot("$d-resumen-distintivos.png", 1080, 3200, newMedals = listOf(EarnedMedal(Medal.PERFECT_NORMAL, MedalTier.SILVER)), newMarks = mapOf(Medal.PERFECT_NORMAL to listOf("4x4")), marksOfOlderMedals = mapOf(Medal.PERFECT_HARD to listOf("4x4", "Peón"))) { finish(it); it.openSummary() }
        shot("$d-resumen-claro.png", 1080, 2340, Settings(lightMode = true)) { finish(it); it.openSummary() }
        menuShot("$d-menu-contraste.png", 1080, 2340, hasSave = true, highContrast = true)
    }

    /** Draws [content] with the palette of [lightMode] and writes it to `tmp/[file]`. Waits for the fonts and the photos. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun screenShot(
        file: String,
        width: Int,
        height: Int,
        lightMode: Boolean = false,
        highContrast: Boolean = false,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        val scene = ImageComposeScene(width, height, Density(3f, fontScale)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(lightMode, highContrast)) { content() } }
        }
        try {
            scene.render(0)
            Thread.sleep(300)
            scene.render(50_000_000L)
            Thread.sleep(500)
            scene.render(100_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            val out = File("../tmp/$file")
            out.parentFile.mkdirs()
            out.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    /** A photo of the example content (personal-ejemplo/), as the app reads it. */
    private fun examplePhoto(name: String): PhotoState = runCatching {
        PhotoState.Ready(org.jetbrains.skia.Image.makeFromEncoded(File("../personal-ejemplo/fotos/$name").readBytes()).toComposeImageBitmap())
    }.getOrElse { PhotoState.Failed }

    /**
     * The secret corner (GUIA.md section 10, improvements 33 and 34) with the example content: the corner, the letter,
     * the choice of photo and the puzzle. Writes PNG files to `tmp/sorpresas/`.
     */
    @Test
    fun writeSecretShots() {
        if (System.getenv("AMA_SHOTS") == null) return
        val d = "sorpresas"
        val photos = listOf("atardecer.jpg", "jardin.jpg")
        val letter = LetterState.Ready(
            app.zor.ama.core.SecretLetter.parse(File("../personal-ejemplo/carta.txt").readText(), photos),
        )
        val load: suspend (String) -> PhotoState = { examplePhoto(it) }
        screenShot("$d/rincon.png", 1080, 2340) { SecretScreen(null, false, showVideo = true, onLetter = {}, onPuzzle = {}, onVideo = {}, onBack = {}) }
        screenShot("$d/rincon-claro.png", 1080, 2340, lightMode = true) { SecretScreen("No hay fotos para el puzle", false, showVideo = true, onLetter = {}, onPuzzle = {}, onVideo = {}, onBack = {}) }
        screenShot("$d/carta.png", 1080, 2340) { LetterScreen(letter, load, {}) }
        screenShot("$d/carta-claro.png", 1080, 2340, lightMode = true) { LetterScreen(letter, load, {}) }
        screenShot("$d/carta-fallo.png", 1080, 2340) { LetterScreen(LetterState.Failed, load, {}) }
        screenShot("$d/elegir-foto.png", 1080, 2340) { PhotoPickScreen(photos, load, {}, {}) }
        var puzzle = app.zor.ama.core.SlidingPuzzle.shuffled(1L)
        repeat(3) { puzzle = puzzle.move(puzzle.hint()!!) }
        val shown = puzzle
        screenShot("$d/puzle.png", 1080, 2340) { PuzzleScreen("atardecer.jpg", shown, 3, false, false, load, {}, {}, {}, {}, {}) }
        screenShot("$d/puzle-claro.png", 1080, 2340, lightMode = true) { PuzzleScreen("jardin.jpg", shown, 3, false, false, load, {}, {}, {}, {}, {}) }
        screenShot("$d/puzle-apaisado.png", 2340, 1080) { PuzzleScreen("atardecer.jpg", shown, 3, false, false, load, {}, {}, {}, {}, {}) }
        screenShot("$d/puzle-resuelto.png", 1080, 2340) { PuzzleScreen("atardecer.jpg", app.zor.ama.core.SlidingPuzzle.SOLVED, 24, false, false, load, {}, {}, {}, {}, {}) }
        // The menu on a date of fechas.txt (improvement 35), without confetti (the scene does not run the animation clock).
        screenShot("$d/menu-felicitacion.png", 1080, 2340) {
            MenuScreen(hasSave = true, busy = false, message = null, onNew = {}, onContinue = {}, onDaily = {}, onLibrary = {}, onSettings = {}, greetings = listOf("¡Feliz Navidad!"))
        }
        screenShot("$d/menu-felicitacion-apaisado.png", 2340, 1080) {
            MenuScreen(hasSave = true, busy = false, message = null, onNew = {}, onContinue = {}, onDaily = {}, onLibrary = {}, onSettings = {}, greetings = listOf("¡Feliz Navidad!"))
        }
        // The halo of the secret corner after some taps (improvement 33).
        for ((name, taps, light) in listOf(Triple("halo-2", 2, false), Triple("halo-6", 6, false), Triple("halo-6-claro", 6, true))) {
            screenShot("$d/menu-$name.png", 1080, 2340, lightMode = light) {
                MenuScreen(hasSave = true, busy = false, message = null, onNew = {}, onContinue = {}, onDaily = {}, onLibrary = {}, onSettings = {}, animations = false, secretTapCount = taps)
            }
        }
        screenShot("$d/puzle-sin-foto.png", 1080, 2340) { PuzzleScreen("rota.jpg", shown, 0, false, false, load, {}, {}, {}, {}, {}) }
    }

    /** Draws the journey screen of [journey]. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun journeyShot(file: String, width: Int, height: Int, journey: Journey, chosen: BoardTheme, lightMode: Boolean = false) {
        val scene = ImageComposeScene(width, height, Density(3f)) {
            AmaTheme { CompositionLocalProvider(LocalAmaPalette provides AmaPalettes.of(lightMode)) {
                JourneyScreen(journey, chosen, onChoose = {}, onBack = {})
            } }
        }
        try {
            scene.render(0)
            // The fonts are resources: give them time to load.
            Thread.sleep(300)
            scene.render(50_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File("../tmp/$file").apply { parentFile.mkdirs() }.writeBytes(png)
        } finally {
            scene.close()
        }
    }

    /** Version 3.2.3: every board theme in the game screen, and the whole journey. Writes `tmp/temas-app/`. */
    @Test
    fun writeThemeShots() {
        if (System.getenv("AMA_SHOTS") == null) return
        for (theme in BoardTheme.entries) {
            val name = theme.name.lowercase()
            shot("temas-app/$name.png", 1080, 2340, Settings(markPlaced = true), theme = theme) { playFirstMove(it); selectFirstPiece(it) }
            shot("temas-app/$name-claro.png", 1080, 2340, Settings(lightMode = true, markPlaced = true), theme = theme) { playFirstMove(it); selectFirstPiece(it) }
        }
        journeyShot("temas-app/viaje.png", 1080, 6000, Journey(280), BoardTheme.NACRE_EBONY)
        journeyShot("temas-app/viaje-claro.png", 1080, 6000, Journey(230), BoardTheme.STEEL_BRONZE, lightMode = true)
        // Locked themes say only "Nuevo tema" and the stars, without name or sample.
        journeyShot("temas-app/viaje-cerrados.png", 1080, 6000, Journey(20), BoardTheme.WOOD)
        journeyShot("temas-app/viaje-cerrados-claro.png", 1080, 6000, Journey(20), BoardTheme.WOOD, lightMode = true)
    }

/**
     * Version 3.4: the help screen (GUIA.md section 10, improvement 27), the menu with «Ayuda», and the second step of the
     * first steps with its new sentence, also with the font at 2.0. Writes PNG files to `tmp/ayuda/`.
     */
    @Test
    fun writeHelpShots() {
        if (System.getenv("AMA_SHOTS") == null) return
        val d = "ayuda"
        val help = @androidx.compose.runtime.Composable { firstSteps: Boolean ->
            HelpScreen(appVersion = "3.4.0", dedication = "Para mis padres", firstStepsOn = firstSteps, onFirstStepsAgain = {}, onBack = {})
        }
        // Tall pictures: the whole screen in one shot. The scene is as tall as the content, so nothing scrolls.
        screenShot("$d/ayuda.png", 1080, 13000) { help(false) }
        screenShot("$d/ayuda-claro.png", 1080, 13000, lightMode = true) { help(true) }
        screenShot("$d/ayuda-contraste.png", 1080, 13000, highContrast = true) { help(true) }
        screenShot("$d/ayuda-apaisado.png", 2340, 8000) { help(false) }
        screenShot("$d/ayuda-letra-2.png", 1080, 22000, fontScale = 2f) { help(true) }
        // What a phone shows first.
        screenShot("$d/ayuda-pantalla.png", 1080, 2340) { help(false) }
        val menu = @androidx.compose.runtime.Composable {
            MenuScreen(hasSave = true, busy = false, message = null, onNew = {}, onContinue = {}, onDaily = {}, onLibrary = {}, onSettings = {}, onHelp = {})
        }
        screenShot("$d/menu.png", 1080, 2340) { menu() }
        screenShot("$d/menu-apaisado.png", 2340, 1080) { menu() }
        screenShot("$d/menu-letra-2.png", 1080, 2340, fontScale = 2f) { menu() }
        screenShot("$d/menu-apaisado-letra-2.png", 2340, 1080, fontScale = 2f) { menu() }
        shot("$d/primeros-pasos-2.png", 1080, 2340, tutorialStep = 1) {}
        shot("$d/primeros-pasos-2-letra-2.png", 1080, 2340, tutorialStep = 1, fontScale = 2f) {}
        shot("$d/primeros-pasos-2-apaisado-letra-2.png", 2340, 1080, tutorialStep = 1, fontScale = 2f) {}
    }

/** Version 3.2.4: the three steps of the explanation and the notice of a stuck player. Writes `tmp/primeros-pasos/`. */
    @Test
    fun writeFirstStepsShots() {
        if (System.getenv("AMA_SHOTS") == null) return
        for (step in 0..2) {
            shot("primeros-pasos/paso-${step + 1}.png", 1080, 2340, tutorialStep = step) {}
            shot("primeros-pasos/paso-${step + 1}-claro.png", 1080, 2340, Settings(lightMode = true), tutorialStep = step) {}
            shot("primeros-pasos/paso-${step + 1}-apaisado.png", 2340, 1080, tutorialStep = step) {}
        }
        // 25 s of clock in challenge 1 without moving.
        val stuck = { GameSession.start(GameGenerator.generate(1L)).also { it.addTime(25_000) } }
        shot("primeros-pasos/atascado.png", 1080, 2340, session = stuck()) { it.refreshStuckClock() }
        shot("primeros-pasos/atascado-claro.png", 1080, 2340, Settings(lightMode = true), session = stuck()) { it.refreshStuckClock() }
    }

    /** The three tabs of the settings: narrow, in the three palettes, and on its side. */
    @Test
    fun writeSettingsShots() {
        if (System.getenv("AMA_SHOTS") == null) return
        val all = Settings(difficulty = Difficulty.HARD, custom = true, timeLimitOn = true)
        for (tab in SettingsTab.entries) {
            val name = tab.name.lowercase()
            settingsShot("tabs-$name.png", 1080, 2205, all, tab)
            settingsShot("tabs-$name-claro.png", 1080, 2205, all.copy(lightMode = true), tab)
            settingsShot("tabs-$name-contraste.png", 1080, 2205, all.copy(highContrast = true), tab)
            settingsShot("tabs-$name-apaisado.png", 2205, 1080, all, tab)
        }
        // The whole of the longest tab, tall enough to see every row.
        settingsShot("tabs-game-entera.png", 1080, 4200, all, SettingsTab.GAME)
    }

    @Test
    fun writeShots() {
        if (System.getenv("AMA_SHOTS") == null) return
        shot("pantalla-vertical.png", 1080, 2340) { selectFirstPiece(it) }
        shot("pantalla-vertical-resuelto.png", 1080, 2340) { solve(it) }
        shot("pantalla-vertical-aviso.png", 1080, 2340) { illegalTap(it) }
        shot("pantalla-apaisado.png", 2340, 1080) { selectFirstPiece(it) }
        shot("pantalla-apaisado-resuelto.png", 2340, 1080) { solve(it) }
        shot("pantalla-resumen.png", 1080, 2340) { finish(it); it.openSummary() }
        shot("pantalla-terminada.png", 1080, 2340) { finish(it) }
        // Version 1.5: redo (improvement 22), three buttons in one line.
        shot("rehacer-vertical.png", 1080, 2340) { twoMovesAndUndo(it) }
        shot("rehacer-apaisado.png", 2340, 1080) { twoMovesAndUndo(it) }
        shot("claro-rehacer.png", 1080, 2340, Settings(lightMode = true)) { twoMovesAndUndo(it) }
        // Version 1.5: high contrast (improvement 20), and the queen with its fifth point.
        val contrast = Settings(highContrast = true, markPlaced = true, showMinimum = true)
        shot("contraste-pantalla.png", 1080, 2340, contrast) { playFirstMove(it); selectFirstPiece(it) }
        shot("contraste-resuelto.png", 1080, 2340, contrast) { solveByHand(it) }
        shot("contraste-tiempo.png", 1080, 2340, contrast, session = GameSession.start(GameGenerator.generate(1L), TimeLimit.NORMAL).also { it.addTime(30_000) }) { playFirstMove(it) }
        menuShot("contraste-menu.png", 1080, 2340, hasSave = true, highContrast = true)
        settingsShot("contraste-ajustes.png", 1080, 2340, Settings(highContrast = true, timeLimitOn = true))
        // Version 1.5: the time limit (improvement 2).
        fun timedSession(addedMillis: Long): GameSession {
            val timed = GameSession.start(GameGenerator.generate(1L), TimeLimit.NORMAL)
            timed.addTime(addedMillis)
            return timed
        }
        val normalLimit = timeLimitMillis(GameSession.start(GameGenerator.generate(1L)).challenge.minMoves, TimeLimit.NORMAL)
        shot("tiempo-vertical.png", 1080, 2340, session = timedSession(30_000)) { playFirstMove(it) }
        shot("tiempo-apaisado.png", 2340, 1080, session = timedSession(30_000)) { playFirstMove(it) }
        shot("tiempo-urgente.png", 1080, 2340, session = timedSession(normalLimit - 10_000)) { playFirstMove(it) }
        shot("tiempo-perdida.png", 1080, 2340, session = timedSession(normalLimit)) { }
        shot("claro-tiempo-urgente.png", 1080, 2340, Settings(lightMode = true), session = timedSession(normalLimit - 10_000)) { playFirstMove(it) }
        settingsShot("ajustes-tiempo.png", 1080, 2340, Settings(challengeCount = 9, timeLimitOn = true, timeLimit = TimeLimit.HARD))
        // Version 1.4: Mis partidas.
        libraryShot("mis-partidas.png", 1080, 2340, sampleCards)
        libraryShot("mis-partidas-apaisado.png", 2340, 1080, sampleCards)
        libraryShot("mis-partidas-vacio.png", 1080, 2340, emptyList())
        libraryShot("claro-mis-partidas.png", 1080, 2340, sampleCards, lightMode = true)
        val sampleStats = Statistics(listOf(
            sampleRecord("a", 5, 0, 1_795_000_000_000L), sampleRecord("b", 1, 2, 1_795_100_000_000L),
            sampleRecord("c", 0, 0, 1_795_200_000_000L), sampleRecord("d", 8, 4, 1_795_300_000_000L),
        ))
        // The viewer: a game with a move, a hint, an undo and a restart in the first challenge.
        val viewed = GameSession.start(GameGenerator.generate(1L)).also {
            val first = it.board.let { b -> BoardShape.SMALL.squares.first { s -> b.legalMoves(s).isNotEmpty() } }
            it.play(first, it.board.legalMoves(first).first())
            it.hint(); it.undo(); it.restart()
            repeat(it.challenge.minMoves) { _ -> it.hint() }
            it.next()
            it.hint()
        }.toSaved()
        replayShot("visor.png", 1080, 2340, viewed, challenge = 0, step = 2)
        replayShot("visor-apaisado.png", 2340, 1080, viewed, challenge = 0, step = 4)
        replayShot("visor-inicio.png", 1080, 2340, viewed, challenge = 1, step = 0)
        replayShot("claro-visor.png", 1080, 2340, viewed, challenge = 0, step = 3, lightMode = true)
        statsShot("estadisticas.png", 1080, 2340, sampleStats)
        statsShot("estadisticas-vacio.png", 1080, 2340, Statistics())
        statsShot("claro-estadisticas.png", 1080, 2340, sampleStats, lightMode = true)
        statsShot("estadisticas-apaisado.png", 2340, 1080, sampleStats)
        // Version 1.6: the Medallas screen and the summary with new medals.
        val someMedals = mapOf(Medal.PERFECT_NORMAL to MedalTier.SILVER, Medal.GAMES_1 to MedalTier.BRONZE, Medal.GOLD_1 to MedalTier.GOLD, Medal.DAILY_DONE to MedalTier.BADGE)
        val allMedals = Medal.entries.associateWith { it.tier ?: MedalTier.DIAMOND }
        medalsShot("medallas.png", 1080, 2340, someMedals)
        medalsShot("medallas-vacio.png", 1080, 2340, emptyMap())
        // All the medals earned, tall enough to show the whole list: every shape, emblem and metal.
        medalsShot("medallas-todas.png", 1080, 6600, allMedals)
        medalsShot("claro-medallas-todas.png", 1080, 6600, allMedals, lightMode = true)
        medalsShot("medallas-apaisado.png", 2340, 1080, someMedals)
        medalsShot("claro-medallas.png", 1080, 2340, someMedals, lightMode = true)
        medalsShot("contraste-medallas.png", 1080, 2340, someMedals, highContrast = true)
        shot("resumen-medallas.png", 1080, 2340, newMedals = listOf(EarnedMedal(Medal.PERFECT_NORMAL, MedalTier.SILVER), EarnedMedal(Medal.GAMES_1, MedalTier.BRONZE))) { finish(it); it.openSummary() }
        // Improvement 32: the notice of new prizes, in the three palettes. Tall: the whole summary in one shot.
        for ((name, look) in listOf("" to Settings(), "-claro" to Settings(lightMode = true), "-contraste" to Settings(highContrast = true))) {
            shot("resumen-premios$name.png", 1080, 3200, look, newPrizes = listOf(BoardTheme.MARBLE, Variant.PAWNS)) { finish(it); it.openSummary() }
        }
        // Version 1.3: the start of the daily challenge of 20-11-2026 (compare with the emulator).
        shot("reto-del-dia-inicio.png", 1080, 2340, seed = 20261120L) { }
        // Version 1.3: the summary of the daily challenge, with "Compartir resultado".
        shot("resumen-reto-del-dia.png", 1080, 2340, seed = 20261120L) { finish(it); it.openSummary() }
        menuShot("menu-vertical.png", 1080, 2340, hasSave = true)
        menuShot("menu-apaisado.png", 2340, 1080, hasSave = true)
        menuShot("menu-sin-partida.png", 1080, 2340, hasSave = false)
        settingsShot("ajustes.png", 1080, 2340, Settings(markPlaced = true, showMinimum = false, playerName = "Maica"))
        settingsShot("ajustes-apaisado.png", 2340, 1080, Settings())
        shot("pantalla-marcas.png", 1080, 2340, Settings(markPlaced = true)) { playFirstMove(it); selectFirstPiece(it) }
        shot("pantalla-minimo-vertical.png", 1080, 2340, Settings(showMinimum = true)) { playFirstMove(it) }
        shot("pantalla-minimo-apaisado.png", 2340, 1080, Settings(showMinimum = true)) { playFirstMove(it) }
        shot("pantalla-estrellas.png", 1080, 2340) { solveByHand(it) }
        // Version 1.3: the small row with Reiniciar (enabled after a move).
        shot("pantalla-reiniciar-vertical.png", 1080, 2340) { playFirstMove(it) }
        shot("pantalla-reiniciar-apaisado.png", 2340, 1080) { playFirstMove(it) }
        // Light mode (improvement 13).
        val light = Settings(lightMode = true, markPlaced = true, showMinimum = true)
        menuShot("claro-menu.png", 1080, 2340, hasSave = true, lightMode = true)
        settingsShot("claro-ajustes.png", 1080, 2340, light)
        shot("claro-pantalla.png", 1080, 2340, light) { playFirstMove(it); selectFirstPiece(it) }
        shot("claro-resuelto.png", 1080, 2340, light) { solveByHand(it) }
        shot("claro-aviso.png", 1080, 2340, light) { illegalTap(it) }
        shot("claro-apaisado.png", 2340, 1080, light) { playFirstMove(it) }
        shot("claro-reiniciar.png", 1080, 2340, light) { playFirstMove(it) }
        shot("claro-resumen.png", 1080, 2340, light) { finish(it); it.openSummary() }
        // A phone of 360 x 735 dp of free space (the WP56 without its bars), with every card line on (the worst case).
        val tall = Settings(showMinimum = true, showMovesLeft = true)
        shot("estrecho-vertical.png", 1080, 2205, tall) { playFirstMove(it) }
        shot("estrecho-undo.png", 1080, 2205) { twoMovesAndUndo(it) }
        shot("estrecho-resuelto.png", 1080, 2205, tall) { solve(it) }
        shot("estrecho-claro.png", 1080, 2205, Settings(lightMode = true)) { twoMovesAndUndo(it) }
        shot("estrecho-apaisado.png", 2205, 1080, tall) { twoMovesAndUndo(it) }
        settingsShot("estrecho-ajustes.png", 1080, 2205, Settings(difficulty = Difficulty.HARD, custom = true, timeLimitOn = true))
    }
}
