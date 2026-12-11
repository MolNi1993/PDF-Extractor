package app.pdfextractor.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pdfextractor.R
import app.pdfextractor.util.AppLog
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.systemBarsPadding
import app.pdfextractor.util.LogTools

@Composable
fun DebugLogDialog(vm: MainViewModel, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var logs by remember { mutableStateOf(AppLog.allLogs()) }
    var selected by remember { mutableStateOf(AppLog.currentFile() ?: logs.firstOrNull()) }
    val noLog = stringResource(R.string.log_none)
    val unreadable = stringResource(R.string.log_unreadable)
    fun read(f: java.io.File?): String = if (f == null) noLog else AppLog.readText(f) ?: unreadable
    var text by remember { mutableStateOf(read(selected)) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun refresh() {
        logs = AppLog.allLogs()
        if (selected == null || selected?.exists() != true) selected = AppLog.currentFile() ?: logs.firstOrNull()
        text = read(selected)
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.systemBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.debug_log), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
                }
                Text(
                    stringResource(if (AppLog.isActive()) R.string.log_status_on_short else R.string.log_status_off_short),
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column {
                        OutlinedButton(onClick = { menu = true }) {
                            Text((selected?.name ?: "—") + if (selected == AppLog.currentFile()) " " + stringResource(R.string.log_current) else "", maxLines = 1)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            logs.forEach { f ->
                                DropdownMenuItem(
                                    text = { Text(f.name + if (f == AppLog.currentFile()) " " + stringResource(R.string.log_current) else "") },
                                    onClick = { selected = f; text = read(f); menu = false }
                                )
                            }
                        }
                    }
                    OutlinedButton(onClick = { refresh() }) { Text(stringResource(R.string.refresh)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { selected?.let { ctx.startActivity(LogTools.share(ctx, it)) } }) { Text(stringResource(R.string.share)) }
                    OutlinedButton(onClick = { selected?.let { saveLog(ctx, vm, it) } }) { Text(stringResource(R.string.log_save_output)) }
                }
                OutlinedButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.log_delete_old)) }
                Surface(
                    Modifier.weight(1f).fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium
                ) {
                    val scroll = rememberScrollState()
                    SelectionContainer {
                        Text(
                            text,
                            Modifier.verticalScroll(scroll).padding(8.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.log_delete_old_q)) },
            text = { Text(stringResource(R.string.log_delete_old_text)) },
            confirmButton = {
                TextButton(onClick = {
                    val n = AppLog.deleteOld()
                    confirmDelete = false
                    refresh()
                    Toast.makeText(ctx, ctx.getString(R.string.log_deleted_n, n), Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

private fun saveLog(ctx: Context, vm: MainViewModel, f: java.io.File) {
    try {
        val where = LogTools.saveToOutput(ctx, f, vm.outTree, vm.sourceDir())
        AppLog.i("Log", "Protokoll gespeichert: $where")
        Toast.makeText(ctx, ctx.getString(R.string.saved_at, where), Toast.LENGTH_LONG).show()
    } catch (t: Throwable) {
        AppLog.e("Log", "Protokoll speichern fehlgeschlagen", t)
        Toast.makeText(ctx, ctx.getString(R.string.error_with, t.message ?: ""), Toast.LENGTH_LONG).show()
    }
}
