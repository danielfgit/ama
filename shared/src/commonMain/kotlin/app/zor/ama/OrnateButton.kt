package app.zor.ama

import app.zor.ama.core.PieceType
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The velvets of the rococo buttons. All are dark, so the light gold text is easy to read on them. */
internal object Velvet {
    val Ruby = Color(0xFF7A1232)
    val Emerald = Color(0xFF0F5540)
    val Plum = Color(0xFF4A1A6B)
}

/**
 * A button of the secret corner in rococo style (GUIA.md section 10, improvement 33): velvet, a double gold frame,
 * scrolls in the corners, a shell above and below and a rosette at each side.
 */
@Composable
internal fun OrnateButton(text: String, onClick: () -> Unit, velvet: Color, enabled: Boolean, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    val shape = RoundedCornerShape(28.dp)
    val gold = goldBorderBrush(p)
    Box(
        modifier = modifier
            .fillMaxWidth(0.9f)
            .widthIn(max = 460.dp)
            .heightIn(min = 108.dp)
            .alpha(if (enabled) 1f else 0.6f)
            .shadow(10.dp, shape, clip = false, ambientColor = AmaTokens.Shadow, spotColor = AmaTokens.Shadow)
            .clip(shape)
            .drawBehind { ornaments(velvet, gold) }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            modifier = Modifier.padding(horizontal = 52.dp, vertical = 28.dp),
            style = TextStyle(
                color = AmaTokens.GoldGlint,
                fontFamily = AmaFonts.title(),
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 30.sp),
        )
    }
}

/** The paper of the envelope. */
private val Parchment = listOf(Color(0xFFFFF4D6), Color(0xFFF1DFB2), Color(0xFFD9BF85))
private val PaperFold = Color(0xFFB08F52)

/**
 * The button of the letter: a sealed envelope with a gold frame and a ruby wax seal with a knight. It has no text:
 * [description] is what a screen reader says.
 */
@Composable
internal fun SealedLetterButton(description: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    val shape = RoundedCornerShape(14.dp)
    val gold = goldBorderBrush(p)
    Box(
        modifier = modifier
            .fillMaxWidth(0.9f)
            .widthIn(max = 460.dp)
            .aspectRatio(1.9f)
            .alpha(if (enabled) 1f else 0.6f)
            .shadow(12.dp, shape, clip = false, ambientColor = AmaTokens.Shadow, spotColor = AmaTokens.Shadow)
            .clip(shape)
            .drawBehind { envelope(gold) }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        // The seal closes the flap, a little below the centre.
        Box(
            Modifier.align(BiasAlignment(0f, 0.25f)).size(92.dp).drawBehind { waxSeal() },
            contentAlignment = Alignment.Center,
        ) {
            PieceIcons.piece(PieceType.KNIGHT, AmaTokens.GoldMid)?.let { Image(it, contentDescription = null, Modifier.size(50.dp)) }
        }
    }
}

private fun DrawScope.envelope(gold: Brush) {
    drawRect(Brush.verticalGradient(Parchment))
    val w = size.width
    val h = size.height
    val tip = Offset(w / 2, h * 0.62f)
    val line = 1.5.dp.toPx()
    // The folds of the bottom, then the flap with its shadow.
    drawLine(PaperFold, Offset(0f, h), Offset(w * 0.36f, h * 0.45f), strokeWidth = line)
    drawLine(PaperFold, Offset(w, h), Offset(w * 0.64f, h * 0.45f), strokeWidth = line)
    val flap = Path().apply {
        moveTo(0f, 0f)
        lineTo(tip.x, tip.y)
        lineTo(w, 0f)
        close()
    }
    drawPath(flap, Brush.verticalGradient(listOf(Parchment[1], Parchment[0]), endY = tip.y))
    drawPath(flap, PaperFold, style = Stroke(line * 1.5f))
    frame(gold, inset = 2.5.dp.toPx(), radius = 12.dp.toPx(), width = 5.dp.toPx())
    frame(gold, inset = 9.dp.toPx(), radius = 7.dp.toPx(), width = 1.5.dp.toPx())
    for (x in listOf(1f, -1f)) for (y in listOf(1f, -1f)) scale(x, y) { scroll(gold) }
}

private fun DrawScope.waxSeal() {
    val r = size.minDimension / 2
    val wax = Brush.radialGradient(listOf(lerp(Velvet.Ruby, Color.White, 0.2f), Velvet.Ruby, lerp(Velvet.Ruby, Color.Black, 0.3f)), radius = r * 1.3f)
    // The irregular edge of the wax: overlapping drops around a disc.
    for ((dx, dy, s) in listOf(
        Triple(0f, -0.74f, 0.25f), Triple(0.55f, -0.52f, 0.22f), Triple(0.74f, 0.05f, 0.26f), Triple(0.5f, 0.57f, 0.23f),
        Triple(-0.08f, 0.73f, 0.27f), Triple(-0.6f, 0.46f, 0.22f), Triple(-0.75f, -0.1f, 0.24f), Triple(-0.48f, -0.56f, 0.23f),
    )) {
        drawCircle(wax, radius = r * s, center = center + Offset(dx * r, dy * r))
    }
    drawCircle(wax, radius = r * 0.82f)
    drawCircle(AmaTokens.GoldBase, radius = r * 0.66f, style = Stroke(2.dp.toPx()))
}

private fun DrawScope.ornaments(velvet: Color, gold: Brush) {
    drawRect(Brush.verticalGradient(listOf(lerp(velvet, Color.White, 0.22f), velvet, lerp(velvet, Color.Black, 0.45f))))
    frame(gold, inset = 2.5.dp.toPx(), radius = 26.dp.toPx(), width = 5.dp.toPx())
    frame(gold, inset = 9.dp.toPx(), radius = 19.dp.toPx(), width = 1.5.dp.toPx())
    // One corner and one shell are drawn, then mirrored.
    for (x in listOf(1f, -1f)) for (y in listOf(1f, -1f)) scale(x, y) { scroll(gold) }
    for (y in listOf(1f, -1f)) scale(1f, y) { shell(gold) }
    rosette(Offset(28.dp.toPx(), center.y), velvet, gold)
    rosette(Offset(size.width - 28.dp.toPx(), center.y), velvet, gold)
}

private fun DrawScope.frame(gold: Brush, inset: Float, radius: Float, width: Float) {
    drawRoundRect(
        gold,
        topLeft = Offset(inset, inset),
        size = Size(size.width - 2 * inset, size.height - 2 * inset),
        cornerRadius = CornerRadius(radius),
        style = Stroke(width),
    )
}

/** Two curls that leave the top left corner, one along each side. */
private fun DrawScope.scroll(gold: Brush) {
    fun x(v: Float) = v.dp.toPx()
    val path = Path().apply {
        moveTo(x(13f), x(34f))
        cubicTo(x(11f), x(16f), x(18f), x(11f), x(36f), x(13f))
        cubicTo(x(46f), x(14f), x(46f), x(25f), x(38f), x(25f))
        cubicTo(x(32f), x(25f), x(32f), x(18f), x(37f), x(19f))
        moveTo(x(13f), x(30f))
        cubicTo(x(15f), x(41f), x(26f), x(39f), x(24f), x(32f))
        cubicTo(x(23f), x(28f), x(18f), x(29f), x(19f), x(33f))
    }
    drawPath(path, gold, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(gold, radius = x(2.5f), center = Offset(x(17f), x(17f)))
}

/** A small shell fan in the middle of the top side, with a row of pearls at each side. */
private fun DrawScope.shell(gold: Brush) {
    fun x(v: Float) = v.dp.toPx()
    val base = Offset(center.x, x(9f))
    for (dx in listOf(-18f, -11f, 0f, 11f, 18f)) {
        val tip = Offset(base.x + x(dx), x(if (dx == 0f) 25f else if (dx == 11f || dx == -11f) 21f else 15f))
        drawLine(gold, base, tip, strokeWidth = x(2.5f), cap = StrokeCap.Round)
        drawCircle(gold, radius = x(2.2f), center = tip)
    }
    for (side in listOf(-1f, 1f)) for (i in 0..2) {
        drawCircle(gold, radius = x(2.4f - i * 0.6f), center = Offset(base.x + side * x(28f + i * 8f), x(15f)))
    }
}

private fun DrawScope.rosette(c: Offset, velvet: Color, gold: Brush) {
    val r = 5.dp.toPx()
    for ((dx, dy) in listOf(0f to -1f, 0.95f to -0.31f, 0.59f to 0.81f, -0.59f to 0.81f, -0.95f to -0.31f)) {
        drawCircle(gold, radius = r, center = c + Offset(dx * r * 1.25f, dy * r * 1.25f))
    }
    drawCircle(velvet, radius = r * 0.8f, center = c)
    drawCircle(AmaTokens.GoldGlint, radius = r * 0.35f, center = c)
}
