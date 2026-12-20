package app.zor.ama

import ama.shared.generated.resources.Res

/**
 * Reads the personal content of the secret corner (GUIA.md section 10, improvements 33 to 35): the letter, the list of
 * photos, the photos and the dates. The build puts it with the resources (`preparePersonal` in shared/build.gradle.kts),
 * from personal/ or, without it, from personal-ejemplo/. [read] throws if the file is missing or cannot be read.
 */
interface PersonalFiles {
    /** The bytes of [path], relative to the personal folder (`carta.txt`, `fotos/nombre.jpg`). */
    suspend fun read(path: String): ByteArray
}

/** The personal content of the app, from the Compose resources. */
object ResourcePersonalFiles : PersonalFiles {
    override suspend fun read(path: String): ByteArray = Res.readBytes("files/personal/$path")
}

/** No personal content, for tests and previews: every read fails. */
object NoPersonalFiles : PersonalFiles {
    override suspend fun read(path: String): ByteArray = throw NoSuchElementException()
}

/** The names of the personal files that [SecretState] reads. */
internal object PersonalPaths {
    const val LETTER = "carta.txt"
    const val PHOTOS = "fotos.txt"
    const val DATES = "fechas.txt"
    const val VIDEO = "video.mp4"

    fun photo(name: String) = "fotos/$name"
}
