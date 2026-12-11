package app.pdfextractor.util

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.File

/** Hilfsfunktionen: Content-URIs in echte Dateipfade auflösen, Dateinamen, Seitenbereiche. */
object Paths {

    /** „Zugriff auf alle Dateien“ erteilt? (gibt es erst ab Android 11; auf Android 10 immer false) */
    fun hasAllFilesAccess(): Boolean =
        android.os.Build.VERSION.SDK_INT >= 30 && try { Environment.isExternalStorageManager() } catch (_: Throwable) { false }

    /** Lässt sich „Zugriff auf alle Dateien“ auf diesem Gerät überhaupt anfordern? */
    val canRequestAllFiles: Boolean get() = android.os.Build.VERSION.SDK_INT >= 30

    /** Standard-Ausgabeordner, falls der Eingabeordner nicht ermittelt werden kann. */
    fun fallbackDir(): File =
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "PDF Extractor")

    private fun volumeRoot(volume: String): String =
        if (volume.equals("primary", true)) Environment.getExternalStorageDirectory().absolutePath
        else "/storage/$volume"

    /** Löst "volume:relativer/Pfad" (ExternalStorageProvider-Dokument-ID) auf. */
    fun fromDocId(docId: String): File? {
        val idx = docId.indexOf(':')
        if (idx <= 0) return null
        val vol = docId.substring(0, idx)
        val rel = docId.substring(idx + 1)
        return File(volumeRoot(vol), rel)
    }

    /** Versucht, eine Dokument-URI auf einen echten Dateipfad abzubilden (null, wenn nicht möglich). */
    fun resolveFile(context: Context, uri: Uri): File? {
        try {
            when (uri.scheme) {
                "file" -> return uri.path?.let { File(it) }
                "content" -> {
                    val auth = uri.authority ?: return null
                    if (auth == "com.android.externalstorage.documents") {
                        val id = DocumentsContract.getDocumentId(uri)
                        return fromDocId(id)
                    }
                    if (auth == "com.android.providers.downloads.documents") {
                        val id = DocumentsContract.getDocumentId(uri)
                        if (id.startsWith("raw:")) return File(id.removePrefix("raw:"))
                    }
                    // MediaStore / Downloads: _data-Spalte (liefert den echten Pfad)
                    val cols = arrayOf("_data")
                    context.contentResolver.query(uri, cols, null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val p = c.getString(0)
                            if (!p.isNullOrBlank()) return File(p)
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            AppLog.w("Paths", "resolveFile fehlgeschlagen für $uri: ${t.message}")
        }
        return null
    }

    /** Löst eine Ordner-URI (Tree) in einen Dateipfad auf, sofern möglich. */
    fun resolveTreeDir(uri: Uri): File? = try {
        if (uri.authority == "com.android.externalstorage.documents")
            fromDocId(DocumentsContract.getTreeDocumentId(uri)) else null
    } catch (_: Throwable) { null }

    fun displayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getString(0)
                    if (!n.isNullOrBlank()) return n
                }
            }
        } catch (_: Throwable) {
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "document.pdf"
    }

    fun sanitize(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().trim('.')

    /** Seiten (0-basiert, sortiert) → "3-5,9" (1-basiert). */
    fun rangeLabel(pages0: List<Int>): String {
        if (pages0.isEmpty()) return ""
        val p = pages0.sorted().map { it + 1 }
        val parts = ArrayList<String>()
        var s = p[0]
        var prev = p[0]
        for (i in 1 until p.size) {
            if (p[i] == prev + 1) { prev = p[i]; continue }
            parts += if (s == prev) "$s" else "$s-$prev"
            s = p[i]; prev = p[i]
        }
        parts += if (s == prev) "$s" else "$s-$prev"
        return parts.joinToString(",")
    }

    /**
     * Ausgabedateiname (ohne Endung) für einen Auszug, z. B. "Buch_Seiten_3-5_9".
     * [pagesWord] und [extractWord] kommen in der gewählten Sprache vom Aufrufer.
     */
    fun outputBaseName(sourceName: String, pages0: List<Int>, pagesWord: String = "pages", extractWord: String = "extract"): String {
        val base = sanitize(sourceName.removeSuffix(".pdf").removeSuffix(".PDF")).ifEmpty { "pdf" }
        val pw = sanitize(pagesWord).replace(' ', '_')
        val range = rangeLabel(pages0)
        return if (range.length <= 40) "${base}_${pw}_${range.replace(',', '_')}"
        else "${base}_${sanitize(extractWord).replace(' ', '_')}_${pages0.size}_$pw"
    }

    /** Eindeutigen Dateinamen in einem Ordner wählen (…(1).pdf etc.). */
    fun uniqueFile(dir: File, baseName: String): File {
        var f = File(dir, "$baseName.pdf")
        var n = 1
        while (f.exists()) { f = File(dir, "$baseName ($n).pdf"); n++ }
        return f
    }
}
