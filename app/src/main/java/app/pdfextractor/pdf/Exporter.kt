package app.pdfextractor.pdf

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import app.pdfextractor.R
import app.pdfextractor.util.AppLog
import app.pdfextractor.util.Paths
import java.io.File
import java.io.IOException
import java.util.UUID

/** Ergebnis eines Exports. */
data class ExportResult(val outputDescription: String, val pagesExported: Int, val deleted: Boolean)

/** Orchestriert: Quelle bereitstellen → extrahieren → prüfen → ausliefern → (optional) Seiten im Original löschen. */
object Exporter {
    private const val TAG = "Exporter"

    fun run(
        ctx: Context,
        req: ExportRequest,
        progress: (Float, String) -> Unit,
        cancelled: () -> Boolean
    ): ExportResult {
        val pages = req.pages0.distinct().sorted()
        AppLog.i(TAG, "Start: '${req.sourceName}', ${pages.size} Seiten [${Paths.rangeLabel(pages)}], löschen=${req.deleteAfter}")
        AppLog.i(TAG, "Quelle: uri=${req.sourceUri} pfad=${req.sourcePath} ausgabe=${req.outTreeUri}")
        val tmpDir = File(ctx.cacheDir, "work").apply { mkdirs() }
        val tag = UUID.randomUUID().toString().take(8)
        val temps = ArrayList<File>()
        try {
            // 1) Quelle bereitstellen
            var src: File? = req.sourcePath?.let { File(it) }?.takeIf { it.isFile && it.canRead() }
            var copiedFromUri = false
            if (src == null) {
                progress(0f, ctx.getString(R.string.step_copy_input))
                val c = File(tmpDir, "src_$tag.pdf").also { temps += it }
                ctx.contentResolver.openInputStream(Uri.parse(req.sourceUri))?.use { i ->
                    c.outputStream().use { o -> i.copyTo(o) }
                } ?: throw IOException(ctx.getString(R.string.err_input_unreadable))
                src = c
                copiedFromUri = true
                AppLog.i(TAG, "Quelle in Cache kopiert (${c.length()} Bytes)")
            } else {
                AppLog.i(TAG, "Quelle direkt als Datei: ${src.absolutePath} (${src.length()} Bytes)")
            }
            val total = PdfOps.pageCount(src)
            AppLog.i(TAG, "Quelle hat $total Seiten")
            if (req.deleteAfter && pages.size >= total) throw IOException(ctx.getString(R.string.err_delete_all))

            // 2) Auszug erstellen (Cache)
            val extracted = File(tmpDir, "out_$tag.pdf").also { temps += it }
            val extractScale = if (req.deleteAfter) 0.5f else 0.85f
            PdfOps.extract(src, pages, extracted, { f, st -> progress(f * extractScale, stepText(ctx, st)) }, cancelled)
            val n = PdfOps.pageCount(extracted)
            if (n != pages.size) throw IOException(ctx.getString(R.string.err_check_failed, n, pages.size))
            AppLog.i(TAG, "Auszug geprüft: $n Seiten")

            // 3) Ausliefern
            if (cancelled()) throw CancelledException()
            progress(extractScale, ctx.getString(R.string.step_write_output))
            val baseName = Paths.outputBaseName(req.sourceName, pages, ctx.getString(R.string.file_pages), ctx.getString(R.string.file_extract))
            val outDesc = deliver(ctx, req, src, extracted, baseName)
            progress(extractScale + 0.05f, ctx.getString(R.string.step_output_saved))

            // 4) Optional im Original löschen
            if (req.deleteAfter) {
                if (cancelled()) throw CancelledException()
                val reduced = File(tmpDir, "red_$tag.pdf").also { temps += it }
                PdfOps.removePages(src, pages, reduced, { f, st -> progress(0.55f + f * 0.35f, stepText(ctx, st)) }, cancelled)
                val rc = PdfOps.pageCount(reduced)
                if (rc != total - pages.size) throw IOException(ctx.getString(R.string.err_check_failed, rc, total - pages.size))
                if (cancelled()) throw CancelledException()
                progress(0.92f, ctx.getString(R.string.step_replace_original))
                replaceOriginal(ctx, req, if (copiedFromUri) null else src, reduced)
                AppLog.i(TAG, "Original ersetzt, jetzt ${total - pages.size} Seiten")
            }
            progress(1f, ctx.getString(R.string.done))
            return ExportResult(outDesc, pages.size, req.deleteAfter)
        } finally {
            temps.forEach { try { it.delete() } catch (_: Throwable) {} }
        }
    }

    /** Fortschrittsschritt → Text in der gewählten Sprache. */
    fun stepText(ctx: Context, st: Step): String = when (st) {
        is Step.PageCopied -> ctx.getString(R.string.step_page_copied, st.page, st.index, st.count)
        is Step.PageRemoved -> ctx.getString(R.string.step_page_removed, st.page, st.index, st.count)
        Step.SavingNew -> ctx.getString(R.string.step_saving_new)
        Step.SavedNew -> ctx.getString(R.string.step_saved_new)
        Step.SavingOriginal -> ctx.getString(R.string.step_saving_original)
    }

    private fun hasAllFiles(): Boolean = Paths.hasAllFilesAccess()

    /** Legt die fertige Auszugs-PDF im Ausgabeordner ab. Gibt eine lesbare Beschreibung zurück. */
    private fun deliver(ctx: Context, req: ExportRequest, src: File, extracted: File, baseName: String): String {
        var outDir: File? = null
        var tree: Uri? = null
        if (req.outTreeUri != null) {
            val t = Uri.parse(req.outTreeUri)
            val resolved = Paths.resolveTreeDir(t)
            if (resolved != null && hasAllFiles()) outDir = resolved else tree = t
        } else {
            outDir = req.sourcePath?.let { File(it).parentFile } ?: Paths.fallbackDir()
            if (req.sourcePath == null) AppLog.w(TAG, "Eingabeordner unbekannt – verwende ${outDir.absolutePath}")
        }
        if (outDir != null) {
            if (!hasAllFiles()) throw IOException(ctx.getString(R.string.err_no_all_files))
            outDir.mkdirs()
            val dest = Paths.uniqueFile(outDir, baseName)
            extracted.copyTo(dest, overwrite = false)
            if (dest.length() != extracted.length()) throw IOException(ctx.getString(R.string.err_output_incomplete))
            AppLog.i(TAG, "Ausgabe: ${dest.absolutePath}")
            return dest.absolutePath
        }
        val doc = DocumentFile.fromTreeUri(ctx, tree!!) ?: throw IOException(ctx.getString(R.string.err_output_unavailable))
        var name = baseName
        var k = 1
        while (doc.findFile("$name.pdf") != null) { name = "$baseName ($k)"; k++ }
        val created = doc.createFile("application/pdf", name) ?: throw IOException(ctx.getString(R.string.err_output_create))
        ctx.contentResolver.openOutputStream(created.uri, "w")?.use { o ->
            extracted.inputStream().use { it.copyTo(o) }
        } ?: throw IOException(ctx.getString(R.string.err_output_write))
        if (created.length() != extracted.length()) throw IOException(ctx.getString(R.string.err_output_incomplete))
        AppLog.i(TAG, "Ausgabe (SAF): ${created.uri}")
        return (doc.name ?: "…") + "/" + (created.name ?: "$name.pdf")
    }

    /** Ersetzt das Original durch die verkleinerte Fassung. */
    private fun replaceOriginal(ctx: Context, req: ExportRequest, srcFile: File?, reduced: File) {
        if (srcFile != null) {
            if (!srcFile.canWrite() && !hasAllFiles()) throw IOException(ctx.getString(R.string.err_original_readonly))
            // sicher: erst neben das Original schreiben, dann umbenennen
            val sideTmp = File(srcFile.parentFile, ".${srcFile.name}.tmp")
            reduced.copyTo(sideTmp, overwrite = true)
            if (sideTmp.length() != reduced.length()) { sideTmp.delete(); throw IOException(ctx.getString(R.string.err_original_write)) }
            try {
                java.nio.file.Files.move(
                    sideTmp.toPath(), srcFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE
                )
            } catch (t: Throwable) {
                AppLog.w(TAG, "Atomares Ersetzen nicht möglich (${t.message}) – kopiere")
                reduced.copyTo(srcFile, overwrite = true)
                sideTmp.delete()
            }
            return
        }
        val uri = Uri.parse(req.sourceUri)
        ctx.contentResolver.openOutputStream(uri, "wt")?.use { o ->
            reduced.inputStream().use { it.copyTo(o) }
        } ?: throw IOException(ctx.getString(R.string.err_original_readonly))
    }
}
