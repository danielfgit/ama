package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.zor.ama.core.Medal
import app.zor.ama.core.MedalGroup

/** "3 de 16 medallas" (GUIA.md section 10, improvement 11). */
internal fun medalCountText(earned: Int, total: Int = Medal.entries.size): String =
    "$earned de $total medallas"

/**
 * The medals (GUIA.md section 10, improvement 11): the ones earned in gold and the missing ones dim, each with its
 * condition. Opened from Mis partidas.
 */
@Composable
fun MedalsScreen(earned: Set<Medal>, onBack: () -> Unit, message: String? = null) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .background(p.background)
            .safeContentPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Medallas", color = p.onBackground, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        if (message != null) Text(message, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
        Text(medalCountText(earned.size), color = p.onBackground, fontSize = 22.sp)
        val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
        for (group in MedalGroup.entries) {
            Text(
                group.title,
                color = p.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                modifier = rows.padding(top = 8.dp),
            )
            for (medal in Medal.entries.filter { it.group == group }) MedalCard(medal, medal in earned, rows)
        }
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}

/** One medal: a gold card with a tick if earned, a dim card with its condition if not. The tick is text, not only colour. */
@Composable
internal fun MedalCard(medal: Medal, earned: Boolean, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    val container = if (earned) p.back else p.disabled
    val content = if (earned) p.onBack else p.onDisabled
    Row(
        modifier = modifier
            .background(container, RoundedCornerShape(14.dp))
            .border(2.dp, if (earned) p.cardBorder else p.onDisabled.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(content.copy(alpha = if (earned) 1f else 0.25f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (earned) "✓" else "–", color = container, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(medal.title, color = content, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(medal.description, color = content, fontSize = 17.sp)
        }
    }
}

/** The new medals of a game, for the summary (GUIA.md section 10, improvement 11). */
@Composable
internal fun NewMedals(medals: List<Medal>, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (medals.size == 1) "¡Medalla nueva!" else "¡Medallas nuevas!",
            color = p.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        for (medal in medals) MedalCard(medal, earned = true, Modifier.fillMaxWidth())
    }
}
