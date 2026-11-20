package app.zor.ama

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Colours of the screen around the boards (phase 6 design). The boards, pieces and frames do not change with the
 * palette ([BoardColors]). There is one palette today; a button to switch mode is in the improvements (GUIA.md section 10).
 */
class AmaPalette(
    val name: String,
    private val backgroundTop: Color,
    private val backgroundBottom: Color,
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
) {
    val background: Brush get() = Brush.verticalGradient(listOf(backgroundTop, backgroundBottom))
}

object AmaPalettes {
    /** Navy background with gold and cream cards, as in `tmp/ama_tablero.png`. Needs light status bar icons. */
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
    )
}

val LocalAmaPalette = staticCompositionLocalOf { AmaPalettes.Noche }

/**
 * A rounded card with a label and a big value, like "Movimientos 3" in the design picture. [detail] is an optional
 * small line under the value, for example "Mínimo: 4".
 */
@Composable
fun InfoCard(label: String, value: String, modifier: Modifier = Modifier, detail: String? = null) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = p.onCard, fontSize = 15.sp)
        Text(value, color = p.onCard, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        if (detail != null) Text(detail, color = p.onCard, fontSize = 15.sp)
    }
}

/** "Reto 3 / 7" with one segment per challenge: done and current in gold, the rest dim. */
@Composable
fun ProgressCard(number: Int, count: Int, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Reto $number / $count", color = p.onCard, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (i in 1..count) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .background(if (i <= number) p.progressDone else p.progressPending, RoundedCornerShape(5.dp))
                        .border(1.dp, p.onCard.copy(alpha = 0.5f), RoundedCornerShape(5.dp)),
                )
            }
        }
    }
}

/** Big button for elderly players: at least [height] high (64 dp by default), text of 22 sp. A disabled button is plain grey. */
@Composable
fun AmaButton(
    text: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 64.dp,
) {
    val p = LocalAmaPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height),
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = p.disabled,
            disabledContentColor = p.onDisabled,
        ),
    ) {
        Text(text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
