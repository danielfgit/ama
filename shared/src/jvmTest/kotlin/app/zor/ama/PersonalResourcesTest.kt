package app.zor.ama

import ama.shared.generated.resources.Res
import kotlinx.coroutines.runBlocking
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
        assertTrue(Res.readBytes("files/personal/fechas.txt").isNotEmpty())
        val photos = Res.readBytes("files/personal/fotos.txt").decodeToString().lines().filter { it.isNotBlank() }
        assertTrue(photos.isNotEmpty(), "no photos in the list")
        photos.forEach { assertTrue(Res.readBytes("files/personal/fotos/$it").isNotEmpty(), "photo $it is missing") }
        assertTrue(Res.readBytes("files/presentacion.wav").isNotEmpty())
        assertTrue(Res.readBytes("font/nunito_regular.ttf").isNotEmpty())
    }
}
