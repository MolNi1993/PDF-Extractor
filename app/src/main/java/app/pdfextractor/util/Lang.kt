package app.pdfextractor.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import app.pdfextractor.BuildConfig
import app.pdfextractor.R
import java.util.Locale

/** Oberflächensprache: in den Einstellungen wählbar, unabhängig von der Systemsprache. */
object Lang {
    /** Sprachcode → Name in der eigenen Sprache. Reihenfolge wie in den Einstellungen. */
    val languages: List<Pair<String, String>> = listOf(
        "de" to "Deutsch",
        "en" to "English",
        "zh" to "中文（普通话）",
        "hi" to "हिन्दी",
        "es" to "Español",
        "fr" to "Français",
        "ar" to "العربية",
        "bn" to "বাংলা",
        "pt" to "Português",
        "ru" to "Русский",
        "ur" to "اردو"
    )

    private const val PREFS = "settings"
    private const val KEY_LANG = "lang"
    private const val KEY_CHOSEN = "lang_chosen"

    fun current(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, 0).getString(KEY_LANG, null)
            ?.takeIf { c -> languages.any { it.first == c } } ?: BuildConfig.DEFAULT_LANG

    fun displayName(code: String): String = languages.firstOrNull { it.first == code }?.second ?: code

    fun locale(code: String): Locale = when (code) {
        "zh" -> Locale.SIMPLIFIED_CHINESE
        else -> Locale.forLanguageTag(code)
    }

    /** Muss beim ersten Start die Sprachauswahl erscheinen? (nur GitHub-Ausgabe) */
    fun needsFirstRunPicker(ctx: Context): Boolean =
        BuildConfig.FIRST_RUN_LANGUAGE_PICKER && !ctx.getSharedPreferences(PREFS, 0).getBoolean(KEY_CHOSEN, false)

    fun set(ctx: Context, code: String) {
        ctx.getSharedPreferences(PREFS, 0).edit().putString(KEY_LANG, code).putBoolean(KEY_CHOSEN, true).apply()
        AppLog.i("Lang", "Sprache gewählt: $code")
    }

    /** Liefert einen Kontext, dessen Texte in der gewählten Sprache erscheinen (inkl. Rechts-nach-links). */
    fun wrap(base: Context): Context {
        val loc = locale(current(base))
        Locale.setDefault(loc)
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(loc)
        cfg.setLayoutDirection(loc)
        return base.createConfigurationContext(cfg)
    }

    @Volatile private var cache: Pair<String, Context>? = null

    /** Wie [wrap], aber zwischengespeichert (für häufige Aufrufe außerhalb einer Activity). */
    fun localized(app: Context): Context {
        val code = current(app)
        cache?.let { if (it.first == code) return it.second }
        return wrap(app).also { cache = code to it }
    }

    /** Benachrichtigungskanal mit Namen in der aktuellen Sprache anlegen bzw. umbenennen. */
    fun createChannel(ctx: Context, id: String) {
        val l = wrap(ctx)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(id, l.getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
        )
    }
}
