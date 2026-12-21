package app.zor.ama

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import app.zor.ama.core.SecretTaps
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The main menu (GUIA.md section 10, improvement 26): the app picture, the dedication (23) and the buttons.
 * "Continuar" only with a saved game (section 8). "Reto del día" (16) starts the game of the day. "Mis partidas" (3) opens the saved games. "Ajustes" opens the settings (25) and "Ayuda" the help (27). Portrait: everything in one column. Landscape: the picture on the
 * left, the dedication and the buttons on the right, so the picture does not shrink.
 */
@Composable
fun MenuScreen(
    hasSave: Boolean,
    busy: Boolean,
    message: String?,
    onNew: () -> Unit,
    onContinue: () -> Unit,
    onDaily: () -> Unit,
    onLibrary: () -> Unit,
    onSettings: () -> Unit,
    creating: Boolean = false,
    onJourney: () -> Unit = {},
    onSecretTap: () -> Unit = {},
    greetings: List<String> = emptyList(),
    confetti: Boolean = false,
    animations: Boolean = true,
    onConfettiDone: () -> Unit = {},
    onHelp: () -> Unit = {},
    secretTapCount: Int = 0,
    onSecretTapsExpired: () -> Unit = {},
    appVersion: String = "",
) {
    // A pause longer than the one allowed between two taps turns the halo off.
    LaunchedEffect(secretTapCount) {
        if (secretTapCount > 0) {
            delay(SecretTaps.MAX_GAP_MILLIS)
            onSecretTapsExpired()
        }
    }
    // The halo grows with each tap and is full one tap before the corner opens.
    val halo by animateFloatAsState(
        secretTapCount / (SecretTaps.TAPS - 1f),
        if (animations) tween(HALO_MILLIS) else snap(),
    )
    val palette = LocalAmaPalette.current
    BoxWithConstraints(
        modifier = Modifier
            .amaBackground(palette)
            .safeDrawingPadding()
            .fillMaxSize(),
    ) {
        val picture = @Composable { modifier: Modifier ->
            Image(
                painter = appPicture(),
                contentDescription = "Ajedrez Maestro y Aprendiz",
                contentScale = ContentScale.Fit,
                // Without a dedication, the taps of the secret corner go to the picture (improvement 33).
                modifier = modifier.secretTaps(!PERSONAL_BUILD, onSecretTap).secretHalo { if (PERSONAL_BUILD) 0f else halo }.padding(24.dp).widthIn(max = 480.dp).let {
                    // The picture in a gold frame with a shadow, like the boards (DISENO.md, step 6). It is square.
                    if (!palette.polished) it
                    else it.fitSquare()
                        .shadow(10.dp, PICTURE_SHAPE, clip = false, ambientColor = AmaTokens.Shadow, spotColor = AmaTokens.Shadow)
                        .clip(PICTURE_SHAPE)
                        .border(3.dp, goldBorderBrush(palette), PICTURE_SHAPE)
                },
            )
        }
        val options = @Composable { scope: ColumnScope ->
            with(scope) { MenuOptions(hasSave, busy, message, onNew, onContinue, onDaily, onLibrary, onSettings, onJourney, onSecretTap, { halo }, greetings, onHelp, appVersion) }
        }
        if (maxWidth > maxHeight) {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                picture(Modifier.weight(1f).fillMaxHeight())
                // Scrolls: on a phone turned sideways the buttons are taller than the screen.
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().amaVerticalScroll(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) { options(this) }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                picture(Modifier.weight(1f, fill = false))
                // Scrolls: with a saved game, a message and a large font the buttons can be taller than the screen. The
                // picture shrinks first; the buttons only scroll when even that is not enough.
                Column(
                    modifier = Modifier.amaVerticalScroll(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { options(this) }
            }
        }
        // Making a 4x4 game can take up to about 1.6 s on the test phone. The buttons are off meanwhile (busy); this
        // says why. It sits over the menu, so nothing moves and it shows on a phone turned sideways too.
        // A polite live region that is always there: the card appears inside it, and TalkBack reads "Creando la partida".
        Box(Modifier.align(Alignment.Center).semantics { liveRegion = LiveRegionMode.Polite }) {
            if (rememberDelayed(creating, CREATING_WAIT_MILLIS)) HourglassCard()
        }
        GreetingConfetti(confetti, animations, onConfettiDone, Modifier.matchParentSize())
    }
}

/**
 * The confetti of a greeting (GUIA.md section 10, improvement 35): it falls once over the whole menu. It only draws, so
 * the taps reach the buttons under it. With Animaciones off there is none, and [onDone] is called at once.
 */
@Composable
private fun GreetingConfetti(active: Boolean, animations: Boolean, onDone: () -> Unit, modifier: Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        // Also when the player leaves the menu before it ends: coming back does not repeat it.
        try {
            if (animations) {
                progress.snapTo(0f)
                // After the menu has appeared (improvement 9), so the confetti is seen whole.
                delay(APPEAR_MILLIS.toLong())
                progress.animateTo(1f, tween(CONFETTI_MILLIS, easing = LinearEasing))
            }
        } finally {
            onDone()
        }
    }
    if (active && animations) Canvas(modifier) { drawConfetti(progress.value) }
}

/**
 * Sends each tap to [onTap] when [active] (GUIA.md section 10, improvement 33). A plain pointer input, not `clickable`:
 * no ripple, no sound and no role or label for the screen reader. It is a secret.
 */
private fun Modifier.secretTaps(active: Boolean, onTap: () -> Unit): Modifier =
    if (!active) this else pointerInput(onTap) { detectTapGestures { onTap() } }

/**
 * The hint of the secret corner (improvement 33): a golden light behind what is tapped, which also grows a little.
 * [level] goes from 0 (nothing to see) to 1. It only draws: the screen reader gets nothing.
 */
private fun Modifier.secretHalo(level: () -> Float): Modifier =
    graphicsLayer {
        scaleX = 1f + HALO_GROWTH * level()
        scaleY = scaleX
    }.drawBehind {
        val value = level()
        if (value <= 0f) return@drawBehind
        // A circle flattened to the shape of the text, a bit larger than it.
        val radius = size.width * 0.6f
        scale(1f, (size.height / (2 * radius)).coerceAtMost(1f)) {
            drawCircle(
                Brush.radialGradient(
                    0f to AmaTokens.GoldMid.copy(alpha = 0.75f * value),
                    0.6f to AmaTokens.GoldMid.copy(alpha = 0.45f * value),
                    1f to Color.Transparent,
                    radius = radius,
                ),
                radius,
            )
        }
    }

/** The corners of the picture follow its size: with a fixed radius a large picture showed the black corners of the file. */
private val PICTURE_SHAPE = RoundedCornerShape(18)

private const val HALO_MILLIS = 150
private const val HALO_GROWTH = 0.06f

/** The wait before the hourglass appears: a quick game (3x3 takes under 0.3 s) shows nothing. */
private const val CREATING_WAIT_MILLIS = 300L

/** Shows [active] only after [delayMillis], so a quick action shows nothing. */
@Composable
private fun rememberDelayed(active: Boolean, delayMillis: Long): Boolean {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        shown = false
        if (active) {
            delay(delayMillis)
            shown = true
        }
    }
    return active && shown
}

/**
 * A square as large as the space allows, in width and in height. `aspectRatio` with the height first made the picture wider
 * than its half of a wide window, and the left edge was cut (GUIA.md section 10, improvement 39).
 */
private fun Modifier.fitSquare(): Modifier = layout { measurable, constraints ->
    val side = minOf(constraints.maxWidth, constraints.maxHeight)
    val placeable = measurable.measure(Constraints.fixed(side, side))
    layout(side, side) { placeable.place(0, 0) }
}

/** The dedication, the message (if any) and the buttons, one under the other. */
@Composable
private fun ColumnScope.MenuOptions(
    hasSave: Boolean,
    busy: Boolean,
    message: String?,
    onNew: () -> Unit,
    onContinue: () -> Unit,
    onDaily: () -> Unit,
    onLibrary: () -> Unit,
    onSettings: () -> Unit,
    onJourney: () -> Unit,
    onSecretTap: () -> Unit,
    halo: () -> Float,
    greetings: List<String>,
    onHelp: () -> Unit,
    appVersion: String,
) {
    val palette = LocalAmaPalette.current
    // The greetings of today (improvement 35), over the dedication.
    for (greeting in greetings) {
        Text(
            greeting,
            color = palette.bannerTitle,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
        )
    }
    // DEDICATION is generated from local.properties (shared/build.gradle.kts). Empty: no dedication line.
    if (PERSONAL_BUILD) {
        Text(
            DEDICATION,
            // The classic serif in gold, like the titles (DISENO.md, step 6).
            color = palette.bannerTitle,
            fontFamily = AmaFonts.title(),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp).secretTaps(true, onSecretTap).secretHalo(halo)
                // Room for the halo inside its own bounds: the column scrolls, so it cuts what goes outside.
                .padding(vertical = 10.dp),
        )
    }
    if (message != null) {
        Text(message, color = palette.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
    }
    val buttons = Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp).padding(bottom = 16.dp)
    if (hasSave) AmaButton("Continuar", onContinue, palette.back, palette.onBack, buttons, enabled = !busy)
    // The same game for everyone on the same day (GUIA.md section 10, improvement 16).
    AmaButton("Reto del día", onDaily, palette.hint, palette.onHint, buttons, enabled = !busy)
    AmaButton(
        if (hasSave) "Nueva partida" else "Jugar",
        onNew,
        if (hasSave) palette.undo else palette.back,
        if (hasSave) palette.onUndo else palette.onBack,
        buttons,
        enabled = !busy,
    )
    AmaButton("Mis partidas", onLibrary, palette.card, palette.onCard, buttons, enabled = !busy, height = 52.dp)
    // The journey with prizes (improvement 32).
    AmaButton("Viaje", onJourney, palette.card, palette.onCard, buttons, enabled = !busy, height = 52.dp)
    AmaButton("Ajustes", onSettings, palette.card, palette.onCard, buttons, enabled = !busy, height = 52.dp)
    // The rules of the game and the version (improvement 27), under the settings and as small.
    AmaButton("Ayuda", onHelp, palette.card, palette.onCard, buttons, enabled = !busy, height = 52.dp)
    // The version, small and quiet (GUIA.md section 10, improvement 39).
    if (appVersion.isNotBlank()) {
        Text(
            "Versión $appVersion",
            color = palette.onBackground.copy(alpha = 0.7f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}
