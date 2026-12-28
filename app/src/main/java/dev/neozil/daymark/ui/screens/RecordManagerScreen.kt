package dev.neozil.daymark.ui.screens
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.platform.testTag

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import dev.neozil.daymark.data.room.ManagedRecordItem
import dev.neozil.daymark.data.room.ManagedRecordEdit
import dev.neozil.daymark.data.room.ManagedRecordModule
import dev.neozil.daymark.data.room.RoomDuplicateDetector
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val recordEditorDateTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
private val recordTimeOnlyFormat = DateTimeFormatter.ofPattern("HH:mm")

private fun formatRecordDateGroup(date: String): String {
    val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return date
    return when (parsed) {
        LocalDate.now() -> "Today"
        LocalDate.now().minusDays(1) -> "Yesterday"
        else -> date
    }
}

private fun formatRecordTime(timestamp: Long): String =
    LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
        .format(recordTimeOnlyFormat)

private fun formatRecordEditorDateTime(timestamp: Long): String =
    LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
        .format(recordEditorDateTimeFormat)

private fun parseRecordEditorDateTime(value: String): Long? = runCatching {
    LocalDateTime.parse(value.trim(), recordEditorDateTimeFormat)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}.getOrNull()

@Composable
private fun RecordEditDialog(
    record: ManagedRecordItem,
    onDismiss: () -> Unit,
    onSave: (ManagedRecordEdit) -> Unit
) {
    val initial = record.editData ?: return
    var date by rememberSaveable(record.stableKey) {
        mutableStateOf(when (initial) {
            is ManagedRecordEdit.HabitProgress -> initial.date
            is ManagedRecordEdit.ActivitySession -> initial.logDate
            is ManagedRecordEdit.WellnessEntry -> initial.date
            is ManagedRecordEdit.SleepSession -> ""
        })
    }
    var amount by rememberSaveable(record.stableKey) {
        mutableStateOf((initial as? ManagedRecordEdit.HabitProgress)?.amount?.toString().orEmpty())
    }
    var value by rememberSaveable(record.stableKey) {
        mutableStateOf((initial as? ManagedRecordEdit.WellnessEntry)?.value?.toString().orEmpty())
    }
    var unit by rememberSaveable(record.stableKey) {
        mutableStateOf((initial as? ManagedRecordEdit.WellnessEntry)?.unit.orEmpty())
    }
    var note by rememberSaveable(record.stableKey) {
        mutableStateOf(when (initial) {
            is ManagedRecordEdit.ActivitySession -> initial.note
            is ManagedRecordEdit.WellnessEntry -> initial.note
            else -> ""
        })
    }
    var start by rememberSaveable(record.stableKey) {
        mutableStateOf(when (initial) {
            is ManagedRecordEdit.SleepSession -> formatRecordEditorDateTime(initial.startAt)
            is ManagedRecordEdit.ActivitySession -> formatRecordEditorDateTime(initial.startAt)
            else -> ""
        })
    }
    var end by rememberSaveable(record.stableKey) {
        mutableStateOf(when (initial) {
            is ManagedRecordEdit.SleepSession -> formatRecordEditorDateTime(initial.endAt)
            is ManagedRecordEdit.ActivitySession -> formatRecordEditorDateTime(initial.endAt)
            else -> ""
        })
    }
    var sleepKind by rememberSaveable(record.stableKey) {
        mutableStateOf((initial as? ManagedRecordEdit.SleepSession)?.kind ?: "NIGHT_SLEEP")
    }
    var error by rememberSaveable(record.stableKey) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${record.title}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (initial) {
                    is ManagedRecordEdit.HabitProgress -> {
                        OutlinedTextField(
                            value = amount, onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Amount") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = date, onValueChange = { date = it },
                            label = { Text("Date · yyyy-MM-dd") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is ManagedRecordEdit.SleepSession -> {
                        OutlinedTextField(
                            value = start, onValueChange = { start = it },
                            label = { Text("Start · yyyy-MM-dd HH:mm") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = end, onValueChange = { end = it },
                            label = { Text("End · yyyy-MM-dd HH:mm") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = sleepKind == "NIGHT_SLEEP",
                                onClick = { sleepKind = "NIGHT_SLEEP" },
                                label = { Text("Night sleep") }
                            )
                            FilterChip(
                                selected = sleepKind == "NAP",
                                onClick = { sleepKind = "NAP" },
                                label = { Text("Nap / rest") }
                            )
                        }
                    }
                    is ManagedRecordEdit.ActivitySession -> {
                        OutlinedTextField(
                            value = start, onValueChange = { start = it },
                            label = { Text("Start · yyyy-MM-dd HH:mm") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = end, onValueChange = { end = it },
                            label = { Text("End · yyyy-MM-dd HH:mm") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = date, onValueChange = { date = it },
                            label = { Text("Progress date · yyyy-MM-dd") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = note, onValueChange = { note = it },
                            label = { Text("Note") }, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is ManagedRecordEdit.WellnessEntry -> {
                        OutlinedTextField(
                            value = date, onValueChange = { date = it },
                            label = { Text("Date · yyyy-MM-dd") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = value, onValueChange = { value = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Value") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (record.module == dev.neozil.daymark.data.room.ManagedRecordModule.BODY_WEIGHT) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("kg", "lb").forEach { candidate ->
                                    FilterChip(
                                        selected = unit == candidate,
                                        onClick = { unit = candidate },
                                        label = { Text(candidate) }
                                    )
                                }
                            }
                        }
                        if (record.module == dev.neozil.daymark.data.room.ManagedRecordModule.CALORIES) {
                            Text("Unit: kcal", style = MaterialTheme.typography.bodySmall)
                        }
                        if (record.module == dev.neozil.daymark.data.room.ManagedRecordModule.CALORIES) {
                            OutlinedTextField(
                                value = note, onValueChange = { note = it },
                                label = { Text("Note") }, modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val result = runCatching {
                    when (initial) {
                        is ManagedRecordEdit.HabitProgress -> {
                            LocalDate.parse(date)
                            ManagedRecordEdit.HabitProgress(date, amount.toInt().also {
                                require(it > 0) { "Amount must be greater than zero." }
                            })
                        }
                        is ManagedRecordEdit.SleepSession -> {
                            val startAt = parseRecordEditorDateTime(start)
                                ?: throw IllegalArgumentException("Enter a valid start date and time.")
                            val endAt = parseRecordEditorDateTime(end)
                                ?: throw IllegalArgumentException("Enter a valid end date and time.")
                            require(endAt - startAt >= 60_000L) { "A completed session must last at least one minute." }
                            ManagedRecordEdit.SleepSession(startAt, endAt, sleepKind)
                        }
                        is ManagedRecordEdit.ActivitySession -> {
                            val startAt = parseRecordEditorDateTime(start)
                                ?: throw IllegalArgumentException("Enter a valid start date and time.")
                            val endAt = parseRecordEditorDateTime(end)
                                ?: throw IllegalArgumentException("Enter a valid end date and time.")
                            LocalDate.parse(date)
                            require(endAt - startAt >= 60_000L) { "A completed session must last at least one minute." }
                            ManagedRecordEdit.ActivitySession(startAt, endAt, note, date)
                        }
                        is ManagedRecordEdit.WellnessEntry -> {
                            LocalDate.parse(date)
                            val numericValue = value.toDouble()
                            require(numericValue.isFinite() && numericValue > 0.0) { "Value must be greater than zero." }
                            val validatedUnit = if (record.module == dev.neozil.daymark.data.room.ManagedRecordModule.CALORIES) "kcal" else unit
                            ManagedRecordEdit.WellnessEntry(date, numericValue, validatedUnit, note)
                        }
                    }
                }
                result.onSuccess(onSave).onFailure { error = it.message ?: "Check the entered values." }
            }) { Text("Save changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Shared presentation for module record lists and the History Activity Centre.
 * Include and Exclude controls remain visible together. Active timers cannot be
 * excluded, edited or permanently deleted.
 */
/**
 * Shared presentation for module record lists and the History Activity Centre.
 * A single LazyColumn owns both the filters and the records, so controls scroll
 * away naturally instead of squeezing the actual record list into a short viewport.
 */
@Composable
fun RecordManagerScreen(
    title: String,
    subtitle: String,
    records: List<ManagedRecordItem>,
    initialModule: ManagedRecordModule = ManagedRecordModule.ALL,
    onSetIncluded: (ManagedRecordItem, Boolean) -> Unit,
    onEdit: (ManagedRecordItem, ManagedRecordEdit) -> Unit,
    onDelete: (ManagedRecordItem) -> Unit,
    onBulkSetIncluded: (List<ManagedRecordItem>, Boolean) -> Unit,
    onBulkDelete: (List<ManagedRecordItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by rememberSaveable { mutableStateOf("") }
    var moduleKey by rememberSaveable(initialModule) { mutableStateOf(initialModule.name) }
    var filterKey by rememberSaveable { mutableStateOf(RecordVisibilityFilter.ALL.key) }
    var fromDateText by rememberSaveable { mutableStateOf("") }
    var toDateText by rememberSaveable { mutableStateOf("") }
    var showDateRange by rememberSaveable { mutableStateOf(false) }
    var moduleMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var newestFirst by rememberSaveable { mutableStateOf(true) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ManagedRecordItem?>(null) }
    var editCandidate by remember { mutableStateOf<ManagedRecordItem?>(null) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var expandedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirmation by remember { mutableStateOf(false) }
    var dismissedDuplicateKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    val module = ManagedRecordModule.entries.firstOrNull { it.name == moduleKey }
        ?: ManagedRecordModule.ALL
    val moduleRecords = remember(records, module) {
        if (module == ManagedRecordModule.ALL) records else records.filter { it.module == module }
    }
    val filter = RecordVisibilityFilter.entries.firstOrNull { it.key == filterKey }
        ?: RecordVisibilityFilter.ALL

    val duplicateSuggestions = remember(moduleRecords) {
        RoomDuplicateDetector.findSuggestions(moduleRecords)
    }.filterNot { it.stableKey in dismissedDuplicateKeys }

    val parsedDateRange = remember(fromDateText, toDateText) {
        parseRecordDateRange(fromDateText, toDateText)
    }
    val dateRange = (parsedDateRange as? RecordDateRangeInput.Valid)?.range
    val dateRangeError = (parsedDateRange as? RecordDateRangeInput.Invalid)?.message

    val visibleRecords = remember(moduleRecords, search, filter, newestFirst, dateRange) {
        filterManagedRecords(
            records = moduleRecords,
            search = search,
            visibility = filter,
            dateRange = dateRange,
            newestFirst = newestFirst
        )
    }
    val visibleSummary = remember(visibleRecords) {
        summarizeManagedRecords(visibleRecords)
    }
    // Selection always follows the visible result set, so hidden rows can never be
    // included in a later bulk action after a filter or search change.
    val selectedRecords = remember(visibleRecords, selectedKeys) {
        visibleRecords.filter { it.stableKey in selectedKeys }
    }
    val selectionContainsActive = selectedRecords.any { it.active }
    val recordsGroupedByDate = remember(visibleRecords) {
        visibleRecords.groupBy { it.date }
    }
    val hasDateFilter = fromDateText.isNotBlank() || toDateText.isNotBlank()

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("record-manager-scroll"),
        contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "record-manager-heading") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    TextButton(
                        onClick = {
                            selectionMode = !selectionMode
                            selectedKeys = emptySet()
                        }
                    ) { Text(if (selectionMode) "Done" else "Select") }
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "record-manager-module-date") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    TextButton(onClick = { moduleMenuExpanded = true }) {
                        Text(if (module == ManagedRecordModule.ALL) "All modules  ▾" else "${module.label}  ▾")
                    }
                    DropdownMenu(
                        expanded = moduleMenuExpanded,
                        onDismissRequest = { moduleMenuExpanded = false }
                    ) {
                        ManagedRecordModule.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    moduleKey = option.name
                                    selectedKeys = emptySet()
                                    moduleMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showDateRange = !showDateRange }) {
                    Text(
                        when {
                            hasDateFilter -> "Date range •"
                            showDateRange -> "Hide dates"
                            else -> "Date range"
                        }
                    )
                }
            }
        }

        item(key = "record-manager-search") {
            OutlinedTextField(
                value = search,
                onValueChange = {
                    search = it
                    selectedKeys = emptySet()
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search records") }
            )
        }

        item(key = "record-manager-filters") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecordVisibilityFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = {
                            filterKey = option.key
                            selectedKeys = emptySet()
                        },
                        label = { Text(option.label, maxLines = 1) }
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        newestFirst = !newestFirst
                        selectedKeys = emptySet()
                    }
                ) {
                    Text(if (newestFirst) "Newest" else "Oldest", maxLines = 1)
                }
            }
        }

        item(key = "record-manager-count") {
            Text(
                "${visibleRecords.size} records · ${visibleSummary.included} included · ${visibleSummary.excluded} excluded",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showDateRange || hasDateFilter) {
            item(key = "record-manager-date-range") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = fromDateText,
                            onValueChange = {
                                fromDateText = it.filter { character ->
                                    character.isDigit() || character == '-'
                                }.take(10)
                                selectedKeys = emptySet()
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("From date") },
                            placeholder = { Text("YYYY-MM-DD") }
                        )
                        OutlinedTextField(
                            value = toDateText,
                            onValueChange = {
                                toDateText = it.filter { character ->
                                    character.isDigit() || character == '-'
                                }.take(10)
                                selectedKeys = emptySet()
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("To date") },
                            placeholder = { Text("YYYY-MM-DD") }
                        )
                    }
                    if (hasDateFilter) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                fromDateText = ""
                                toDateText = ""
                                selectedKeys = emptySet()
                                showDateRange = false
                            }) { Text("Clear date filter") }
                        }
                    }
                }
            }
        }

        if (dateRangeError != null) {
            item(key = "record-manager-date-error") {
                Text(
                    dateRangeError,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        duplicateSuggestions.take(3).forEach { suggestion ->
            item(key = "duplicate:${suggestion.stableKey}") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Possible duplicate", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(suggestion.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            suggestion.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                dismissedDuplicateKeys = dismissedDuplicateKeys + suggestion.stableKey
                            }
                        ) { Text("Keep both") }
                    }
                }
            }
        }

        if (selectionMode && selectedRecords.isNotEmpty()) {
            item(key = "record-manager-selection-actions") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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
                                "Finish active timers before changing or deleting them.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (visibleRecords.isEmpty()) {
            item(key = "record-manager-empty") {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No matching records", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Try another search or filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            recordsGroupedByDate.forEach { (date, dateRecords) ->
                item(key = "date-group:${date}") {
                    Text(
                        formatRecordDateGroup(date),
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 7.dp, bottom = 1.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(dateRecords, key = { it.stableKey }) { record ->
                    val expanded = record.stableKey in expandedKeys
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (selectionMode) {
                                selectedKeys = if (record.stableKey in selectedKeys) {
                                    selectedKeys - record.stableKey
                                } else {
                                    selectedKeys + record.stableKey
                                }
                            } else {
                                expandedKeys = if (expanded) expandedKeys - record.stableKey
                                    else expandedKeys + record.stableKey
                            }
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectionMode) {
                                    Checkbox(
                                        checked = record.stableKey in selectedKeys,
                                        onCheckedChange = { checked ->
                                            selectedKeys = if (checked) selectedKeys + record.stableKey
                                                else selectedKeys - record.stableKey
                                        }
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(record.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text(
                                        record.module.label + " · " + record.date + " · " +
                                            formatRecordTime(record.sortTimestamp),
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
                                Text(
                                    record.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = if (expanded) Int.MAX_VALUE else 1
                                )
                            }

                            if (expanded) {
                                if (record.active) {
                                    Text(
                                        "Finish this session before changing or deleting it.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        modifier = Modifier.weight(1f),
                                        selected = record.included,
                                        enabled = !record.active,
                                        onClick = {
                                            if (!record.active && !record.included) onSetIncluded(record, true)
                                        },
                                        label = { Text("Include", maxLines = 1) }
                                    )
                                    FilterChip(
                                        modifier = Modifier.weight(1f),
                                        selected = !record.included,
                                        enabled = !record.active,
                                        onClick = {
                                            if (!record.active && record.included) onSetIncluded(record, false)
                                        },
                                        label = { Text("Exclude", maxLines = 1) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(
                                        modifier = Modifier.weight(1f),
                                        enabled = record.canEdit && !record.active && record.editData != null,
                                        onClick = { editCandidate = record }
                                    ) { Text("Edit", maxLines = 1) }
                                    TextButton(
                                        modifier = Modifier.weight(1f),
                                        enabled = !record.active,
                                        onClick = { deleteCandidate = record }
                                    ) { Text("Delete", maxLines = 1, color = MaterialTheme.colorScheme.error) }
                                }
                            } else if (!selectionMode) {
                                Text(
                                    "Tap to view actions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editCandidate?.let { record ->
        RecordEditDialog(
            record = record,
            onDismiss = { editCandidate = null },
            onSave = { change ->
                onEdit(record, change)
                editCandidate = null
            }
        )
    }

    if (showBulkDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirmation = false },
            title = { Text("Delete selected records permanently?") },
            text = {
                Text(
                    "This permanently deletes ${selectedRecords.size} selected records. " +
                        "The record types are stored separately, so any item that cannot be removed will remain and be reported."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onBulkDelete(selectedRecords)
                    selectedKeys = emptySet()
                    showBulkDeleteConfirmation = false
                }) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirmation = false }) { Text("Cancel") }
            }
        )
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

