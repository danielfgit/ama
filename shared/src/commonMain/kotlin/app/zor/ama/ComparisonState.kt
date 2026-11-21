package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zor.ama.core.Comparison
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.compare
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/** The two games being compared (GUIA.md section 10, improvement 5), as `comparisonKey`. The key survives turning the phone. */
internal class ComparisonState(
    private val library: GameLibrary,
    private val background: CoroutineContext,
    initialKey: String? = null,
) {
    var key by mutableStateOf(initialKey)
        private set
    var comparison by mutableStateOf<Comparison?>(null)
        private set

    fun open(first: String, second: String) {
        key = comparisonKey(first, second)
    }

    fun close() {
        key = null
        comparison = null
    }

    /** Reads and compares the two games away from the main thread. False if they cannot be compared: the key is then closed. */
    suspend fun load(): Boolean {
        val wanted = key
        comparison = null
        if (wanted == null) return true
        val result = withContext(background) {
            runCatching {
                parseComparisonKey(wanted)?.let { (a, b) ->
                    val first = library.load(a)?.let(SaveFormat::decode)
                    val second = library.load(b)?.let(SaveFormat::decode)
                    if (first != null && second != null) compare(first, second) else null
                }
            }.getOrNull()
        }
        if (key != wanted) return true
        comparison = result
        if (result == null) key = null
        return result != null
    }
}
