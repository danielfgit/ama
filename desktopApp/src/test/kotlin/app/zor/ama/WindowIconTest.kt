package app.zor.ama

import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 38: the desktop icon is always icons/ama.png, also with a personal picture in the menu. */
class WindowIconTest {
    @Test
    fun theWindowHasTheIconOfTheInstallers() {
        assertEquals(Size(512f, 512f), windowIcon().intrinsicSize)
    }
}
