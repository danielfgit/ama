package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "Mis partidas" (GUIA.md section 10, improvement 3): one big card per saved game, the newest first, like the list of
 * an arcade machine. Tapping a card opens a list of big buttons (continue or open, view, play again, send, delete, cancel). Deleting asks
 * first. [cards] is null while the games are being read. [message] shows an error, for example a game that does not
 * open. "Estadísticas" opens the statistics (improvement 21). "Abrir un fichero" is for a game that arrives another way
 * (GUIA.md section 8).
 */
@Composable
fun LibraryScreen(
    cards: List<LibraryCard>?,
    busy: Boolean,
    message: String?,
    onOpen: (String) -> Unit,
    onView: (String) -> Unit,
    onAgain: (String) -> Unit,
    onCompare: (String, String) -> Unit,
    onChallenge: (String) -> Unit,
    onSend: (String) -> Unit,
    onDelete: (String) -> Unit,
    onStats: () -> Unit,
    onMedals: () -> Unit,
    onOpenFile: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    // The dialogs survive turning the phone.
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    BoxWithConstraints(
        modifier = Modifier
            .amaBackground(p)
            .safeDrawingPadding()
            .fillMaxSize()
            .padding(16.dp),
    ) {
        val landscape = maxWidth > maxHeight
        val list = @Composable { modifier: Modifier ->
            Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
                when {
                    cards == null -> Text("Leyendo las partidas…", color = p.onBackground, fontSize = 22.sp)
                    cards.isEmpty() -> Text(
                        "Todavía no hay partidas guardadas.\nPulsa «Jugar» en el menú para empezar una.",
                        color = p.onBackground,
                        fontSize = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                    else -> {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().amaLazyScroll(listState),
                            state = listState,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(cards, key = { it.id }) { card -> LibraryCardView(card, enabled = !busy) { selectedId = card.id } }
                        }
                    }
                }
            }
        }
        val title = @Composable { Text("Mis partidas", color = p.bannerTitle, fontFamily = AmaFonts.title(), fontSize = 32.sp, fontWeight = FontWeight.Bold) }
        val topButtons = @Composable { modifier: Modifier ->
            AmaButton("Estadísticas", onStats, p.card, p.onCard, modifier, enabled = !busy, height = 52.dp)
            AmaButton("Medallas", onMedals, p.card, p.onCard, modifier, enabled = !busy, height = 52.dp)
            AmaButton("Abrir un fichero", onOpenFile, p.card, p.onCard, modifier, enabled = !busy, height = 52.dp)
        }
        val error = @Composable {
            if (message != null) Text(message, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
        }
        if (landscape) {
            // The list takes the whole height; the title and the buttons are in a column beside it.
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(
                    modifier = Modifier.width(260.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    title()
                    topButtons(Modifier.fillMaxWidth())
                    error()
                    AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(), height = 52.dp)
                }
                list(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                title()
                topButtons(Modifier.widthIn(max = 640.dp).fillMaxWidth())
                error()
                list(Modifier.weight(1f).fillMaxWidth())
                AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
            }
        }
    }

    val selected = cards?.firstOrNull { it.id == selectedId }
    if (selected != null) {
        val dismiss = { selectedId = null }
        ChoiceDialog(
            title = "${selected.title}\n${selected.whenText}",
            buttons = libraryActions(selected).map { action ->
                val (container, content) = when (action) {
                    LibraryAction.OPEN -> p.back to p.onBack
                    LibraryAction.VIEW -> p.undo to p.onUndo
                    LibraryAction.COMPARE -> p.hint to p.onHint
                    LibraryAction.AGAIN -> p.hint to p.onHint
                    LibraryAction.CHALLENGE -> p.hint to p.onHint
                    LibraryAction.SEND -> p.card to p.onCard
                    LibraryAction.DELETE -> p.danger to p.onDanger
                    LibraryAction.CANCEL -> p.card to p.onCard
                }
                DialogButton(libraryActionText(action, selected), container, content) {
                    dismiss()
                    when (action) {
                        LibraryAction.OPEN -> onOpen(selected.id)
                        LibraryAction.VIEW -> onView(selected.id)
                        LibraryAction.COMPARE -> selected.opponentId?.let { onCompare(selected.id, it) }
                        LibraryAction.AGAIN -> onAgain(selected.id)
                        LibraryAction.CHALLENGE -> onChallenge(selected.id)
                        LibraryAction.SEND -> onSend(selected.id)
                        LibraryAction.DELETE -> deletingId = selected.id
                        LibraryAction.CANCEL -> Unit
                    }
                }
            },
            onDismiss = dismiss,
            buttonHeight = 52.dp,
        )
    }
    val deleting = cards?.firstOrNull { it.id == deletingId }
    if (deleting != null) {
        ChoiceDialog(
            title = "¿Borrar esta partida?\n${deleting.title}\n${deleting.whenText}",
            buttons = listOf(
                DialogButton("Borrar", p.danger, p.onDanger) { deletingId = null; onDelete(deleting.id) },
                DialogButton("No borrar", p.hint, p.onHint) { deletingId = null },
            ),
            onDismiss = { deletingId = null },
        )
    }
}

/** The card of a game: title, date and time, and where it stands. A damaged game is grey. */
@Composable
private fun LibraryCardView(card: LibraryCard, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalAmaPalette.current
    val background = if (card.damaged) p.disabled else p.card
    val text = if (card.damaged) p.onDisabled else p.onCard
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            // A damaged game keeps the flat grey card, so it looks different (DISENO.md, step 6).
            .let { if (card.damaged) it.background(background, RoundedCornerShape(14.dp)).border(2.dp, p.cardBorder, RoundedCornerShape(14.dp)) else it.amaCard(p, RoundedCornerShape(14.dp)) }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(card.title, color = text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(card.whenText, color = text, fontSize = 18.sp)
        Text(card.status, color = text, fontSize = 20.sp)
    }
}
