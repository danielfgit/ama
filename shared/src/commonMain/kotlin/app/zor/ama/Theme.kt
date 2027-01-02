package app.zor.ama

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.zor.ama.core.MAX_STARS
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Colours of the screen around the boards (phase 6 design). The boards, pieces and frames do not change with the
 * palette ([BoardColors]). Three palettes: [AmaPalettes.Noche] (dark, the default), [AmaPalettes.Dia] (light) and
 * [AmaPalettes.AltoContraste] (high contrast), chosen in the settings (GUIA.md section 10, improvements 13 and 20).
 * Every "on" colour is the text on the colour of the same name.
 */
class AmaPalette(
    val name: String,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val onBackground: Color,
    val card: Color,
    val cardBorder: Color,
    val onCard: Color,
    val undo: Color,
    val onUndo: Color,
    val back: Color,
    val onBack: Color,
    val disabled: Color,
    val onDisabled: Color,
    val hint: Color,
    val onHint: Color,
    val banner: Color,
    val progressDone: Color,
    val progressPending: Color,
    /** The button that deletes something (Mis partidas, "Borrar"). */
    val danger: Color,
    val onDanger: Color,
    /**
     * The polished look of docs/DISENO.md: light and shadow on the background, cards, buttons, boards and pieces. False
     * only for high contrast, which stays flat (GUIA.md section 10, improvement 20).
     */
    val polished: Boolean = true,
    /** The soft light behind the boards and the vignette at the edges of the screen (DISENO.md, step 4). */
    val backgroundLight: Color = Color.Transparent,
    val vignette: Color = Color.Transparent,
    /** The colour of a title on the banner: gold on navy, the normal text on a light banner. */
    val bannerTitle: Color = onBackground,
) {
    val background: Brush get() = Brush.verticalGradient(listOf(backgroundTop, backgroundBottom))
}

object AmaPalettes {
    /** Navy background with gold and cream cards. Needs light status bar icons. */
    val Noche = AmaPalette(
        name = "Noche",
        backgroundTop = Color(0xFF14246B),
        backgroundBottom = Color(0xFF0A1238),
        onBackground = Color(0xFFFFF3CF),
        card = Color(0xFFF3E6C4),
        cardBorder = Color(0xFFFFD54F),
        onCard = Color(0xFF1B2440),
        undo = Color(0xFF2F6FE0),
        onUndo = Color(0xFFFFFFFF),
        back = Color(0xFFFFD54F),
        onBack = Color(0xFF1B2440),
        disabled = Color(0xFF3A4678),
        onDisabled = Color(0xFFB8BFDA),
        hint = Color(0xFF1F7A3A),
        onHint = Color(0xFFFFFFFF),
        banner = Color(0xFF0B1744),
        progressDone = Color(0xFFFFD54F),
        progressPending = Color(0xFF3A4678),
        danger = Color(0xFFB3261E),
        onDanger = Color(0xFFFFFFFF),
        backgroundLight = Color(0xFF3A55C8).copy(alpha = 0.45f),
        vignette = AmaTokens.NavyDeep.copy(alpha = 0.70f),
        bannerTitle = AmaTokens.GoldBright,
    )

    /**
     * Light mode (GUIA.md section 10, improvement 13): cream background, white cards, navy text and gold. Every text
     * has a WCAG contrast of 4.5:1 or more on its background (PaletteTest). Needs dark status bar icons.
     */
    val Dia = AmaPalette(
        name = "Día",
        backgroundTop = Color(0xFFFFF8E7),
        backgroundBottom = Color(0xFFF1E3BF),
        onBackground = Color(0xFF14246B),
        card = Color(0xFFFFFFFF),
        cardBorder = Color(0xFFC9940A),
        onCard = Color(0xFF1B2440),
        undo = Color(0xFF2459C4),
        onUndo = Color(0xFFFFFFFF),
        back = Color(0xFFFFD54F),
        onBack = Color(0xFF1B2440),
        disabled = Color(0xFFD6D9E6),
        onDisabled = Color(0xFF4A5270),
        hint = Color(0xFF1F7A3A),
        onHint = Color(0xFFFFFFFF),
        banner = Color(0xFFFFFFFF),
        progressDone = Color(0xFFC9940A),
        progressPending = Color(0xFFD6D9E6),
        danger = Color(0xFFB3261E),
        onDanger = Color(0xFFFFFFFF),
        backgroundLight = Color.White.copy(alpha = 0.70f),
        vignette = AmaTokens.GoldBase.copy(alpha = 0.18f),
    )

    /**
     * High contrast (GUIA.md section 10, improvement 20): a black background, white text and yellow accents. Every text
     * has a WCAG contrast of 7:1 or more on its background (PaletteTest). Needs light status bar icons.
     */
    val AltoContraste = AmaPalette(
        name = "Alto contraste",
        backgroundTop = Color(0xFF000000),
        backgroundBottom = Color(0xFF000000),
        onBackground = Color(0xFFFFFFFF),
        card = Color(0xFFFFFFFF),
        cardBorder = Color(0xFFFFE600),
        onCard = Color(0xFF000000),
        undo = Color(0xFF0000FF),
        onUndo = Color(0xFFFFFFFF),
        back = Color(0xFFFFE600),
        onBack = Color(0xFF000000),
        disabled = Color(0xFF404040),
        onDisabled = Color(0xFFFFFFFF),
        hint = Color(0xFF006400),
        onHint = Color(0xFFFFFFFF),
        banner = Color(0xFF000000),
        progressDone = Color(0xFFFFE600),
        progressPending = Color(0xFF808080),
        danger = Color(0xFFA00000),
        onDanger = Color(0xFFFFFFFF),
        polished = false,
    )

    /** The palette of the settings: [AltoContraste] with high contrast (it wins over the light mode), [Dia] in light mode, [Noche] otherwise. */
    fun of(lightMode: Boolean, highContrast: Boolean = false): AmaPalette = when {
        highContrast -> AltoContraste
        lightMode -> Dia
        else -> Noche
    }
}

val LocalAmaPalette = staticCompositionLocalOf { AmaPalettes.Noche }

/** Size of the small lines of a card: 15 sp, smaller when the line does not fit the width. */
private val CardTextSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 15.sp)

/**
 * A rounded card with a label and a big value, like "Movimientos 3" in the design picture. [detail] is an optional
 * small line under the value, for example "Mínimo: 4".
 */
@Composable
fun InfoCard(label: String, value: String, modifier: Modifier = Modifier, detail: String? = null, inline: Boolean = false) {
    val p = LocalAmaPalette.current
    if (inline) {
        // Label and value on one line: a card that is only half as high, for the panel beside the Reto board.
        Row(
            modifier = modifier
                .amaCard(p, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = p.onCard, fontSize = 15.sp, maxLines = 1)
            Text(value, color = p.onCard, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        return
    }
    Column(
        modifier = modifier
            .amaCard(p, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // One line that shrinks to fit: with a big system font "Movimientos" must not break in the middle of the word.
        Text(label, color = p.onCard, maxLines = 1, autoSize = CardTextSize)
        Text(value, color = p.onCard, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (detail != null) Text(detail, color = p.onCard, autoSize = CardTextSize)
    }
}

/** "Reto" over "3 / 7", with one segment per challenge: done and current in gold, the rest dim. */
@Composable
fun ProgressCard(number: Int, count: Int, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .amaCard(p, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        // Label and number on one line: the panel beside the Reto board is short on a phone of 360 x 820 dp.
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Reto", color = p.onCard, fontSize = 15.sp, maxLines = 1)
            Text("$number / $count", color = p.onCard, fontSize = 22.sp, fontWeight = FontWeight.Bold, softWrap = false)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (i in 1..count) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .let {
                            // A done segment is a small gold gem, lit from the top left.
                            if (i <= number && p.polished) it.background(Brush.verticalGradient(listOf(AmaTokens.GoldGlint, p.progressDone, AmaTokens.GoldBase)), RoundedCornerShape(5.dp))
                            else it.background(if (i <= number) p.progressDone else p.progressPending, RoundedCornerShape(5.dp))
                        }
                        .border(1.dp, p.onCard.copy(alpha = 0.5f), RoundedCornerShape(5.dp)),
                )
            }
        }
    }
}

/** Width of the coloured frame an [AmaButton] can get (the soft hint "Mover", improvement 31). */
val FRAME_BORDER = 4.dp

/**
 * Big button for elderly players: at least [height] high (64 dp by default), text of 22 sp. A disabled button is plain
 * grey. [fontSize] and [horizontalPadding] let three buttons share a row of a narrow phone. With [wrap] a long text goes on
 * several lines instead of shrinking (the help, GUIA.md section 10, improvement 27).
 */
@Composable
fun AmaButton(
    text: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 64.dp,
    fontSize: TextUnit = 22.sp,
    horizontalPadding: Dp = 12.dp,
    frame: Color? = null,
    wrap: Boolean = false,
) {
    val p = LocalAmaPalette.current
    val interaction = remember { MutableInteractionSource() }
    val polish = enabled && p.polished
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height).amaRaised(p, container, content, polish, interaction).amaFocusRing(interaction),
        interactionSource = interaction,
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        // A button with the card colour gets the gold border of the cards: in light mode a white button on cream
        // would hardly show its edge.
        // [frame] replaces it: the soft hint ties "Mover" to the orange mark of the piece (improvement 31).
        border = if (enabled && frame != null) BorderStroke(FRAME_BORDER, frame) else if (enabled && container == p.card) BorderStroke(2.dp, if (p.polished) goldBorderBrush(p) else SolidColor(p.cardBorder)) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (polish) Color.Transparent else container,
            contentColor = content,
            disabledContainerColor = p.disabled,
            disabledContentColor = p.onDisabled,
        ),
    ) {
        // One line that shrinks to fit: with a big system font "Reiniciar" must not be cut. A long text with
        // [wrap] goes on several lines instead, at its size.
        if (wrap) {
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = fontSize, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
        } else {
            Text(
                text,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = fontSize * 0.5f, maxFontSize = fontSize),
            )
        }
    }
}

/**
 * A button like [AmaButton] with a picture instead of text, for buttons that must not be cut on a narrow phone
 * (GUIA.md section 10, improvement 22). [icon] draws in a square of [iconSize] with the colour of the button text, so a
 * disabled button gets the disabled colour. [outline] is an optional border. [description] is what a screen reader says.
 */
@Composable
fun AmaIconButton(
    description: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 64.dp,
    iconSize: Dp = 32.dp,
    outline: BorderStroke? = null,
    icon: DrawScope.(Color) -> Unit,
) {
    val p = LocalAmaPalette.current
    val interaction = remember { MutableInteractionSource() }
    val polish = enabled && p.polished
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height).amaRaised(p, container, content, polish, interaction).amaFocusRing(interaction).semantics { contentDescription = description },
        interactionSource = interaction,
        contentPadding = PaddingValues(horizontal = 4.dp),
        // [outline] (for example the chosen level) wins over the gold border of the cards.
        border = outline ?: if (enabled && container == p.card) BorderStroke(2.dp, if (p.polished) goldBorderBrush(p) else SolidColor(p.cardBorder)) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (polish) Color.Transparent else container,
            contentColor = content,
            disabledContainerColor = p.disabled,
            disabledContentColor = p.onDisabled,
        ),
    ) {
        val ink = LocalContentColor.current
        Canvas(modifier = Modifier.size(iconSize)) { icon(ink) }
    }
}

/**
 * The stars of a challenge (GUIA.md section 10, improvement 14): [stars] gold stars out of [MAX_STARS]. Drawn in code,
 * not with the character ★, which Android can show as an emoji (the same reason as the pieces). [outline] goes around
 * every star, so a missing star still shows its shape on the background.
 */
@Composable
fun StarRow(stars: Int, starSize: Dp, outline: Color, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Row(
        modifier = modifier.semantics { contentDescription = "$stars de $MAX_STARS estrellas" },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(MAX_STARS) { i ->
            Canvas(modifier = Modifier.size(starSize)) {
                val path = starPath(size.minDimension)
                if (i < stars) drawPath(path, p.cardBorder)
                drawPath(path, if (i < stars) outline else outline.copy(alpha = 0.55f), style = Stroke(width = size.minDimension * 0.07f))
            }
        }
    }
}

/** A five-pointed star in a square of [side], point up. */
internal fun starPath(side: Float): Path {
    val center = side / 2
    val outer = side * 0.48f
    val inner = outer * 0.45f
    return Path().apply {
        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = -PI / 2 + i * PI / 5
            val x = center + (radius * cos(angle)).toFloat()
            val y = center + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

/**
 * The round button "Empezar otra vez" (GUIA.md section 10, improvement 4): a circular arrow drawn in code, like the
 * stars, because a character can turn into an emoji on Android. [size] is 44 dp or more, so a finger hits it.
 */
@Composable
fun AgainButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val p = LocalAmaPalette.current
    Box(
        modifier = modifier
            .size(size)
            // Polished: the round button is a small card, like the panel (DISENO.md, step 4).
            .amaCard(p, CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Empezar esta partida otra vez" },
        contentAlignment = Alignment.Center,
    ) {
        val ink = p.onCard
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val stroke = this.size.minDimension * 0.14f
            val radius = this.size.minDimension / 2f - stroke
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            // An open circle: from 1:30 clockwise to 10:30, with the gap at the top.
            drawArc(
                color = ink,
                startAngle = -45f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            // The arrow head at the end of the arc (10:30), pointing along the circle.
            val end = Math.toRadians(225.0)
            val tip = Offset(center.x + radius * cos(end).toFloat(), center.y + radius * sin(end).toFloat())
            val dir = Offset(-sin(end).toFloat(), cos(end).toFloat()) // Clockwise tangent.
            val side = Offset(-dir.y, dir.x)
            val len = stroke * 2.2f
            val head = Path().apply {
                moveTo(tip.x + dir.x * len, tip.y + dir.y * len)
                lineTo(tip.x + side.x * len * 0.8f, tip.y + side.y * len * 0.8f)
                lineTo(tip.x - side.x * len * 0.8f, tip.y - side.y * len * 0.8f)
                close()
            }
            drawPath(head, ink)
        }
    }
}

/** True when the status bar icons must be dark: only with the light palette (high contrast is black). */
internal fun isLightBackground(lightMode: Boolean, highContrast: Boolean): Boolean = lightMode && !highContrast

/** Elevation of the shadow of polished cards and buttons (DISENO.md section 5). */
val CARD_ELEVATION = 3.dp
val BUTTON_ELEVATION = 4.dp

/**
 * The background of a screen (DISENO.md, step 4): the gradient of [p], a soft light behind the boards (upper middle)
 * and a vignette at the edges. With high contrast only the plain background.
 */
fun Modifier.amaBackground(p: AmaPalette): Modifier = background(p.background).let {
    if (!p.polished) it else it.drawBehind {
        drawRect(Brush.radialGradient(listOf(p.backgroundLight, Color.Transparent), center = Offset(size.width / 2, size.height * 0.4f), radius = size.maxDimension * 0.55f))
        drawRect(Brush.radialGradient(0.6f to Color.Transparent, 1f to p.vignette, center = center, radius = size.maxDimension * 0.75f))
    }
}

/** The gold of a polished border: lit at the top, in shadow at the bottom (DISENO.md section 5). */
fun goldBorderBrush(p: AmaPalette): Brush =
    if (p === AmaPalettes.Dia) Brush.verticalGradient(listOf(AmaTokens.GoldMid, p.cardBorder, AmaTokens.GoldShadow))
    else Brush.verticalGradient(listOf(AmaTokens.GoldGlint, p.cardBorder, AmaTokens.GoldBase))

/** The lit top and the bottom of a polished card. The text is on the card colour or a lighter one (PaletteTest). */
fun cardTop(p: AmaPalette): Color = lerp(p.card, Color.White, 0.45f)

/**
 * A card (DISENO.md, step 4): parchment lit from the top, a bevelled gold border and a small shadow. With high contrast
 * the flat card and border of before.
 */
fun Modifier.amaCard(p: AmaPalette, shape: Shape): Modifier =
    if (!p.polished) background(p.card, shape).border(2.dp, p.cardBorder, shape)
    else shadow(CARD_ELEVATION, shape, clip = false, ambientColor = AmaTokens.Shadow, spotColor = AmaTokens.Shadow)
        .background(Brush.verticalGradient(listOf(cardTop(p), p.card)), shape)
        .border(2.dp, goldBorderBrush(p), shape)

/**
 * A raised button (DISENO.md, step 4): a gradient of [container], a light edge at the top and a shadow. It sinks
 * [AmaTokens.ButtonPressDepth] and loses the shadow while pressed. The gradient never lowers the contrast of the text
 * ([content]): with light text it only gets darker, with dark text only lighter.
 */
@Composable
private fun Modifier.amaRaised(p: AmaPalette, container: Color, content: Color, polish: Boolean, interaction: MutableInteractionSource): Modifier {
    if (!polish) return this
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(percent = 50)
    val lightText = content.luminance() > 0.5f
    val top = if (lightText) container else lerp(container, Color.White, 0.30f)
    val bottom = if (lightText) lerp(container, Color.Black, 0.22f) else container
    return graphicsLayer { translationY = if (pressed) AmaTokens.ButtonPressDepth.toPx() else 0f }
        .shadow(if (pressed) 0.dp else BUTTON_ELEVATION, shape, clip = false, ambientColor = AmaTokens.Shadow, spotColor = AmaTokens.Shadow)
        .background(Brush.verticalGradient(listOf(top, bottom)), shape)
        .border(1.dp, Brush.verticalGradient(0f to Color.White.copy(alpha = 0.55f), 0.5f to Color.Transparent), shape)
}

/** The lit top of a polished banner (DISENO.md, step 4). Its texts keep their contrast on it (PaletteTest). */
fun bannerTop(p: AmaPalette): Color = lerp(p.banner, Color.White, 0.08f)

/**
 * [fraction] of the width, but never more than [max], centred in that space. `fillMaxWidth(f).widthIn(max)` does not limit
 * anything: the first one fixes the width, and a fixed width ignores a smaller maximum.
 */
internal fun Modifier.fillWidthUpTo(max: Dp, fraction: Float = 1f): Modifier =
    fillMaxWidth(fraction).wrapContentWidth().widthIn(max = max).fillMaxWidth()
