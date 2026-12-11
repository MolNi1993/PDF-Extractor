package app.pdfextractor

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import app.pdfextractor.pdf.JobBus
import app.pdfextractor.pdf.JobState
import app.pdfextractor.ui.AppTheme
import app.pdfextractor.ui.MainScreen
import app.pdfextractor.ui.MainViewModel
import app.pdfextractor.ui.LanguagePickerScreen
import app.pdfextractor.util.Lang
import androidx.compose.ui.res.stringResource
import app.pdfextractor.util.AppLog

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private var hasAllFiles by mutableStateOf(false)
    private var showQuit by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Lang.wrap(newBase))

    /** Sprache wechseln: speichern, Kanalnamen anpassen, Oberfläche neu aufbauen. */
    private fun changeLanguage(code: String) {
        Lang.set(this, code)
        Lang.createChannel(this, PdfApp.CHANNEL_ID)
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppLog.i("Main", "Activity erstellt, Sprache=${Lang.current(this)}")
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            AppTheme {
                val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        } catch (_: Throwable) {
                            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Throwable) {}
                        }
                        vm.openUri(uri)
                    }
                }
                val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                    if (uri != null) {
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                            vm.updateOutTree(uri)
                        } catch (t: Throwable) {
                            AppLog.e("Main", "Ordnerberechtigung fehlgeschlagen", t)
                            vm.error = getString(R.string.err_folder_permission, t.message ?: "")
                        }
                    }
                }
                val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    AppLog.i("Main", "Benachrichtigungen erlaubt=$it")
                }
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                }

                if (Lang.needsFirstRunPicker(this@MainActivity)) {
                    LanguagePickerScreen(initial = Lang.current(this@MainActivity), onChosen = { changeLanguage(it) })
                    return@AppTheme
                }

                MainScreen(
                    vm = vm,
                    hasAllFiles = hasAllFiles,
                    onPickPdf = { pickPdf.launch(arrayOf("application/pdf")) },
                    onPickFolder = { pickFolder.launch(null) },
                    onGrantAllFiles = { requestAllFiles() },
                    onQuit = { requestQuit() },
                    onLanguage = { changeLanguage(it) }
                )

                if (showQuit) {
                    AlertDialog(
                        onDismissRequest = { showQuit = false },
                        title = { Text(stringResource(R.string.quit_title)) },
                        text = { Text(stringResource(R.string.quit_text)) },
                        confirmButton = { TextButton(onClick = { showQuit = false; quit() }) { Text(stringResource(R.string.quit)) } },
                        dismissButton = { TextButton(onClick = { showQuit = false }) { Text(stringResource(R.string.keep_running)) } }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        if (i?.action == Intent.ACTION_VIEW && i.data != null) {
            AppLog.i("Main", "Geöffnet über VIEW-Intent: ${i.data}")
            vm.openUri(i.data!!)
        }
    }

    override fun onResume() {
        super.onResume()
        hasAllFiles = app.pdfextractor.util.Paths.hasAllFilesAccess()
    }

    private fun requestAllFiles() {
        AppLog.i("Main", "Fordere Zugriff auf alle Dateien an")
        if (Build.VERSION.SDK_INT < 30) return
        try {
            startActivity(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
            )
        } catch (_: Throwable) {
            try { startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) } catch (t: Throwable) {
                AppLog.e("Main", "Einstellung nicht aufrufbar", t)
            }
        }
    }

    private fun requestQuit() {
        if (JobBus.state.value is JobState.Running) showQuit = true else quit()
    }

    private fun quit() {
        AppLog.i("Main", "App wird beendet")
        JobBus.cancelFlag = true
        stopService(Intent(this, ExportService::class.java))
        finishAndRemoveTask()
        Handler(Looper.getMainLooper()).postDelayed({ android.os.Process.killProcess(android.os.Process.myPid()) }, 400)
    }
}
