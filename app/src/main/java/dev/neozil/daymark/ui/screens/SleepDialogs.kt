package dev.neozil.daymark.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepPreferences
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun SleepSessionEditorDialog(
    initialSession: SleepSession?,
    defaultNowMillis: Long,
    onDismiss: () -> Unit,
    onSave: (SleepSession) -> Unit
) {
    val defaultStart = initialSession?.startAt ?: (defaultNowMillis - 8L * 60L * 60L * 1000L)
    var startText by rememberSaveable(initialSession?.id) {
        mutableStateOf(SleepTracking.formatEditorDateTime(defaultStart))
    }
    var endText by rememberSaveable(initialSession?.id) {
        mutableStateOf(SleepTracking.formatEditorDateTime(initialSession?.endAt ?: defaultNowMillis))
    }
    var kind by rememberSaveable(initialSession?.id) {
        mutableStateOf(initialSession?.kind ?: SleepTracking.classify(defaultStart))
    }
    var error by rememberSaveable(initialSession?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialSession == null) "Add sleep session" else "Edit sleep session") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Use your phone's local time. Night sleep is grouped by the date you woke up; naps are grouped by their start date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Started · YYYY-MM-DD HH:mm") },
                    supportingText = { Text("24-hour time, for example 2026-12-25 23:15") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { endText = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Woke / ended · YYYY-MM-DD HH:mm") },
                    supportingText = { Text("The end must be later than the start.") },
                    singleLine = true
                )
                Text("Session type", style = MaterialTheme.typography.labelLarge)
                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == SleepKind.NIGHT_SLEEP,
                        onClick = { kind = SleepKind.NIGHT_SLEEP },
                        label = { Text("Night sleep") }
                    )
                    FilterChip(
                        selected = kind == SleepKind.NAP,
                        onClick = { kind = SleepKind.NAP },
                        label = { Text("Nap / rest") }
                    )
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val start = SleepTracking.parseEditorDateTime(startText)
                val end = SleepTracking.parseEditorDateTime(endText)
                when {
                    start == null || end == null ->
                        error = "Enter both dates and times in YYYY-MM-DD HH:mm format."
                    !SleepTracking.validCompletedInterval(start, end) ->
                        error = "The end time must be after the start time."
                    else -> onSave(SleepSession(initialSession?.id ?: 0L, start, end, kind))
                }
            }) { Text(if (initialSession == null) "Add session" else "Save changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SleepPreferencesDialog(
    initial: SleepPreferences,
    onDismiss: () -> Unit,
    onSave: (SleepPreferences) -> Unit
) {
    var goalHours by rememberSaveable { mutableStateOf("%.1f".format(initial.sleepGoalMinutes / 60.0)) }
    var bedtime by rememberSaveable {
        mutableStateOf("%02d:%02d".format(initial.bedtimeMinuteOfDay / 60, initial.bedtimeMinuteOfDay % 60))
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep goals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = goalHours,
                    onValueChange = { goalHours = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nightly sleep goal (hours)") },
                    supportingText = { Text("Choose between 1 and 16 hours.") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = bedtime,
                    onValueChange = { bedtime = it.take(5); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Bedtime target (24-hour HH:mm)") },
                    supportingText = { Text("Example: 22:30") },
                    singleLine = true
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val hours = goalHours.toDoubleOrNull()
                val time = runCatching { LocalTime.parse(bedtime) }.getOrNull()
                when {
                    hours == null || hours !in 1.0..16.0 ->
                        error = "Enter a sleep goal from 1 to 16 hours."
                    time == null ->
                        error = "Enter bedtime as HH:mm, for example 22:30."
                    else -> onSave(
                        SleepPreferences(
                            sleepGoalMinutes = (hours * 60.0).roundToInt(),
                            bedtimeMinuteOfDay = time.hour * 60 + time.minute
                        )
                    )
                }
            }) { Text("Save goals") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
