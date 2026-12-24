package app.zor.ama

import ama.shared.generated.resources.Res
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * GUIA.md section 10, improvements 33 to 35: the build joins the personal content (or the example) with the resources
 * of the app. Without personal/, the example has a letter, two photos and some dates. The fonts still load.
 */
class PersonalResourcesTest {
    @Test
    fun `GUIA 10-33 the build puts the letter, the photo list and the dates with the resources`() = runBlocking {
        assertTrue(Res.readBytes("files/personal/carta.txt").isNotEmpty())
        // The dates and the photos are optional in personal/ (the build writes an empty list); the example has both.
        val example = !File("../personal").isDirectory
        val dates = Res.readBytes("files/personal/fechas.txt")
        val photos = Res.readBytes("files/personal/fotos.txt").decodeToString().lines().filter { it.isNotBlank() }
        if (example) assertTrue(dates.isNotEmpty() && photos.isNotEmpty(), "the example has dates and photos")
        // By number: the name of a personal file never goes to a report.
        photos.forEachIndexed { i, name -> assertTrue(Res.readBytes("files/personal/fotos/$name").isNotEmpty(), "photo ${i + 1} is empty") }
        assertTrue(Res.readBytes("files/presentacion.wav").isNotEmpty())
        assertTrue(Res.readBytes("font/nunito_regular.ttf").isNotEmpty())
    }
}
