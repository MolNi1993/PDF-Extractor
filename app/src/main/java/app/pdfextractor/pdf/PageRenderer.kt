package app.pdfextractor.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/** Kapselt PdfRenderer (nicht thread-sicher → alles auf einem einzigen Thread). */
class PageRenderer(private val pfd: ParcelFileDescriptor) {
    private val renderer = PdfRenderer(pfd)
    private val dispatcher = Executors.newSingleThreadExecutor { r -> Thread(r, "pdf-render") }.asCoroutineDispatcher()
    @Volatile private var closed = false

    val pageCount: Int = renderer.pageCount

    /** Rendert Seite [index] mit Breite [width] px (weißer Hintergrund). */
    suspend fun render(index: Int, width: Int): Bitmap? = withContext(dispatcher) {
        if (closed) return@withContext null
        try {
            renderer.openPage(index).use { page ->
                val h = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        } catch (t: Throwable) {
            null
        }
    }

    fun close() {
        if (closed) return
        closed = true
        dispatcher.dispatch(kotlin.coroutines.EmptyCoroutineContext, Runnable {
            try { renderer.close() } catch (_: Throwable) {}
            try { pfd.close() } catch (_: Throwable) {}
        })
    }
}
