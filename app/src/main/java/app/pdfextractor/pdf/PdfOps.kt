package app.pdfextractor.pdf

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import app.pdfextractor.util.AppLog
import java.io.File

class CancelledException : Exception("cancelled")

/** Fortschrittsschritte der PDF-Operationen; die Texte erzeugt der Aufrufer in der gewählten Sprache. */
sealed interface Step {
    data class PageCopied(val page: Int, val index: Int, val count: Int) : Step
    data class PageRemoved(val page: Int, val index: Int, val count: Int) : Step
    data object SavingNew : Step
    data object SavedNew : Step
    data object SavingOriginal : Step
}

/** Reine Datei-basierte PDF-Operationen (Extrahieren / Seiten entfernen). */
object PdfOps {
    private const val TAG = "PdfOps"

    private fun load(f: File): PDDocument =
        PDDocument.load(f, MemoryUsageSetting.setupTempFileOnly())

    fun pageCount(f: File): Int = load(f).use { it.numberOfPages }

    /**
     * Schreibt ein neues PDF [dest], das nur die Seiten [pages0] (0-basiert) von [src] enthält –
     * in der Reihenfolge des Originals.
     */
    fun extract(
        src: File,
        pages0: List<Int>,
        dest: File,
        progress: (Float, Step) -> Unit,
        cancelled: () -> Boolean
    ) {
        val pages = pages0.distinct().sorted()
        require(pages.isNotEmpty()) { "no pages selected" }
        AppLog.i(TAG, "extract: ${src.name} → ${dest.name}, ${pages.size} Seiten")
        load(src).use { source ->
            val all: List<PDPage> = source.pages.toList()
            require(pages.last() < all.size) { "page ${pages.last() + 1} does not exist (${all.size} pages)" }
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { out ->
                pages.forEachIndexed { i, p ->
                    if (cancelled()) throw CancelledException()
                    out.importPage(all[p])
                    progress(0.9f * (i + 1) / pages.size, Step.PageCopied(p + 1, i + 1, pages.size))
                }
                if (cancelled()) throw CancelledException()
                progress(0.92f, Step.SavingNew)
                out.save(dest)
            }
        }
        progress(1f, Step.SavedNew)
        AppLog.i(TAG, "extract fertig: ${dest.length()} Bytes")
    }

    /** Schreibt [dest] = [src] ohne die Seiten [pages0]. */
    fun removePages(
        src: File,
        pages0: List<Int>,
        dest: File,
        progress: (Float, Step) -> Unit,
        cancelled: () -> Boolean
    ) {
        val pages = pages0.distinct().sortedDescending()
        AppLog.i(TAG, "removePages: ${src.name} → ${dest.name}, ${pages.size} Seiten entfernen")
        load(src).use { doc ->
            require(pages.size < doc.numberOfPages) { "cannot remove all pages" }
            require(pages.first() < doc.numberOfPages) { "page ${pages.first() + 1} does not exist" }
            doc.isAllSecurityToBeRemoved = true
            pages.forEachIndexed { i, p ->
                if (cancelled()) throw CancelledException()
                doc.removePage(p)
                progress(0.8f * (i + 1) / pages.size, Step.PageRemoved(p + 1, i + 1, pages.size))
            }
            if (cancelled()) throw CancelledException()
            progress(0.85f, Step.SavingOriginal)
            doc.save(dest)
        }
        AppLog.i(TAG, "removePages fertig: ${dest.length()} Bytes")
    }
}
