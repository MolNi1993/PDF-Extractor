package app.pdfextractor

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import app.pdfextractor.util.AppLog
import app.pdfextractor.util.Lang

class PdfApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        AppLog.i("App", "Prozess gestartet, Sprache=${Lang.current(this)}")
        PDFBoxResourceLoader.init(applicationContext)
        Lang.createChannel(this, CHANNEL_ID)
    }

    companion object {
        const val CHANNEL_ID = "export"
    }
}
