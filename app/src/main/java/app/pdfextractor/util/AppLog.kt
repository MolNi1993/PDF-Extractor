package app.pdfextractor.util

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import app.pdfextractor.R
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Debug-Protokoll: pro App-Nutzung (Prozessstart) eine eigene .txt-Datei in files/logs/.
 * Geschrieben wird nur, solange [LogPolicy] es erlaubt (24 h nach Erstinstallation, danach
 * die eingestellten Minuten nach jedem Start, dauerhaft oder per Sofort-Aktivierung).
 */
object AppLog {
    private var dir: File? = null
    private var current: File? = null
    private var prefs: SharedPreferences? = null
    private var header = ""
    private val lock = Any()

    private var processStart = 0L
    private var firstInstall = 0L
    @Volatile var manualSession = false
        private set

    const val KEY_PERMANENT = "log_permanent"
    const val KEY_MINUTES = "log_minutes"

    fun init(context: Context) = synchronized(lock) {
        if (dir != null) return
        processStart = System.currentTimeMillis()
        prefs = context.getSharedPreferences("settings", 0)
        dir = File(context.filesDir, "logs").apply { mkdirs() }
        val pi = try { context.packageManager.getPackageInfo(context.packageName, 0) } catch (_: Throwable) { null }
        firstInstall = pi?.firstInstallTime ?: processStart
        header = "=== ${context.getString(R.string.app_name)} – Debug-Protokoll ===\n" +
            "Start: ${stamp(processStart)}\n" +
            "App-Version: ${pi?.versionName ?: "?"}\n" +
            "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "Erstinstallation: ${stamp(firstInstall)}\n" +
            "==================================================\n"
    }

    private fun stamp(t: Long) = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date(t))

    // ---------- Einstellungen ----------
    var permanent: Boolean
        get() = prefs?.getBoolean(KEY_PERMANENT, false) ?: false
        set(v) { prefs?.edit()?.putBoolean(KEY_PERMANENT, v)?.apply(); i("Log", "Dauerhaft=$v") }

    var minutes: Int
        get() = prefs?.getInt(KEY_MINUTES, LogPolicy.DEFAULT_MINUTES) ?: LogPolicy.DEFAULT_MINUTES
        set(v) { prefs?.edit()?.putInt(KEY_MINUTES, v.coerceIn(0, LogPolicy.MAX_MINUTES))?.apply(); i("Log", "Minuten nach Start=$v") }

    /** Sofort-Aktivierung bis zum Beenden der App. */
    fun activateNow() {
        manualSession = true
        i("Log", "Protokoll manuell sofort aktiviert")
    }

    fun isActive(): Boolean = LogPolicy.isActive(
        System.currentTimeMillis(), firstInstall, processStart, manualSession, permanent, minutes
    )

    fun activeUntil(): Long? = LogPolicy.activeUntil(
        System.currentTimeMillis(), firstInstall, processStart, manualSession, permanent, minutes
    )

    // ---------- Schreiben ----------
    fun d(tag: String, msg: String) = write("D", tag, msg)
    fun i(tag: String, msg: String) = write("I", tag, msg)
    fun w(tag: String, msg: String) = write("W", tag, msg)
    fun e(tag: String, msg: String, t: Throwable? = null) {
        val extra = if (t != null) {
            val sw = StringWriter()
            t.printStackTrace(PrintWriter(sw))
            "\n" + sw.toString().trimEnd()
        } else ""
        write("E", tag, msg + extra)
    }

    private fun write(level: String, tag: String, msg: String) {
        android.util.Log.println(
            when (level) { "E" -> android.util.Log.ERROR; "W" -> android.util.Log.WARN; else -> android.util.Log.DEBUG },
            "PdfEx/$tag", msg
        )
        if (dir == null || !isActive()) return
        synchronized(lock) {
            try {
                val f = current ?: File(dir, "log_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date(processStart)) + ".txt")
                    .also { it.appendText(header); current = it }
                f.appendText("${stamp(System.currentTimeMillis())} $level/$tag: $msg\n")
            } catch (_: Throwable) {
            }
        }
    }

    fun currentFile(): File? = current

    /** Alle Protokolle, neueste zuerst. */
    fun allLogs(): List<File> =
        dir?.listFiles { f -> f.isFile && f.name.endsWith(".txt") }
            ?.sortedByDescending { it.name } ?: emptyList()

    fun readText(f: File): String? = try { f.readText() } catch (_: Throwable) { null }

    /** Löscht alle Protokolle außer dem aktuellen. */
    fun deleteOld(): Int {
        var n = 0
        allLogs().forEach { if (it != current && it.delete()) n++ }
        return n
    }
}
