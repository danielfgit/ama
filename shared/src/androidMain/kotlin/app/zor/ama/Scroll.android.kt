package app.zor.ama

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Android: the plain scroll, with no bar and no keys. */
@Composable
actual fun Modifier.amaVerticalScroll(state: ScrollState, takeFocus: Boolean, reading: Boolean): Modifier = verticalScroll(state)

@Composable
actual fun Modifier.amaLazyScroll(state: LazyListState, reading: Boolean): Modifier = this

@Composable
actual fun Modifier.amaLazyScroll(state: LazyGridState): Modifier = this
