package app.pdfextractor

import app.pdfextractor.util.LogPolicy
import app.pdfextractor.util.TimeFmt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpersTest {
    private val h = 60 * 60 * 1000L
    private val min = 60 * 1000L

    @Test fun timeFormat() {
        assertEquals("0:00", TimeFmt.format(0))
        assertEquals("1:15", TimeFmt.format(75_000))
        assertEquals("1:02:05", TimeFmt.format(3_725_000))
    }

    @Test fun remainingTime() {
        assertNull(TimeFmt.remaining(0.005f, 10_000))   // zu früh
        assertNull(TimeFmt.remaining(0.5f, 500))        // zu kurz
        assertEquals(30_000L, TimeFmt.remaining(0.25f, 10_000)!!)
        assertEquals(0L, TimeFmt.remaining(1f, 10_000)!!)
    }

    @Test fun logActiveFirst24Hours() {
        val install = 1_000_000L
        assertTrue(LogPolicy.isActive(install + 23 * h, install, install + 23 * h - 10 * min, false, false, 1))
        assertFalse(LogPolicy.isActive(install + 25 * h, install, install + 25 * h - 2 * min, false, false, 1))
    }

    @Test fun logActiveFirstMinuteAfterStart() {
        val install = 0L
        val start = 100 * h
        assertTrue(LogPolicy.isActive(start + 30_000, install, start, false, false, 1))
        assertFalse(LogPolicy.isActive(start + 61_000, install, start, false, false, 1))
        assertTrue(LogPolicy.isActive(start + 9 * min, install, start, false, false, 10))
        assertFalse(LogPolicy.isActive(start + 1, install, start, false, false, 0))
    }

    @Test fun logManualAndPermanent() {
        val start = 100 * h
        assertTrue(LogPolicy.isActive(start + 5 * h, 0, start, true, false, 1))
        assertTrue(LogPolicy.isActive(start + 5 * h, 0, start, false, true, 1))
        assertEquals(Long.MAX_VALUE, LogPolicy.activeUntil(start + 5 * h, 0, start, false, true, 1))
        assertNull(LogPolicy.activeUntil(start + 5 * h, 0, start, false, false, 1))
        assertEquals(start + min, LogPolicy.activeUntil(start + 10, 0, start, false, false, 1))
    }
}
