package app.pdfextractor

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import app.pdfextractor.pdf.CancelledException
import app.pdfextractor.pdf.ExportRequest
import app.pdfextractor.pdf.Exporter
import app.pdfextractor.pdf.JobBus
import app.pdfextractor.pdf.JobState
import app.pdfextractor.util.AppLog
import app.pdfextractor.util.Lang
import app.pdfextractor.util.TimeFmt
import kotlin.concurrent.thread

/**
 * Vordergrunddienst: der Export läuft auch weiter, wenn die App im Hintergrund ist.
 * Android 15+ begrenzt solche Dienste (Typ dataSync) auf etwa 6 Stunden pro Tag; wird die
 * Grenze erreicht, ruft Android [onTimeout] auf und der Lauf endet sauber mit Hinweis.
 */
class ExportService : Service() {
    private var worker: Thread? = null
    private var wake: PowerManager.WakeLock? = null
    private var startedAt = 0L

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Lang.wrap(base))

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            AppLog.i("Service", "Abbruch angefordert")
            JobBus.cancelFlag = true
            return START_NOT_STICKY
        }
        val req = JobBus.pending
        if (req == null || worker?.isAlive == true) {
            if (worker?.isAlive != true) stopSelf()
            return START_NOT_STICKY
        }
        JobBus.pending = null
        JobBus.cancelFlag = false
        JobBus.timedOut = false
        startedAt = System.currentTimeMillis()
        startForeground(
            NOTIF_ID,
            notification(getString(R.string.starting), 0f, true),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pdfextractor:export")
            .apply { acquire(6 * 60 * 60 * 1000L) }
        worker = thread(name = "export") { runJob(req) }
        return START_NOT_STICKY
    }

    /** Android 15+: Zeitgrenze für Hintergrundarbeit erreicht → sauber abbrechen. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        AppLog.w("Service", "onTimeout (Typ $fgsType): Zeitgrenze für Hintergrundarbeit erreicht")
        JobBus.timedOut = true
        JobBus.cancelFlag = true
        try { stopForeground(STOP_FOREGROUND_DETACH) } catch (_: Throwable) {}
        stopSelf()
    }

    private fun runJob(req: ExportRequest) {
        JobBus.state.value = JobState.Running(0f, getString(R.string.starting), startedAt)
        var lastNotif = 0L
        try {
            val res = Exporter.run(
                this, req,
                progress = { f, m ->
                    JobBus.state.value = JobState.Running(f, m, startedAt)
                    val t = System.currentTimeMillis()
                    if (t - lastNotif > 500) { lastNotif = t; update(m, f) }
                },
                cancelled = { JobBus.cancelFlag }
            )
            val took = TimeFmt.format(System.currentTimeMillis() - startedAt)
            val msg = getString(R.string.done_message, res.pagesExported, res.outputDescription) +
                (if (res.deleted) "\n" + getString(R.string.done_deleted) else "") +
                "\n" + getString(R.string.done_duration, took)
            AppLog.i("Service", "Fertig nach $took")
            JobBus.state.value = JobState.Done(msg, res.deleted)
            finishNotification(getString(R.string.done), getString(R.string.notif_done, res.pagesExported))
        } catch (c: CancelledException) {
            if (JobBus.timedOut) {
                AppLog.w("Service", "Export wegen Zeitgrenze beendet")
                val m = getString(R.string.err_timeout)
                JobBus.state.value = JobState.Failed(m)
                finishNotification(getString(R.string.error), m)
            } else {
                AppLog.w("Service", "Export abgebrochen")
                JobBus.state.value = JobState.Cancelled
                finishNotification(getString(R.string.cancelled), getString(R.string.notif_cancelled))
            }
        } catch (t: Throwable) {
            AppLog.e("Service", "Export fehlgeschlagen", t)
            val m = when (t) {
                is com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException -> getString(R.string.err_password)
                is OutOfMemoryError -> getString(R.string.err_memory)
                else -> t.message ?: t.javaClass.simpleName
            }
            JobBus.state.value = JobState.Failed(m)
            finishNotification(getString(R.string.error), m)
        } finally {
            wake?.let { if (it.isHeld) it.release() }
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }
    }

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    /** Zeile „37 % · vergangen 0:12 · Rest ~0:20“ für Benachrichtigung. */
    private fun timeLine(fraction: Float): String {
        val el = System.currentTimeMillis() - startedAt
        val rem = TimeFmt.remaining(fraction, el)
        return getString(
            R.string.notif_progress, (fraction * 100).toInt(), TimeFmt.format(el),
            rem?.let { TimeFmt.format(it) } ?: "…"
        )
    }

    private fun notification(text: String, fraction: Float, ongoing: Boolean): Notification {
        val b = NotificationCompat.Builder(this, PdfApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(timeLine(fraction))
            .setStyle(NotificationCompat.BigTextStyle().bigText(timeLine(fraction) + "\n" + text))
            .setContentIntent(contentIntent())
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
        if (ongoing) {
            b.setProgress(100, (fraction * 100).toInt(), false)
            val cancel = PendingIntent.getService(
                this, 1, Intent(this, ExportService::class.java).setAction(ACTION_CANCEL),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            b.addAction(0, getString(R.string.cancel), cancel)
        }
        return b.build()
    }

    private fun update(text: String, fraction: Float) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification(text, fraction, true))
    }

    private fun finishNotification(title: String, text: String) {
        val n = NotificationCompat.Builder(this, PdfApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("${getString(R.string.app_name)} – $title")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent())
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID + 1, n)
    }

    override fun onDestroy() {
        wake?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    companion object {
        const val NOTIF_ID = 29
        const val ACTION_CANCEL = "app.pdfextractor.CANCEL"

        fun start(ctx: Context, req: ExportRequest, startingText: String) {
            JobBus.pending = req
            JobBus.state.value = JobState.Running(0f, startingText, System.currentTimeMillis())
            ctx.startForegroundService(Intent(ctx, ExportService::class.java))
        }
    }
}
