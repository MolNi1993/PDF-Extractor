package app.pdfextractor.pdf

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Geöffnete Eingabe-PDF. [file] ist der echte Dateipfad, falls ermittelbar (sonst null). */
data class SourceDoc(val uri: Uri, val file: File?, val name: String, val pageCount: Int)

/** Auftrag an den Hintergrunddienst. */
data class ExportRequest(
    val sourceUri: String,
    val sourcePath: String?,
    val sourceName: String,
    val pages0: List<Int>,
    val deleteAfter: Boolean,
    /** vom Nutzer gewählter Ausgabeordner (Tree-URI) oder null */
    val outTreeUri: String?
)

sealed interface JobState {
    data object Idle : JobState
    /** [startedAt] = Startzeit (ms) für vergangene Zeit und Restzeit. */
    data class Running(val fraction: Float, val message: String, val startedAt: Long) : JobState
    data class Done(val message: String, val deleted: Boolean) : JobState
    data class Failed(val message: String) : JobState
    data object Cancelled : JobState
}

/** Prozessweiter Zustand zwischen Oberfläche und Hintergrunddienst. */
object JobBus {
    val state = MutableStateFlow<JobState>(JobState.Idle)
    @Volatile var pending: ExportRequest? = null
    @Volatile var cancelFlag: Boolean = false
    /** Android hat die Hintergrundzeit beendet (Android 15+: Zeitgrenze für dataSync). */
    @Volatile var timedOut: Boolean = false
}
