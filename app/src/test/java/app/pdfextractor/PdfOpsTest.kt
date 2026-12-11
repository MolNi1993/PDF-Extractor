package app.pdfextractor

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import app.pdfextractor.pdf.CancelledException
import app.pdfextractor.pdf.PdfOps
import app.pdfextractor.util.Paths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class PdfOpsTest {
    /** Erzeugt eine PDF, deren Seite i die Breite 100+i hat (so ist jede Seite identifizierbar). */
    private fun makePdf(n: Int): File {
        val f = File.createTempFile("src", ".pdf")
        PDDocument().use { d ->
            for (i in 0 until n) d.addPage(PDPage(PDRectangle((100 + i).toFloat(), 200f)))
            d.save(f)
        }
        return f
    }

    private fun widths(f: File): List<Int> =
        PDDocument.load(f, MemoryUsageSetting.setupTempFileOnly()).use { d ->
            d.pages.map { it.mediaBox.width.toInt() - 100 }
        }

    @Test fun extractKeepsOnlySelectedPagesInOrder() {
        val src = makePdf(20)
        val out = File.createTempFile("out", ".pdf")
        val prog = ArrayList<Float>()
        PdfOps.extract(src, listOf(14, 2, 3, 4, 9), out, { f, _ -> prog += f }, { false })
        assertEquals(listOf(2, 3, 4, 9, 14), widths(out))
        assertEquals(1f, prog.last(), 0f)
        assertTrue(prog.zipWithNext().all { it.first <= it.second })
        assertEquals(20, widths(src).size) // Quelle unverändert
    }

    @Test fun removePagesDeletesExactlySelected() {
        val src = makePdf(10)
        val out = File.createTempFile("red", ".pdf")
        PdfOps.removePages(src, listOf(0, 5, 9), out, { _, _ -> }, { false })
        assertEquals(listOf(1, 2, 3, 4, 6, 7, 8), widths(out))
    }

    @Test fun cannotRemoveAllPages() {
        val src = makePdf(3)
        try {
            PdfOps.removePages(src, listOf(0, 1, 2), File.createTempFile("xxx", ".pdf"), { _, _ -> }, { false })
            fail("should fail")
        } catch (e: IllegalArgumentException) { }
    }

    @Test fun cancelStopsExtraction() {
        val src = makePdf(5)
        try {
            PdfOps.extract(src, listOf(0, 1), File.createTempFile("cnl", ".pdf"), { _, _ -> }, { true })
            fail("should cancel")
        } catch (e: CancelledException) { }
    }

    @Test fun outOfRangePageRejected() {
        val src = makePdf(3)
        try {
            PdfOps.extract(src, listOf(7), File.createTempFile("cnl", ".pdf"), { _, _ -> }, { false })
            fail()
        } catch (e: IllegalArgumentException) { }
    }

    @Test fun rangeLabelAndNames() {
        assertEquals("3-5,9", Paths.rangeLabel(listOf(2, 3, 4, 8)))
        assertEquals("1", Paths.rangeLabel(listOf(0)))
        assertEquals("1-3,5-6,10", Paths.rangeLabel(listOf(9, 0, 1, 2, 4, 5)))
        assertEquals("Buch_Seiten_3-5_9", Paths.outputBaseName("Buch.pdf", listOf(2, 3, 4, 8), "Seiten", "Auszug"))
        assertEquals("Book_pages_3-5_9", Paths.outputBaseName("Book.pdf", listOf(2, 3, 4, 8)))
        val many = (0 until 100 step 2).toList()
        assertEquals("Buch_Auszug_50_Seiten", Paths.outputBaseName("Buch.pdf", many, "Seiten", "Auszug"))
        assertEquals("a_b_c", Paths.sanitize("a/b:c"))
    }

    @Test fun uniqueFileNeverOverwrites() {
        val d = File.createTempFile("dir", "").apply { delete(); mkdirs() }
        val a = Paths.uniqueFile(d, "x"); a.writeText("1")
        val b = Paths.uniqueFile(d, "x"); b.writeText("2")
        assertEquals("x.pdf", a.name); assertEquals("x (1).pdf", b.name)
    }
}
