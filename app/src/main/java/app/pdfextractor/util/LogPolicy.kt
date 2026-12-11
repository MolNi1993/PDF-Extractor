package app.pdfextractor.util

/** Regeln, wann das Debug-Protokoll schreibt (reine Logik, ohne Android). */
object LogPolicy {
    const val FIRST_INSTALL_WINDOW_MS = 24L * 60 * 60 * 1000
    const val DEFAULT_MINUTES = 1
    const val MAX_MINUTES = 100_000

    /**
     * Aktiv, wenn
     *  - die Erstinstallation weniger als 24 Stunden zurückliegt, oder
     *  - der Nutzer das Protokoll für diese Sitzung sofort eingeschaltet hat, oder
     *  - „dauerhaft“ gewählt ist, oder
     *  - seit dem App-Start weniger als [minutes] Minuten vergangen sind.
     */
    fun isActive(
        now: Long,
        firstInstall: Long,
        processStart: Long,
        manualSession: Boolean,
        permanent: Boolean,
        minutes: Int
    ): Boolean {
        if (now - firstInstall in 0 until FIRST_INSTALL_WINDOW_MS) return true
        if (manualSession || permanent) return true
        return now - processStart < minutes.coerceIn(0, MAX_MINUTES) * 60_000L
    }

    /** Zeitpunkt, bis zu dem das Protokoll sicher aktiv ist (Long.MAX_VALUE = unbegrenzt, null = aus). */
    fun activeUntil(
        now: Long, firstInstall: Long, processStart: Long,
        manualSession: Boolean, permanent: Boolean, minutes: Int
    ): Long? {
        if (manualSession || permanent) return Long.MAX_VALUE
        val a = firstInstall + FIRST_INSTALL_WINDOW_MS
        val b = processStart + minutes.coerceIn(0, MAX_MINUTES) * 60_000L
        val end = maxOf(if (now >= firstInstall) a else 0L, b)
        return if (now < end) end else null
    }
}
