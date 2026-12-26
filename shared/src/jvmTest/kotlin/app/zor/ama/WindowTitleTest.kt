package app.zor.ama

import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 39: the title of the desktop window. */
class WindowTitleTest {
    @Test
    fun withoutNamesTheTitleIsTheFullNameAndTheVersion() {
        assertEquals("AMA: Ajedrez Maestro y Aprendiz — 3.5.1", windowTitle("", "3.5.1"))
        assertEquals("AMA: Ajedrez Maestro y Aprendiz — 3.5.1", windowTitle("   ", "3.5.1"))
    }

    @Test
    fun withNamesTheTitleStartsWithAjedrezAndTheNames() {
        assertEquals("AMA: Ajedrez Ana y Luis — 3.5.1", windowTitle("Ana y Luis", "3.5.1"))
        assertEquals("AMA: Ajedrez Ana y Luis — 3.5.1", windowTitle("  Ana y Luis ", "3.5.1"))
    }

    @Test
    fun inDevelopmentTheVersionIsDesarrollo() {
        assertEquals("AMA: Ajedrez Maestro y Aprendiz — desarrollo", windowTitle("", "desarrollo"))
    }
}
