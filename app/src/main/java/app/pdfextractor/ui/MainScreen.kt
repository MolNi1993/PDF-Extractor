package app.pdfextractor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pdfextractor.R
import app.pdfextractor.pdf.JobBus
import app.pdfextractor.pdf.JobState
import app.pdfextractor.util.TimeFmt
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    vm: MainViewModel,
    hasAllFiles: Boolean,
    onPickPdf: () -> Unit,
    onPickFolder: () -> Unit,
    onGrantAllFiles: () -> Unit,
    onQuit: () -> Unit,
    onLanguage: (String) -> Unit
) {
    val job by JobBus.state.collectAsStateWithLifecycle()
    val running = job is JobState.Running
    var showLog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val src = vm.source

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontSize = 19.sp, maxLines = 1) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.menu)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.menu_open_pdf)) }, onClick = { menu = false; onPickPdf() }, enabled = !running)
                        DropdownMenuItem(text = { Text(stringResource(R.string.menu_select_all)) }, onClick = { menu = false; vm.selectAll() }, enabled = src != null && !running)
                        DropdownMenuItem(text = { Text(stringResource(R.string.menu_clear_selection)) }, onClick = { menu = false; vm.clearSelection() }, enabled = src != null && !running)
                        DropdownMenuItem(text = { Text(stringResource(R.string.menu_invert_selection)) }, onClick = { menu = false; vm.invertSelection() }, enabled = src != null && !running)
                        DropdownMenuItem(text = { Text(stringResource(R.string.menu_choose_folder)) }, onClick = { menu = false; onPickFolder() }, enabled = !running)
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(stringResource(R.string.settings)) }, onClick = { menu = false; showSettings = true })
                        DropdownMenuItem(text = { Text(stringResource(R.string.debug_log)) }, onClick = { menu = false; showLog = true })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(stringResource(R.string.reset)) }, onClick = { menu = false; vm.reset() }, enabled = !running)
                        DropdownMenuItem(text = { Text(stringResource(R.string.menu_quit)) }, onClick = { menu = false; onQuit() })
                    }
                }
            )
        },
        bottomBar = {
            BottomPanel(
                vm, hasAllFiles, job, onPickFolder, onGrantAllFiles,
                onExport = { vm.startExport(false) },
                onExportDelete = { confirmDelete = true }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            // Hauptschaltflächen
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val pad = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                Button(onClick = onPickPdf, enabled = !running, modifier = Modifier.weight(1f), contentPadding = pad) { ButtonLabel(stringResource(R.string.open_pdf)) }
                OutlinedButton(onClick = { vm.reset() }, enabled = !running, modifier = Modifier.weight(1f), contentPadding = pad) { ButtonLabel(stringResource(R.string.reset)) }
                OutlinedButton(onClick = onQuit, modifier = Modifier.weight(1f), contentPadding = pad) { ButtonLabel(stringResource(R.string.quit)) }
            }
            when {
                vm.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                src == null -> EmptyState()
                else -> {
                    Text(
                        src.name,
                        Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1
                    )
                    Text(
                        stringResource(R.string.pages_selected, src.pageCount, vm.selected.size),
                        Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    // Auswahl-Knöpfe: bei langen Übersetzungen seitlich scrollbar statt gequetscht
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { vm.selectAll() }, enabled = !running) { Text(stringResource(R.string.all)) }
                        TextButton(onClick = { vm.clearSelection() }, enabled = !running) { Text(stringResource(R.string.none)) }
                        TextButton(onClick = { vm.invertSelection() }, enabled = !running) { Text(stringResource(R.string.invert)) }
                        TextButton(onClick = { vm.columns = if (vm.columns >= 4) 2 else vm.columns + 1 }) { Text(stringResource(R.string.columns, vm.columns)) }
                    }
                    Text(
                        stringResource(R.string.grid_hint),
                        Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                    )
                    PageGrid(vm, enabled = !running, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showLog) DebugLogDialog(vm) { showLog = false }
    if (showSettings) SettingsDialog(onLanguage = { showSettings = false; onLanguage(it) }) { showSettings = false }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_text, vm.selected.size, src?.name ?: "")) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.startExport(true) }) { Text(stringResource(R.string.export_and_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    vm.error?.let { msg ->
        AlertDialog(
            onDismissRequest = { vm.error = null },
            title = { Text(stringResource(R.string.notice)) },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { vm.error = null }) { Text(stringResource(R.string.ok)) } }
        )
    }

    when (val j = job) {
        is JobState.Done -> AlertDialog(
            onDismissRequest = { vm.dismissJob() },
            title = { Text(stringResource(R.string.done)) },
            text = { Text(j.message) },
            confirmButton = { TextButton(onClick = { vm.dismissJob() }) { Text(stringResource(R.string.ok)) } }
        )
        is JobState.Failed -> AlertDialog(
            onDismissRequest = { vm.dismissJob() },
            title = { Text(stringResource(R.string.error)) },
            text = { Text(j.message + "\n\n" + stringResource(R.string.error_see_log)) },
            confirmButton = { TextButton(onClick = { vm.dismissJob() }) { Text(stringResource(R.string.ok)) } }
        )
        JobState.Cancelled -> AlertDialog(
            onDismissRequest = { vm.dismissJob() },
            title = { Text(stringResource(R.string.cancelled)) },
            text = { Text(stringResource(R.string.cancelled_text)) },
            confirmButton = { TextButton(onClick = { vm.dismissJob() }) { Text(stringResource(R.string.ok)) } }
        )
        else -> {}
    }
}

/** Knopfbeschriftung: bis zu zwei Zeilen, zentriert, damit lange Übersetzungen nicht abgeschnitten werden. */
@Composable
private fun ButtonLabel(text: String) {
    Text(text, maxLines = 2, textAlign = TextAlign.Center, lineHeight = 16.sp)
}

@Composable
private fun EmptyState() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.howto_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.howto_1))
                Text(stringResource(R.string.howto_2))
                Text(stringResource(R.string.howto_3))
                Text(stringResource(R.string.howto_4))
            }
        }
        Text(
            stringResource(R.string.offline_note),
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Fortschrittsleiste mit Prozent, vergangener Zeit und geschätzter Restzeit. */
@Composable
fun ProgressBlock(job: JobState.Running, onCancel: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(job.startedAt) {
        while (true) { now = System.currentTimeMillis(); delay(500) }
    }
    val elapsed = (now - job.startedAt).coerceAtLeast(0)
    val rem = TimeFmt.remaining(job.fraction, elapsed)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(job.message, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        LinearProgressIndicator(progress = { job.fraction }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.percent, (job.fraction * 100).toInt()), fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.elapsed, TimeFmt.format(elapsed)) + " · " +
                        (rem?.let { stringResource(R.string.remaining, TimeFmt.format(it)) } ?: stringResource(R.string.remaining_calc)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    }
}

@Composable
private fun BottomPanel(
    vm: MainViewModel,
    hasAllFiles: Boolean,
    job: JobState,
    onPickFolder: () -> Unit,
    onGrantAllFiles: () -> Unit,
    onExport: () -> Unit,
    onExportDelete: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!hasAllFiles && app.pdfextractor.util.Paths.canRequestAllFiles) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.all_files_hint),
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary
                )
                TextButton(onClick = onGrantAllFiles) { Text(stringResource(R.string.allow)) }
            }
        }
        val running = job is JobState.Running
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.output_folder), style = MaterialTheme.typography.labelSmall)
                Text(vm.outputLabel(), style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            TextButton(onClick = onPickFolder, enabled = !running) { Text(stringResource(R.string.choose)) }
            if (vm.outTree != null) TextButton(onClick = { vm.updateOutTree(null) }, enabled = !running) { Text(stringResource(R.string.standard)) }
        }
        if (job is JobState.Running) {
            ProgressBlock(job) { vm.cancelJob() }
        } else {
            val can = vm.source != null && vm.selected.isNotEmpty()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExport, enabled = can, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.export), textAlign = TextAlign.Center)
                }
                Button(
                    onClick = onExportDelete,
                    enabled = can,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) { Text(stringResource(R.string.export_and_delete), textAlign = TextAlign.Center, maxLines = 2) }
            }
        }
    }
}
