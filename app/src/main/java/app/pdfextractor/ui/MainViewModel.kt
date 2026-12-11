package app.pdfextractor.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.pdfextractor.ExportService
import app.pdfextractor.pdf.ExportRequest
import app.pdfextractor.pdf.JobBus
import app.pdfextractor.pdf.JobState
import app.pdfextractor.pdf.PageRenderer
import app.pdfextractor.pdf.SourceDoc
import app.pdfextractor.R
import app.pdfextractor.util.AppLog
import app.pdfextractor.util.Lang
import app.pdfextractor.util.Paths
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("settings", 0)

    var source by mutableStateOf<SourceDoc?>(null); private set
    var renderer by mutableStateOf<PageRenderer?>(null); private set
    var selected by mutableStateOf<Set<Int>>(emptySet()); private set
    var outTree by mutableStateOf<Uri?>(null); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    var columns by mutableIntStateOf(3)
    /** Zählt hoch, wenn das Dokument neu geladen wurde (Cache-Schlüssel). */
    var docVersion by mutableIntStateOf(0); private set

    /** Text in der gewählten Oberflächensprache. */
    private fun str(id: Int, vararg args: Any): String = Lang.localized(getApplication()).getString(id, *args)

    private var lastTapped = -1
    private var jobDeleting = false

    val cache = object : LruCache<String, Bitmap>(64 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    init {
        prefs.getString("out_tree", null)?.let { s ->
            val u = Uri.parse(s)
            val ok = app.contentResolver.persistedUriPermissions.any { it.uri == u && it.isWritePermission }
            if (ok) outTree = u else prefs.edit().remove("out_tree").apply()
        }
        // Zustand des Dienstes beobachten (nur Reaktion auf Abschluss)
        viewModelScope.launch {
            JobBus.state.collect { st ->
                when (st) {
                    is JobState.Done -> {
                        if (jobDeleting) reopen()
                        else selected = emptySet()
                    }
                    is JobState.Failed, JobState.Cancelled -> if (jobDeleting) reopen()
                    else -> {}
                }
            }
        }
    }

    // ---------- Öffnen ----------
    fun openUri(uri: Uri) {
        val ctx = getApplication<Application>()
        AppLog.i("VM", "Öffne PDF: $uri")
        viewModelScope.launch {
            loading = true
            try {
                val doc = withContext(Dispatchers.IO) {
                    val file = Paths.resolveFile(ctx, uri)?.takeIf { it.isFile && it.canRead() }
                    val name = file?.name ?: Paths.displayName(ctx, uri)
                    val pfd = openPfd(uri, file)
                    val r = PageRenderer(pfd)
                    Triple(SourceDoc(uri, file, name, r.pageCount), r, file)
                }
                release()
                cache.evictAll()
                docVersion++
                source = doc.first
                renderer = doc.second
                selected = emptySet()
                lastTapped = -1
                AppLog.i("VM", "Geladen: ${doc.first.name}, ${doc.first.pageCount} Seiten, Pfad=${doc.third?.absolutePath ?: "unbekannt (Content-URI)"}")
            } catch (se: SecurityException) {
                AppLog.e("VM", "PDF geschützt", se)
                error = str(R.string.err_password)
            } catch (t: Throwable) {
                AppLog.e("VM", "PDF öffnen fehlgeschlagen", t)
                error = str(R.string.err_open_pdf, t.message ?: t.javaClass.simpleName)
            } finally {
                loading = false
            }
        }
    }

    private fun openPfd(uri: Uri, file: File?): ParcelFileDescriptor =
        if (file != null) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        else getApplication<Application>().contentResolver.openFileDescriptor(uri, "r")
            ?: throw java.io.IOException(str(R.string.err_input_unreadable))

    /** Nach „Exportieren und löschen“: Original neu einlesen. */
    private fun reopen() {
        jobDeleting = false
        val s = source ?: return
        openUri(s.uri)
    }

    private fun release() {
        renderer?.close()
        renderer = null
    }

    // ---------- Auswahl ----------
    fun toggle(i: Int) {
        selected = if (i in selected) selected - i else selected + i
        lastTapped = i
    }

    /** Langer Druck: Bereich von der zuletzt angetippten Seite bis [i] markieren. */
    fun selectRangeTo(i: Int) {
        val from = if (lastTapped >= 0) lastTapped else i
        val range = if (from <= i) from..i else i..from
        selected = selected + range
        lastTapped = i
    }

    fun selectAll() { selected = (0 until (source?.pageCount ?: 0)).toSet() }
    fun clearSelection() { selected = emptySet(); lastTapped = -1 }
    fun invertSelection() {
        val n = source?.pageCount ?: 0
        selected = (0 until n).filter { it !in selected }.toSet()
    }

    // ---------- Ausgabeordner ----------
    fun updateOutTree(uri: Uri?) {
        outTree = uri
        prefs.edit().apply { if (uri != null) putString("out_tree", uri.toString()) else remove("out_tree") }.apply()
        AppLog.i("VM", "Ausgabeordner: ${uri ?: "Standard (Eingabeordner)"}")
    }

    fun outputLabel(): String {
        val t = outTree
        if (t != null) {
            val id = try { DocumentsContract.getTreeDocumentId(t) } catch (_: Throwable) { t.lastPathSegment ?: "?" }
            return str(R.string.out_chosen, id.replace("primary:", str(R.string.internal_storage) + "/").replace(":", "/"))
        }
        val parent = source?.file?.parentFile
        return if (parent != null) str(R.string.out_input_folder, parent.absolutePath)
        else str(R.string.out_default, Paths.fallbackDir().absolutePath)
    }

    fun sourceDir(): File? = source?.file?.parentFile

    // ---------- Export ----------
    fun startExport(delete: Boolean) {
        val s = source ?: return
        if (selected.isEmpty()) return
        val pages = selected.sorted()
        AppLog.i("VM", "Export gestartet: ${pages.size} Seiten, löschen=$delete")
        jobDeleting = delete
        if (delete) release() // Datei wird gleich verändert → Renderer freigeben
        ExportService.start(
            getApplication(),
            ExportRequest(s.uri.toString(), s.file?.absolutePath, s.name, pages, delete, outTree?.toString()),
            str(R.string.starting)
        )
    }

    fun dismissJob() { JobBus.state.value = JobState.Idle }

    fun cancelJob() { JobBus.cancelFlag = true; AppLog.i("VM", "Abbruch durch Nutzer") }

    // ---------- Zurücksetzen ----------
    fun reset() {
        AppLog.i("VM", "Zurücksetzen aller Eingaben")
        release()
        cache.evictAll()
        source = null
        selected = emptySet()
        lastTapped = -1
        columns = 3
        error = null
        outTree?.let { u ->
            try {
                getApplication<Application>().contentResolver.releasePersistableUriPermission(
                    u, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Throwable) {}
        }
        updateOutTree(null)
        JobBus.state.value = JobState.Idle
        docVersion++
    }

    override fun onCleared() {
        release()
        super.onCleared()
    }
}
