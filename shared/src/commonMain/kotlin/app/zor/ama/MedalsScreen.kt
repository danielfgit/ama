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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import app.zor.ama.core.EarnedMedal
import app.zor.ama.core.MedalGroup
import app.zor.ama.core.MedalMark
import app.zor.ama.core.MedalTier

/** The distintivos as the cards write them. */
internal fun markTitles(marks: Map<Medal, List<MedalMark>>): Map<Medal, List<String>> = marks.mapValues { (_, list) -> list.map { it.title } }

/** "3 de 16 medallas" (GUIA.md section 10, improvement 11). */
internal fun medalCountText(earned: Int, total: Int = Medal.entries.size): String =
    "$earned de $total medallas"

/**
 * The medals (GUIA.md section 10, improvement 11): the ones earned in colour and the missing ones in grey, each with its
 * condition. Opened from Mis partidas.
 */
@Composable
fun MedalsScreen(earned: Map<Medal, MedalTier>, onBack: () -> Unit, message: String? = null, marks: Map<Medal, List<String>> = emptyMap()) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .amaBackground(p)
            .safeDrawingPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Medallas", color = p.bannerTitle, fontFamily = AmaFonts.title(), fontSize = 32.sp, fontWeight = FontWeight.Bold)
        if (message != null) Text(message, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
        Text(medalCountText(earned.size), color = p.onBackground, fontSize = 22.sp)
        val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
        Text(MEDALS_NOTE, color = p.onBackground, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = rows)
        for (group in MedalGroup.entries) {
            Text(
                group.title,
                color = p.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                modifier = rows.padding(top = 8.dp),
            )
            for (medal in Medal.entries.filter { it.group == group }) MedalCard(medal, earned[medal] ?: medal.tier, medal in earned, rows, marks[medal].orEmpty())
        }
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}

/**
 * One medal: its drawing in colour if earned, in grey if not, with its name, its metal and its condition. [tier] is
 * the metal earned, or the fixed one; null for a medal "by level" that is not earned yet (it says "Según el nivel"). A ✓ or a –
 * says it in text too, not only with colour.
 */
@Composable
internal fun MedalCard(medal: Medal, tier: MedalTier?, earned: Boolean, modifier: Modifier = Modifier, marks: List<String> = emptyList()) {
    val p = LocalAmaPalette.current
    val container = if (earned) p.card else p.disabled
    val content = if (earned) p.onCard else p.onDisabled
    Row(
        modifier = modifier
            // An earned medal is a polished card; a missing one stays flat and grey (DISENO.md, step 6).
            .let {
                if (earned) it.amaCard(p, RoundedCornerShape(14.dp))
                else it.background(container, RoundedCornerShape(14.dp)).border(2.dp, p.onDisabled.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MedalIcon(medal, tier, earned, 64.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(medal.title, color = content, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(tier?.title ?: "Según el nivel", color = content, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(medal.description, color = content, fontSize = 17.sp)
            // A distintivo is text in a flat frame, so it reads in every palette. Only an earned medal has one.
            if (earned && marks.isNotEmpty()) {
                Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (mark in marks) Text(
                        mark,
                        color = content,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.border(2.dp, content, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Text(if (earned) "✓" else "–", color = content, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}

/** The new medals of a game, for the summary (GUIA.md section 10, improvement 11). */
@Composable
internal fun NewMedals(medals: List<EarnedMedal>, modifier: Modifier = Modifier, marks: Map<Medal, List<String>> = emptyMap()) {
    val p = LocalAmaPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (medals.size == 1) "¡Medalla nueva!" else "¡Medallas nuevas!",
            color = p.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        for (earned in medals) MedalCard(earned.medal, earned.tier, earned = true, Modifier.fillMaxWidth(), marks[earned.medal].orEmpty())
    }
}

/**
 * The distintivos a game added to medals that were already earned (GUIA.md section 10, improvement 11). Only the
 * "partida perfecta" medals have them, and their metal is fixed.
 */
@Composable
internal fun NewMarks(marks: Map<Medal, List<String>>, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (marks.values.sumOf { it.size } == 1) "¡Distintivo nuevo!" else "¡Distintivos nuevos!",
            color = p.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        for (medal in marks.keys.sortedBy { it.ordinal }) MedalCard(medal, medal.tier, earned = true, Modifier.fillMaxWidth(), marks.getValue(medal))
    }
}
