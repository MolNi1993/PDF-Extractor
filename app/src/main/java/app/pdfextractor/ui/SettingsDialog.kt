package app.pdfextractor.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pdfextractor.R
import app.pdfextractor.util.AppLog
import app.pdfextractor.util.Lang
import app.pdfextractor.util.LogPolicy
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

/** Einstellungen: Sprache (Liste standardmäßig eingeklappt) und Debug-Protokoll. */
@Composable
fun SettingsDialog(onLanguage: (String) -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.systemBarsPadding().padding(12.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
                }
                LanguageCard(onLanguage)
                LogCard()
            }
        }
    }
}

@Composable
private fun LanguageCard(onLanguage: (String) -> Unit) {
    val ctx = LocalContext.current
    val current = Lang.current(ctx)
    var expanded by remember { mutableStateOf(false) } // standardmäßig eingeklappt
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
                    Text(Lang.displayName(current), style = MaterialTheme.typography.bodyMedium)
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    stringResource(if (expanded) R.string.collapse else R.string.expand)
                )
            }
            if (expanded) {
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                LanguageList(current) { code -> if (code != current) onLanguage(code) }
            }
        }
    }
}

/** Auswahlliste aller 11 Sprachen (auch für den Sprachwahl-Bildschirm beim ersten Start). */
@Composable
fun LanguageList(selected: String, onSelect: (String) -> Unit) {
    Column {
        Lang.languages.forEach { (code, name) ->
            Row(
                Modifier.fillMaxWidth().selectable(selected = code == selected, onClick = { onSelect(code) }).padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = code == selected, onClick = { onSelect(code) })
                Text(name, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun LogCard() {
    var permanent by remember { mutableStateOf(AppLog.permanent) }
    var minutesText by remember { mutableStateOf(AppLog.minutes.toString()) }
    var manual by remember { mutableStateOf(AppLog.manualSession) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val minutesValid = minutesText.toIntOrNull()?.let { it in 0..LogPolicy.MAX_MINUTES } == true

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.debug_log), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.log_rules), style = MaterialTheme.typography.bodySmall)
            // Status
            @Suppress("UNUSED_EXPRESSION") tick
            val until = AppLog.activeUntil()
            val status = when {
                until == null -> stringResource(R.string.log_status_off)
                until == Long.MAX_VALUE -> stringResource(R.string.log_status_on_unlimited)
                else -> stringResource(R.string.log_status_on_until, DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(until)))
            }
            Text(status, fontWeight = FontWeight.Bold, color = if (until == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.secondary)

            Button(onClick = { AppLog.activateNow(); manual = true }, enabled = !manual, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (manual) R.string.log_activated_session else R.string.log_activate_now))
            }
            OutlinedTextField(
                value = minutesText,
                onValueChange = { t ->
                    minutesText = t.filter { it.isDigit() }.take(6)
                    minutesText.toIntOrNull()?.takeIf { it in 0..LogPolicy.MAX_MINUTES }?.let { AppLog.minutes = it }
                },
                label = { Text(stringResource(R.string.log_minutes)) },
                supportingText = { Text(stringResource(if (minutesValid) R.string.log_minutes_help else R.string.log_minutes_invalid)) },
                isError = !minutesValid,
                enabled = !permanent,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.log_permanent), Modifier.weight(1f))
                Switch(checked = permanent, onCheckedChange = { permanent = it; AppLog.permanent = it })
            }
        }
    }
}
