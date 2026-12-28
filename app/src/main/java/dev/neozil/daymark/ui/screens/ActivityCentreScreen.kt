package dev.neozil.daymark.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.core.HabitLog
import dev.neozil.daymark.core.HabitRecord
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking
import dev.neozil.daymark.data.ActivitySession
import dev.neozil.daymark.data.WellnessEntry
import dev.neozil.daymark.data.WellnessMetric
import dev.neozil.daymark.data.room.ManagedRecordModule
import dev.neozil.daymark.data.room.ManagedRecordItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ActivityCentreCategory(
    val label: String,
    val managedModule: ManagedRecordModule
) {
    ALL("All", ManagedRecordModule.ALL),
    HABITS("Habits", ManagedRecordModule.HABIT_PROGRESS),
    SLEEP("Sleep", ManagedRecordModule.SLEEP_REST),
    TIMED_ACTIVITY("Timed", ManagedRecordModule.TIMED_ACTIVITY),
    CALORIES("Calories", ManagedRecordModule.CALORIES),
    BODY_WEIGHT("Weight", ManagedRecordModule.BODY_WEIGHT)
}

internal enum class ActivityCentreInclusionFilter(
    val label: String,
    val includedOnly: Boolean?
) {
    ALL("All records", null),
    INCLUDED("Included", true),
    EXCLUDED("Excluded", false)
}

data class ActivityCentreItem(
    val id: String,
    val recordKey: String = id,
    val category: ActivityCentreCategory,
    val title: String,
    val detail: String,
    val timestamp: Long,
    val state: String,
    val included: Boolean = true,
    val habit: HabitRecord? = null
)

private fun durationLabel(durationMillis: Long): String {
    val totalMinutes = durationMillis.coerceAtLeast(0L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
}

internal fun buildActivityCentreItems(
    habits: List<HabitRecord>,
    habitLogs: List<HabitLog>,
    sleepSessions: List<SleepSession>,
    activitySessions: List<ActivitySession>,
    calorieEntries: List<WellnessEntry>,
    weightEntries: List<WellnessEntry>,
    now: Long = System.currentTimeMillis()
): List<ActivityCentreItem> {
    val habitsById = habits.associateBy { it.id }
    return buildList {
        // Timed-session progress is a projection of the session, not a second activity.
        // Keep ordinary habit logs in the global feed and show the timed session once.
        habitLogs.filter { it.sourceSessionId == null }.forEach { log ->
            val habit = habitsById[log.habitId]
            val unit = habit?.unit?.takeIf { it.isNotBlank() } ?: "progress"
            add(
                ActivityCentreItem(
                    id = "habit-log:${log.id}",
                    recordKey = "habit-log:${log.id}",
                    category = ActivityCentreCategory.HABITS,
                    title = habit?.title ?: "Habit progress",
                    detail = "${log.amount} ${unit} · ${log.date}",
                    timestamp = log.loggedAt,
                    state = if (habit?.archived == true) "Archived" else "Saved",
                    included = log.included,
                    habit = habit
                )
            )
        }
        sleepSessions.forEach { session ->
            val duration = SleepTracking.durationMinutes(session, now) * 60_000L
            add(
                ActivityCentreItem(
                    id = "sleep:${session.id}",
                    recordKey = "sleep:${session.id}",
                    category = ActivityCentreCategory.SLEEP,
                    title = if (session.kind == SleepKind.NIGHT_SLEEP) "Night sleep" else "Nap / rest",
                    detail = "${durationLabel(duration)} · ${SleepTracking.sessionDate(session)}",
                    timestamp = session.startAt,
                    state = if (session.endAt == null) "Active" else "Completed",
                    included = session.included
                )
            )
        }
        activitySessions.forEach { session ->
            val habit = habitsById[session.habitId]
            val note = session.note.trim().takeIf { it.isNotEmpty() }
            add(
                ActivityCentreItem(
                    id = "timed:${session.id}",
                    recordKey = "activity:${session.id}",
                    category = ActivityCentreCategory.TIMED_ACTIVITY,
                    title = habit?.title ?: session.type.ifBlank { "Timed activity" },
                    detail = buildString {
                        append(session.type)
                        append(" · ")
                        append(durationLabel(session.durationMillis(now)))
                        if (note != null) {
                            append(" · ")
                            append(note)
                        }
                    },
                    timestamp = session.startAt,
                    state = if (session.endAt == null) "Active" else "Completed",
                    included = session.included,
                    habit = habit
                )
            )
        }
        calorieEntries.filter { it.metric == WellnessMetric.CALORIE_INTAKE }.forEach { entry ->
            val note = entry.note.trim().takeIf { it.isNotEmpty() }
            add(
                ActivityCentreItem(
                    id = "calories:${entry.id}",
                    recordKey = "wellness:${entry.id}",
                    category = ActivityCentreCategory.CALORIES,
                    title = "Calories",
                    detail = "${"%.0f".format(Locale.US, entry.value)} ${entry.unit}" +
                        if (note == null) "" else " · $note",
                    timestamp = entry.loggedAt,
                    state = "Saved",
                    included = entry.included
                )
            )
        }
        weightEntries.filter { it.metric == WellnessMetric.BODY_WEIGHT }.forEach { entry ->
            val note = entry.note.trim().takeIf { it.isNotEmpty() }
            add(
                ActivityCentreItem(
                    id = "weight:${entry.id}",
                    recordKey = "wellness:${entry.id}",
                    category = ActivityCentreCategory.BODY_WEIGHT,
                    title = "Body weight",
                    detail = "${"%.1f".format(Locale.US, entry.value)} ${entry.unit} · ${entry.date}" +
                        if (note == null) "" else " · $note",
                    timestamp = entry.loggedAt,
                    state = "Saved",
                    included = entry.included
                )
            )
        }
    }.sortedWith(compareByDescending<ActivityCentreItem> { it.timestamp }.thenBy { it.id })
}

internal enum class ActivityCentreRange(val label: String, val days: Int?) {
    ALL("All time", null),
    WEEK("7 days", 7),
    MONTH("30 days", 30),
    QUARTER("90 days", 90),
    YEAR("1 year", 365)
}

internal fun filterActivityCentreItems(
    records: List<ActivityCentreItem>,
    category: ActivityCentreCategory,
    query: String,
    rangeDays: Int? = null,
    now: Long = System.currentTimeMillis(),
    includedOnly: Boolean? = null
): List<ActivityCentreItem> {
    require(rangeDays == null || rangeDays > 0) { "The activity range must be positive." }
    val normalized = query.trim().lowercase()
    val earliestTimestamp = rangeDays?.let { now - it.toLong() * 24L * 60L * 60L * 1000L }
    return records.asSequence()
        .filter { category == ActivityCentreCategory.ALL || it.category == category }
        .filter { includedOnly == null || it.included == includedOnly }
        .filter {
            it.timestamp <= now &&
                (earliestTimestamp == null || it.timestamp >= earliestTimestamp)
        }
        .filter {
            normalized.isBlank() ||
                it.title.lowercase().contains(normalized) ||
                it.detail.lowercase().contains(normalized) ||
                it.state.lowercase().contains(normalized)
        }
        .sortedWith(compareByDescending<ActivityCentreItem> { it.timestamp }.thenBy { it.id })
        .toList()
}

@Composable
fun ActivityCentreScreen(
    records: List<ActivityCentreItem>,
    managedRecords: List<ManagedRecordItem>,
    onManageRecords: (ManagedRecordModule) -> Unit,
    onBulkSetIncluded: (List<ManagedRecordItem>, Boolean) -> Unit,
    onBulkDelete: (List<ManagedRecordItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    var categoryName by rememberSaveable { mutableStateOf(ActivityCentreCategory.ALL.name) }
    var rangeName by rememberSaveable { mutableStateOf(ActivityCentreRange.ALL.name) }
    var inclusionName by rememberSaveable { mutableStateOf(ActivityCentreInclusionFilter.ALL.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    val category = ActivityCentreCategory.entries.firstOrNull { it.name == categoryName }
        ?: ActivityCentreCategory.ALL
    val range = ActivityCentreRange.entries.firstOrNull { it.name == rangeName }
        ?: ActivityCentreRange.ALL
    val inclusionFilter = ActivityCentreInclusionFilter.entries.firstOrNull { it.name == inclusionName }
        ?: ActivityCentreInclusionFilter.ALL
    val visible = remember(records, category, range, inclusionFilter, query) {
        filterActivityCentreItems(
            records = records,
            category = category,
            query = query,
            rangeDays = range.days,
            includedOnly = inclusionFilter.includedOnly
        )
    }
    val managedByKey = remember(managedRecords) { managedRecords.associateBy { it.stableKey } }
    // Only visible rows participate in bulk actions, so filtered-out records cannot be
    // included accidentally even if the current selection was restored after rotation.
    val selectedRecords = remember(visible, selectedKeys, managedByKey) {
        visible.asSequence()
            .filter { it.id in selectedKeys }
            .mapNotNull { managedByKey[it.recordKey] }
            .toList()
    }
    val selectionContainsActive = selectedRecords.any { it.active }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("Recent activity", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButton(
                onClick = {
                    selectionMode = !selectionMode
                    selectedKeys = emptySet()
                }
            ) { Text(if (selectionMode) "Done" else "Select") }
        }
        Text(
            "${visible.size} shown · ${records.size} loaded · newest first",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActivityCentreCategory.entries.forEach { option ->
                FilterChip(
                    selected = category == option,
                    onClick = {
                        categoryName = option.name
                        selectedKeys = emptySet()
                    },
                    label = { Text(option.label) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActivityCentreRange.entries.forEach { option ->
                FilterChip(
                    selected = range == option,
                    onClick = {
                        rangeName = option.name
                        selectedKeys = emptySet()
                    },
                    label = { Text(option.label) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActivityCentreInclusionFilter.entries.forEach { option ->
                FilterChip(
                    selected = inclusionFilter == option,
                    onClick = {
                        inclusionName = option.name
                        selectedKeys = emptySet()
                    },
                    label = { Text(option.label) }
                )
            }
        }
        if (selectionMode && selectedRecords.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = MaterialTheme.shapes.large
            ) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${selectedRecords.size} selected", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            enabled = !selectionContainsActive,
                            onClick = {
                                onBulkSetIncluded(selectedRecords, true)
                                selectedKeys = emptySet()
                            }
                        ) { Text("Include") }
                        TextButton(
                            enabled = !selectionContainsActive,
                            onClick = {
                                onBulkSetIncluded(selectedRecords, false)
                                selectedKeys = emptySet()
                            }
                        ) { Text("Exclude") }
                        TextButton(
                            enabled = !selectionContainsActive,
                            onClick = { showBulkDeleteConfirmation = true }
                        ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { selectedKeys = emptySet() }) { Text("Clear") }
                    }
                    if (selectionContainsActive) {
                        Text(
                            "Finish active timers before changing their calculation state or deleting them.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                selectedKeys = emptySet()
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search activity") }
        )
        Spacer(Modifier.height(8.dp))
        if (visible.isEmpty()) {
            Text(
                if (records.isEmpty()) "Your saved activity will appear here."
                else "No activity matches this search or filter.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visible, key = { it.id }) { item ->
                    val selected = item.id in selectedKeys
                    val cardModifier = Modifier.fillMaxWidth().clickable {
                        if (selectionMode) {
                            selectedKeys = if (selected) selectedKeys - item.id else selectedKeys + item.id
                        } else {
                            onManageRecords(item.category.managedModule)
                        }
                    }
                    Card(
                        modifier = cardModifier,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                if (selectionMode) {
                                    Checkbox(
                                        checked = selected,
                                        onCheckedChange = { checked ->
                                            selectedKeys = if (checked) selectedKeys + item.id else selectedKeys - item.id
                                        }
                                    )
                                }
                                Text(
                                    item.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    if (!item.included) "Excluded" else item.state,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.state == "Active") MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(item.detail, style = MaterialTheme.typography.bodySmall)
                            Text(
                                Instant.ofEpochMilli(item.timestamp).atZone(ZoneId.systemDefault())
                                    .format(DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm")),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        if (showBulkDeleteConfirmation) {
            AlertDialog(
                onDismissRequest = { showBulkDeleteConfirmation = false },
                title = { Text("Delete selected records permanently?") },
                text = {
                    Text("This permanently deletes ${selectedRecords.size} selected records. This action cannot be undone.")
                },
                confirmButton = {
                    TextButton(
                        enabled = selectedRecords.isNotEmpty() && !selectionContainsActive,
                        onClick = {
                            onBulkDelete(selectedRecords)
                            selectedKeys = emptySet()
                            showBulkDeleteConfirmation = false
                        }
                    ) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { showBulkDeleteConfirmation = false }) { Text("Cancel") }
                }
            )
        }
    }
}
