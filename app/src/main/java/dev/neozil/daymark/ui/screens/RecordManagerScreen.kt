package dev.neozil.daymark.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.data.room.ManagedRecordItem

private enum class RecordVisibilityFilter(val key: String, val label: String) {
    ALL("all", "All"),
    INCLUDED("included", "Included"),
    EXCLUDED("excluded", "Excluded")
}

/**
 * Shared presentation for module record lists and the History Activity Centre.
 * Include and Exclude controls remain visible together. Active timers cannot be
 * excluded, edited or permanently deleted.
 */
@Composable
fun RecordManagerScreen(
    title: String,
    subtitle: String,
    records: List<ManagedRecordItem>,
    onSetIncluded: (ManagedRecordItem, Boolean) -> Unit,
    onEdit: (ManagedRecordItem) -> Unit,
    onDelete: (ManagedRecordItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by rememberSaveable { mutableStateOf("") }
    var filterKey by rememberSaveable { mutableStateOf(RecordVisibilityFilter.ALL.key) }
    var newestFirst by rememberSaveable { mutableStateOf(true) }
    var deleteCandidate by remember { mutableStateOf<ManagedRecordItem?>(null) }
    val filter = RecordVisibilityFilter.entries.firstOrNull { it.key == filterKey }
        ?: RecordVisibilityFilter.ALL

    val visibleRecords = remember(records, search, filter, newestFirst) {
        val filtered = records.asSequence()
            .filter { record ->
                when (filter) {
                    RecordVisibilityFilter.ALL -> true
                    RecordVisibilityFilter.INCLUDED -> record.included
                    RecordVisibilityFilter.EXCLUDED -> !record.included
                }
            }
            .filter { it.searchableText.contains(search.trim(), ignoreCase = true) }
        if (newestFirst) {
            filtered.sortedWith(compareByDescending<ManagedRecordItem> { it.sortTimestamp }.thenBy { it.stableKey })
                .toList()
        } else {
            filtered.sortedWith(compareBy<ManagedRecordItem> { it.sortTimestamp }.thenBy { it.stableKey })
                .toList()
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search records") }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RecordVisibilityFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filterKey = option.key },
                    label = { Text(option.label) }
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { newestFirst = !newestFirst }) {
                Text(if (newestFirst) "Newest" else "Oldest")
            }
        }
        Text(
            "${visibleRecords.size} records",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (visibleRecords.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No matching records", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Try another search or visibility filter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleRecords, key = { it.stableKey }) { record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(record.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        record.module.label + " · " + record.date,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    if (record.active) "Active" else if (record.included) "Included" else "Excluded",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (record.included) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (record.detail.isNotBlank()) {
                                Text(record.detail, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = record.included,
                                    onClick = { if (!record.included) onSetIncluded(record, true) },
                                    label = { Text("Include") }
                                )
                                FilterChip(
                                    selected = !record.included,
                                    enabled = !record.active,
                                    onClick = { if (record.included && !record.active) onSetIncluded(record, false) },
                                    label = { Text("Exclude") }
                                )
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    enabled = record.canEdit && !record.active,
                                    onClick = { onEdit(record) }
                                ) { Text("Edit") }
                                TextButton(
                                    enabled = !record.active,
                                    onClick = { deleteCandidate = record }
                                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { record ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete this record permanently?") },
            text = {
                Text(
                    "This permanently removes “${record.title}” from Daymark. " +
                        "Excluding a record is reversible; permanent deletion is not."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(record)
                    deleteCandidate = null
                }) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Keep record") }
            }
        )
    }
}
