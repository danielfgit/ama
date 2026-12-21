package app.zor.ama

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Android: the plain scroll, with no bar and no keys (GUIA.md section 10, improvement 39). */
@Composable
actual fun Modifier.amaVerticalScroll(state: ScrollState, takeFocus: Boolean): Modifier = verticalScroll(state)

@Composable
actual fun Modifier.amaLazyScroll(state: LazyListState, takeFocus: Boolean): Modifier = this
