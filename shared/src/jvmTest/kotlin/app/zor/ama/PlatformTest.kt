package app.zor.ama

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 8: where the saved game lives on desktop. */
class PlatformTest {
    private fun dir(os: String, appData: String? = null, xdg: String? = null) =
        desktopSaveDir(os, appData, xdg, home = "/home/ana")

    @Test
    fun windowsUsesAppData() {
        assertEquals(File("C:/Users/ana/AppData", "AMA"), dir("Windows 11", appData = "C:/Users/ana/AppData"))
    }

    @Test
    fun linuxUsesXdgDataHome() {
        assertEquals(File("/data", "ama"), dir("Linux", xdg = "/data"))
    }

    @Test
    fun linuxWithoutXdgDataHomeUsesTheHomeFolder() {
        assertEquals(File("/home/ana/.local/share", "ama"), dir("Linux"))
    }

    @Test
    fun anEmptyXdgDataHomeCountsAsMissing() {
        // The XDG specification: an empty value is the same as no value. File("", "ama") would be "/ama".
        assertEquals(File("/home/ana/.local/share", "ama"), dir("Linux", xdg = ""))
        assertEquals(File("/home/ana/.local/share", "ama"), dir("Linux", xdg = "  "))
    }
}
