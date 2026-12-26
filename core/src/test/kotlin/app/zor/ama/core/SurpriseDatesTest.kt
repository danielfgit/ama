package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 35: the surprise on the dates of fechas.txt. */
class SurpriseDatesTest {
    @Test
    fun `GUIA 10-35 a line is the day, the month and the text`() {
        val dates = SurpriseDates.parse("25-12 ¡Feliz Navidad!\n01-01 ¡Feliz año nuevo!")
        assertEquals(listOf(SurpriseDate(25, 12, "¡Feliz Navidad!"), SurpriseDate(1, 1, "¡Feliz año nuevo!")), dates.dates)
        assertEquals(listOf("¡Feliz Navidad!"), dates.forDay(DayDate(2026, 12, 25)))
        assertEquals(listOf("¡Feliz año nuevo!"), dates.forDay(DayDate(2027, 1, 1)))
        assertEquals(emptyList(), dates.forDay(DayDate(2026, 12, 24)))
    }

    @Test
    fun `GUIA 10-35 empty lines and comments do not count`() {
        val dates = SurpriseDates.parse("# Fechas\n\n   \n#25-12 no\n  # 01-01 tampoco\n14-02 Sí")
        assertEquals(listOf(SurpriseDate(14, 2, "Sí")), dates.dates)
    }

    @Test
    fun `GUIA 10-35 a badly written line is ignored`() {
        val text = listOf(
            "32-01 día que no existe",
            "31-04 abril tiene 30 días",
            "30-02 febrero",
            "00-05 día cero",
            "10-13 mes que no existe",
            "10-00 mes cero",
            "10-05",
            "10-05    ",
            "10/05 otra barra",
            "100-05 tres cifras",
            "10-05texto pegado",
            "texto sin fecha",
            "05-10 Buena",
        ).joinToString("\n")
        assertEquals(listOf(SurpriseDate(5, 10, "Buena")), SurpriseDates.parse(text).dates)
    }

    @Test
    fun `GUIA 10-35 day and month may have one digit`() {
        assertEquals(listOf(SurpriseDate(5, 1, "Reyes")), SurpriseDates.parse("5-1 Reyes").dates)
    }

    @Test
    fun `GUIA 10-35 the 29th of February only shows in leap years`() {
        val dates = SurpriseDates.parse("29-02 Día bisiesto")
        assertEquals(1, dates.dates.size)
        assertEquals(listOf("Día bisiesto"), dates.forDay(DayDate(2028, 2, 29)))
        assertEquals(emptyList(), dates.forDay(DayDate(2027, 2, 28)))
        assertEquals(emptyList(), dates.forDay(DayDate(2027, 3, 1)))
    }

    @Test
    fun `GUIA 10-35 a repeated date shows every text in the order of the file`() {
        val dates = SurpriseDates.parse("02-12 Primero\n03-12 Otro día\n02-12 Segundo")
        assertEquals(listOf("Primero", "Segundo"), dates.forDay(DayDate(2026, 12, 2)))
    }

    @Test
    fun `GUIA 10-35 spaces, tabs, Windows line ends and a BOM are accepted`() {
        val dates = SurpriseDates.parse("\uFEFF  24-12\t Nochebuena  \r\n31-12 Nochevieja\r\n")
        assertEquals(listOf(SurpriseDate(24, 12, "Nochebuena"), SurpriseDate(31, 12, "Nochevieja")), dates.dates)
    }

    @Test
    fun `GUIA 10-35 an empty file has no surprise`() {
        assertTrue(SurpriseDates.parse("").dates.isEmpty())
        assertTrue(SurpriseDates.NONE.forDay(DayDate(2026, 12, 2)).isEmpty())
    }
}
