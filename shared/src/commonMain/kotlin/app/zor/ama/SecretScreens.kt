package app.zor.ama

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.LetterPart
import app.zor.ama.core.SlidingPuzzle
import kotlin.math.roundToInt

/*
 * The screens of the secret corner (GUIA.md section 10, improvements 33 and 34): the corner itself, the letter, the
 * choice of photo and the sliding puzzle. They only draw: the state and the reading of the files are in [SecretState].
 */

private val PHOTO_SHAPE = RoundedCornerShape(16.dp)

@Composable
private fun SecretTitle(text: String) {
    val p = LocalAmaPalette.current
    Text(
        text,
        color = p.bannerTitle,
        fontFamily = AmaFonts.title(),
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

/** The width of the big buttons, as in the menu. */
private val BUTTONS = Modifier.fillWidthUpTo(420.dp, 0.7f)

/** Reads the photo [name] once for this place of the screen. */
@Composable
fun rememberPhoto(name: String, load: suspend (String) -> PhotoState): PhotoState {
    val photo by produceState<PhotoState>(PhotoState.Loading, name) { value = load(name) }
    return photo
}

/** The part of the photo the puzzle uses: the square of its centre. */
private fun ImageBitmap.centreSquare(): Pair<IntOffset, Int> {
    val side = minOf(width, height)
    return IntOffset((width - side) / 2, (height - side) / 2) to side
}

/** The personal build ([PERSONAL_BUILD]) gives the corner its own labels (GUIA.md section 10, improvement 33). */
private val LETTER_LABEL = if (PERSONAL_BUILD) "Mensaje" else "Carta"
private val VIDEO_LABEL = if (PERSONAL_BUILD) "Mi pequeño homenaje" else "Vídeo"

/**
 * The secret corner (improvements 33 and 37): «Carta», «Puzle», «Vídeo» (only with a video) and «Volver». In the personal
 * build the labels change ([LETTER_LABEL], [VIDEO_LABEL]) and, unless high contrast is on, the buttons are rococo.
 */
@Composable
fun SecretScreen(
    message: String?,
    busy: Boolean,
    showVideo: Boolean,
    onLetter: () -> Unit,
    onPuzzle: () -> Unit,
    onVideo: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier.amaBackground(p).safeDrawingPadding().fillMaxSize().amaVerticalScroll().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        SecretTitle("Rincón secreto")
        if (message != null) {
            Text(
                message,
                color = p.onBackground,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        // With high contrast (not polished) the plain buttons: the ornaments would get in the way.
        if (PERSONAL_BUILD && p.polished) {
            SealedLetterButton(LETTER_LABEL, onLetter, enabled = !busy)
            OrnateButton("Puzle", onPuzzle, Velvet.Emerald, enabled = !busy)
            if (showVideo) OrnateButton(VIDEO_LABEL, onVideo, Velvet.Plum, enabled = !busy)
        } else {
            AmaButton(LETTER_LABEL, onLetter, p.hint, p.onHint, BUTTONS, enabled = !busy, height = 80.dp, fontSize = 26.sp)
            AmaButton("Puzle", onPuzzle, p.undo, p.onUndo, BUTTONS, enabled = !busy, height = 80.dp, fontSize = 26.sp)
            if (showVideo) AmaButton(VIDEO_LABEL, onVideo, p.card, p.onCard, BUTTONS, enabled = !busy, height = 80.dp, fontSize = 26.sp)
        }
        AmaButton("Volver", onBack, p.back, p.onBack, BUTTONS)
    }
}

/**
 * A photo of the letter, as wide as the text, with its own proportions. A photo that cannot be read is not shown. [ratios]
 * keeps the proportions of the photos already seen: the list reads a photo again when it comes back to the screen, and with
 * its real height from the start the text does not jump.
 */
@Composable
private fun LetterPhoto(name: String, load: suspend (String) -> PhotoState, ratios: MutableMap<String, Float>) {
    val p = LocalAmaPalette.current
    val frame = Modifier.fillWidthUpTo(560.dp)
    when (val photo = rememberPhoto(name, load)) {
        is PhotoState.Ready -> {
            val ratio = photo.image.width.toFloat() / photo.image.height.coerceAtLeast(1)
            SideEffect { ratios[name] = ratio }
            Image(
                photo.image,
                contentDescription = "Foto",
                contentScale = ContentScale.Fit,
                modifier = frame
                    .aspectRatio(ratio)
                    .clip(PHOTO_SHAPE)
                    .border(3.dp, goldBorderBrush(p), PHOTO_SHAPE),
            )
        }
        PhotoState.Loading -> Box(frame.aspectRatio(ratios[name] ?: (4f / 3f)))
        PhotoState.Failed -> Unit
    }
}

/** The letter (improvement 33): the paragraphs and the photos, one under the other. It scrolls. */
@Composable
fun LetterScreen(letter: LetterState, loadPhoto: suspend (String) -> PhotoState, onBack: () -> Unit) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    // The photos are only read while they are on the screen (a lazy list), so a long letter does not fill the memory.
    val listState = rememberLazyListState()
    val ratios = remember { mutableMapOf<String, Float>() }
    LazyColumn(
        modifier = Modifier.amaBackground(p).safeDrawingPadding().fillMaxSize().amaLazyScroll(listState, reading = true),
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    ) {
        if (!PERSONAL_BUILD) item { SecretTitle(LETTER_LABEL) }
        when (letter) {
            LetterState.Loading -> Unit
            LetterState.Failed -> item {
                Text("La carta no se puede abrir", color = p.onBackground, fontSize = 22.sp, textAlign = TextAlign.Center)
            }
            is LetterState.Ready -> itemsIndexed(letter.parts) { _, part ->
                when (part) {
                    is LetterPart.Paragraph -> Text(
                        part.text,
                        color = p.onBackground,
                        fontSize = 22.sp,
                        lineHeight = 32.sp,
                        modifier = Modifier.fillWidthUpTo(640.dp),
                    )
                    is LetterPart.Photo -> LetterPhoto(part.name, loadPhoto, ratios)
                }
            }
        }
        item { AmaButton("Volver", onBack, p.back, p.onBack, BUTTONS.padding(top = 8.dp)) }
    }
}

/** The personal video (GUIA.md section 10, improvement 37). It plays inside the app; «Volver» goes back to the corner. */
@Composable
fun VideoScreen(video: VideoState, onFailed: () -> Unit, onBack: () -> Unit) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier.amaBackground(p).safeDrawingPadding().fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SecretTitle(VIDEO_LABEL)
        when (video) {
            is VideoState.Ready -> PersonalVideo(video.bytes, onFailed, Modifier.fillMaxWidth().weight(1f))
            // Still being read (for example after turning the phone): nothing yet, never the error.
            VideoState.Loading -> Spacer(Modifier.weight(1f))
            VideoState.Absent, VideoState.Failed -> Text(
                "El vídeo no se puede abrir",
                color = p.onBackground,
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
        AmaButton("Volver", onBack, p.back, p.onBack, BUTTONS)
    }
}

/** The choice of photo for the puzzle (improvement 34): one thumbnail per photo. */
@Composable
fun PhotoPickScreen(photos: List<String>?, loadPhoto: suspend (String) -> PhotoState, onChoose: (String) -> Unit, onBack: () -> Unit) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier.amaBackground(p).safeDrawingPadding().fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SecretTitle("Elija una foto")
        val gridState = rememberLazyGridState()
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            state = gridState,
            modifier = Modifier.weight(1f).fillWidthUpTo(900.dp).amaLazyScroll(gridState),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(photos.orEmpty()) { index, name ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(PHOTO_SHAPE)
                        .border(3.dp, goldBorderBrush(p), PHOTO_SHAPE)
                        .clickable { onChoose(name) }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Foto ${index + 1}"
                        },
                ) {
                    val photo = rememberPhoto(name, loadPhoto)
                    if (photo is PhotoState.Ready) {
                        Image(photo.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        AmaButton("Volver", onBack, p.back, p.onBack, BUTTONS)
    }
}

/** The tile that slid in the last move and the square it came from, or null if the change was not one move. */
private fun lastSlide(before: SlidingPuzzle, after: SlidingPuzzle): Pair<Int, Int>? {
    if (before.hole == after.hole || after.hole !in SlidingPuzzle.neighbours(before.hole)) return null
    val tile = after.tiles[before.hole]
    return if (before.tiles[after.hole] == tile) tile to after.hole else null
}

/**
 * Draws the tiles of [puzzle] with the pieces of [image]. [slide] moves [moving] from its old square (0 to 1). Without
 * the photo, each tile is a plain square with its number, so the puzzle can still be solved.
 */
private fun DrawScope.drawPuzzle(
    puzzle: SlidingPuzzle,
    image: ImageBitmap?,
    plain: androidx.compose.ui.graphics.Color,
    ink: androidx.compose.ui.graphics.Color,
    numbers: TextMeasurer,
    moving: Pair<Int, Int>?,
    slide: Float,
) {
    val cell = size.width / SlidingPuzzle.SIDE
    val gap = if (puzzle.isSolved) 0f else cell * 0.025f
    val crop = image?.centreSquare()
    for (square in 0 until SlidingPuzzle.SIZE) {
        // Solved: the missing tile fills the hole and the whole photo shows.
        val tile = puzzle.tiles[square].takeIf { it != 0 } ?: if (puzzle.isSolved) SlidingPuzzle.SIZE else continue
        val target = Offset((square % SlidingPuzzle.SIDE) * cell, (square / SlidingPuzzle.SIDE) * cell)
        val at = if (moving != null && moving.first == tile && slide < 1f) {
            val from = Offset((moving.second % SlidingPuzzle.SIDE) * cell, (moving.second / SlidingPuzzle.SIDE) * cell)
            from + (target - from) * slide
        } else target
        val inner = Offset(at.x + gap / 2, at.y + gap / 2)
        val side = cell - gap
        if (image != null && crop != null) {
            val (origin, full) = crop
            val home = tile - 1
            val piece = full / SlidingPuzzle.SIDE
            drawImage(
                image,
                srcOffset = IntOffset(origin.x + (home % SlidingPuzzle.SIDE) * piece, origin.y + (home / SlidingPuzzle.SIDE) * piece),
                srcSize = IntSize(piece, piece),
                dstOffset = IntOffset(inner.x.roundToInt(), inner.y.roundToInt()),
                dstSize = IntSize(side.roundToInt(), side.roundToInt()),
            )
        } else {
            drawRoundRect(plain, topLeft = inner, size = Size(side, side), cornerRadius = CornerRadius(side * 0.08f))
            val label = numbers.measure(tile.toString(), TextStyle(color = ink, fontSize = (side * 0.4f).toSp(), fontWeight = FontWeight.Bold))
            drawText(label, topLeft = Offset(inner.x + (side - label.size.width) / 2, inner.y + (side - label.size.height) / 2))
        }
    }
}

/**
 * The board of the puzzle: a square with the tiles. A tap on a tile calls [onTap] with its number; [SecretState.tap]
 * decides if it moves. With [animations], the tile that moved slides into place and the solved puzzle gets confetti.
 */
@Composable
private fun PuzzleBoard(
    puzzle: SlidingPuzzle,
    photo: PhotoState,
    animations: Boolean,
    celebrate: Boolean,
    onCelebrated: () -> Unit,
    onTap: (Int) -> Unit,
    modifier: Modifier,
) {
    val p = LocalAmaPalette.current
    val current by rememberUpdatedState(puzzle)
    val tap by rememberUpdatedState(onTap)
    // The puzzle drawn last, to know which tile slid. A plain holder, not state: it is only read here.
    val last = remember { arrayOf(puzzle) }
    val moving = remember(puzzle) { lastSlide(last[0], puzzle).also { last[0] = puzzle } }
    val slide = remember { Animatable(1f) }
    var slidFor by remember { mutableStateOf<SlidingPuzzle?>(null) }
    LaunchedEffect(puzzle) {
        if (moving != null && animations) {
            slide.snapTo(0f)
            slidFor = puzzle
            slide.animateTo(1f, tween(SLIDE_MILLIS, easing = LinearEasing))
        }
    }
    val confetti = remember { Animatable(0f) }
    LaunchedEffect(celebrate) {
        // Also when a new shuffle cuts the celebration: a cancelled animation keeps its last value, and the confetti
        // would stay still over the new puzzle.
        confetti.snapTo(0f)
        if (!celebrate) return@LaunchedEffect
        if (animations) confetti.animateTo(1f, tween(CONFETTI_MILLIS, easing = LinearEasing))
        onCelebrated()
    }
    val image = (photo as? PhotoState.Ready)?.image
    val numbers = rememberTextMeasurer()
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(PHOTO_SHAPE)
            .border(3.dp, goldBorderBrush(p), PHOTO_SHAPE)
            .padding(6.dp)
            .semantics {
                contentDescription = if (puzzle.isSolved) "Puzle resuelto" else "Puzle: toque una ficha junto al hueco"
            }
            .pointerInput(Unit) {
                detectTapGestures { at ->
                    val cell = size.width / SlidingPuzzle.SIDE.toFloat()
                    val column = (at.x / cell).toInt().coerceIn(0, SlidingPuzzle.SIDE - 1)
                    val row = (at.y / cell).toInt().coerceIn(0, SlidingPuzzle.SIDE - 1)
                    val tile = current.tiles[row * SlidingPuzzle.SIDE + column]
                    if (tile != 0) tap(tile)
                }
            },
    ) {
        val progress = if (moving == null || !animations) 1f else if (slidFor == puzzle) slide.value else 0f
        drawPuzzle(puzzle, image, p.card, p.onCard, numbers, moving, progress)
        if (animations && confetti.value > 0f) drawConfetti(confetti.value)
    }
}

/**
 * The sliding puzzle (improvement 34): the board, the photo as a model, the counter and the buttons «Pista»,
 * «Desordenar» and «Volver». Portrait: one column; landscape: the board on the left.
 */
@Composable
fun PuzzleScreen(
    photoName: String,
    puzzle: SlidingPuzzle,
    moves: Int,
    justSolved: Boolean,
    animations: Boolean,
    loadPhoto: suspend (String) -> PhotoState,
    onTap: (Int) -> Unit,
    onHint: () -> Unit,
    onShuffle: () -> Unit,
    onCelebrated: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    val photo = rememberPhoto(photoName, loadPhoto)
    BoxWithConstraints(modifier = Modifier.amaBackground(p).safeDrawingPadding().fillMaxSize()) {
        val board = @Composable { modifier: Modifier ->
            PuzzleBoard(puzzle, photo, animations, justSolved, onCelebrated, onTap, modifier)
        }
        val status = @Composable {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                if (puzzle.isSolved) Text("¡Puzle resuelto!", color = p.bannerTitle, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Movimientos: $moves", color = p.onBackground, fontSize = 22.sp)
                if (photo == PhotoState.Failed) Text("La foto no se puede abrir", color = p.onBackground, fontSize = 20.sp)
            }
        }
        val model = @Composable {
            // The whole photo, small: the model the player copies, like the Reto of a game.
            val ready = photo as? PhotoState.Ready
            if (ready != null) {
                val (origin, side) = ready.image.centreSquare()
                Canvas(
                    modifier = Modifier.size(96.dp).clip(RoundedCornerShape(10.dp)).border(2.dp, goldBorderBrush(p), RoundedCornerShape(10.dp))
                        .semantics { contentDescription = "Modelo" },
                ) {
                    drawImage(ready.image, srcOffset = origin, srcSize = IntSize(side, side), dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
                }
            }
        }
        val buttons = @Composable { modifier: Modifier ->
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmaButton("Pista", onHint, p.hint, p.onHint, Modifier.weight(1f), enabled = !puzzle.isSolved)
                    AmaButton("Desordenar", onShuffle, p.undo, p.onUndo, Modifier.weight(1f))
                }
                AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth())
            }
        }
        if (maxWidth > maxHeight) {
            Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                board(Modifier.fillMaxHeight())
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().amaVerticalScroll(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    SecretTitle("Puzle")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        model()
                        status()
                    }
                    buttons(Modifier.fillWidthUpTo(420.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().amaVerticalScroll().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SecretTitle("Puzle")
                board(Modifier.fillWidthUpTo(560.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    model()
                    status()
                }
                buttons(Modifier.fillWidthUpTo(560.dp))
            }
        }
    }
}
