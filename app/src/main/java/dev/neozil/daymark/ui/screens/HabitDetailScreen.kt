package dev.neozil.daymark.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.ui.theme.DaymarkSpacing
import dev.neozil.daymark.data.ActivitySession
import dev.neozil.daymark.core.HabitDaySummary
import dev.neozil.daymark.core.HabitKind
import dev.neozil.daymark.core.HabitProgress
import dev.neozil.daymark.core.HabitRecord
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HabitDetailScreen(
    habit: HabitRecord,
    history: List<HabitDaySummary>,
    todayTotals: Map<String, Int>,
    activitySessions: List<ActivitySession> = emptyList(),
    currentTimeMillis: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    onEdit: (HabitRecord) -> Unit,
    onArchive: (HabitRecord) -> Unit,
    onDelete: (HabitRecord) -> Unit,
    onSetEntry: (String, String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val todayKey = today.toString()
    var selectedDateText by rememberSaveable(habit.id) { mutableStateOf(todayKey) }
    var monthText by rememberSaveable(habit.id) { mutableStateOf(YearMonth.from(today).toString()) }
    var showEditEntry by rememberSaveable(habit.id) { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val selectedDate = runCatching { LocalDate.parse(selectedDateText) }.getOrDefault(today)
    val month = runCatching { YearMonth.parse(monthText) }.getOrDefault(YearMonth.from(today))
    val totalsByDate = remember(history, habit.id, todayTotals) {
        history.associate { item -> item.date to (item.habitTotals[habit.id] ?: 0) }
            .toMutableMap()
            .apply { put(todayKey, todayTotals[habit.id] ?: 0) }
    }
    val currentTotal = totalsByDate[selectedDateText] ?: 0
    val todayTotal = todayTotals[habit.id] ?: 0
    val streakTarget = if (habit.goalEnabled) habit.target else 1
    val currentStreak = HabitProgress.currentStreak(habit.id, streakTarget, history, today)
    val bestStreak = HabitProgress.longestStreak(habit.id, streakTarget, history)
    val trackedDays = history.count {
        val amount = it.habitTotals[habit.id] ?: 0
        if (habit.goalEnabled) amount >= habit.target else amount > 0
    }
    val timedSessions = activitySessions.filter { it.habitId == habit.id }
        .sortedByDescending { it.startAt }

    Column(
        modifier = modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DaymarkSpacing.pageHorizontal)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text("Habit details", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(habit.title, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Habit actions")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit habit") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { menuExpanded = false; onEdit(habit) }
                    )
                    if (habit.archived) {
                        DropdownMenuItem(
                            text = { Text("Restore habit") },
                            leadingIcon = { Icon(Icons.Outlined.Restore, contentDescription = null) },
                            onClick = { menuExpanded = false; onArchive(habit.copy(archived = false)) }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Archive habit") },
                            leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                            onClick = { menuExpanded = false; onArchive(habit.copy(archived = true)) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete permanently", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null,
                            tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onDelete(habit) }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(habit.tintColor), shape = MaterialTheme.shapes.large,
                        modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(habitIcon(habit.iconKey), contentDescription = null,
                                tint = Color(habit.accentColor), modifier = Modifier.size(27.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(habit.category.uppercase(), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
            if (habit.trackingMode == dev.neozil.daymark.core.TrackingMode.SESSION && !habit.goalEnabled)
                "Freestyle time tracking" else habitGoal(habit),
            style = MaterialTheme.typography.titleMedium
        )
                    }
                    if (habit.archived) {
                        Text("Archived", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("TODAY", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(formatHabitValue(todayTotal, habit), style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    if (habit.goalEnabled) {
                        Text("of " + habitGoal(habit), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.weight(1f))
                        Text((HabitProgress.progressRatio(todayTotal, habit.target) * 100).toInt().toString() + "%",
                            style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    } else {
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (habit.trackingMode == dev.neozil.daymark.core.TrackingMode.SESSION) "FREESTYLE" else "NO TARGET",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (habit.goalEnabled) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { HabitProgress.progressRatio(todayTotal, habit.target) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = Color(habit.accentColor),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    if (habit.goalEnabled) {
                        if (HabitProgress.isComplete(todayTotal, habit.target)) "Today's goal reached"
                        else if (todayTotal > 0) "You're making progress"
                        else "Ready when you are"
                    } else if (habit.trackingMode == dev.neozil.daymark.core.TrackingMode.SESSION) {
                        if (todayTotal > 0) "Time tracked today · no target set" else "Freestyle tracking · no daily target"
                    } else {
                        if (todayTotal > 0) "Entries recorded" else "Ready when you are"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(DaymarkSpacing.section))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            DetailMetric("Current streak", currentStreak.toString(), "days", Modifier.weight(1f))
            DetailMetric("Best streak", bestStreak.toString(), "days", Modifier.weight(1f))
            DetailMetric(if (habit.goalEnabled) "Goal days" else "Days logged", trackedDays.toString(),
                if (habit.goalEnabled) "completed" else "active", Modifier.weight(1f))
        }

        Spacer(Modifier.height(DaymarkSpacing.sectionLarge))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Activity", style = MaterialTheme.typography.titleLarge)
                Text("Choose a day to inspect or correct its entry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { monthText = month.minusMonths(1).toString() }) {
                        Text("‹", style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = {
                        val next = month.plusMonths(1)
                        if (!next.isAfter(YearMonth.from(today))) monthText = next.toString()
                    }, enabled = month.isBefore(YearMonth.from(today))) {
                        Text("›", style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(day, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val dates: List<LocalDate?> =
                    List(month.atDay(1).dayOfWeek.value - 1) { null } +
                    (1..month.lengthOfMonth()).map { month.atDay(it) }
                dates.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { date ->
                            if (date == null) {
                                Spacer(Modifier.weight(1f).height(38.dp))
                            } else {
                                val value = totalsByDate[date.toString()] ?: 0
                                val ratio = if (habit.goalEnabled) HabitProgress.progressRatio(value, habit.target)
                                    else if (value > 0) 1f else 0f
                                val selected = date == selectedDate
                                val dayColor = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    value <= 0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    ratio >= 1f -> Color(habit.tintColor)
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                }
                                val labelColor = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    ratio >= 1f -> Color(habit.accentColor)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    onClick = { selectedDateText = date.toString() },
                                    enabled = !date.isAfter(today),
                                    color = dayColor,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (date.isAfter(today))
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                            else labelColor)
                                    }
                                }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f).height(38.dp)) }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }

        Spacer(Modifier.height(DaymarkSpacing.section))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                    style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(formatHabitValue(currentTotal, habit), style = MaterialTheme.typography.headlineSmall)
                        Text(
                            when {
                                habit.goalEnabled && HabitProgress.isComplete(currentTotal, habit.target) -> "Goal completed"
                                !habit.goalEnabled && currentTotal > 0 -> "Time logged · no target"
                                currentTotal > 0 -> "Partially complete"
                                else -> "No entry recorded"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { showEditEntry = true },
                        enabled = !selectedDate.isAfter(today)
                    ) { Text(if (currentTotal > 0) "Edit entry" else "Add entry") }
                }
            }
        }
        if (habit.trackingMode == dev.neozil.daymark.core.TrackingMode.SESSION) {
            Spacer(Modifier.height(DaymarkSpacing.sectionLarge))
            Text("Timed session history", style = MaterialTheme.typography.titleLarge)
            Text(
                "Recorded start and stop times, with elapsed duration for each session.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (timedSessions.isEmpty()) {
                    Text("Your sessions will appear here after you start and save a timer.",
                        Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    timedSessions.take(12).forEachIndexed { index, session ->
                        val zone = ZoneId.systemDefault()
                        val start = Instant.ofEpochMilli(session.startAt).atZone(zone)
                        val end = session.endAt?.let { Instant.ofEpochMilli(it).atZone(zone) }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    start.toLocalDate().format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    if (end == null) "In progress"
                                    else formatSessionDuration(session.durationMillis(currentTimeMillis)),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (end == null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                start.format(DateTimeFormatter.ofPattern("h:mm a")) + " – " +
                                    (end?.format(DateTimeFormatter.ofPattern("h:mm a")) ?: "Now"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (index != timedSessions.take(12).lastIndex) {
                            androidx.compose.material3.HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }

    if (showEditEntry) {
        EditDayEntryDialog(
            habit = habit,
            date = selectedDate,
            currentTotal = currentTotal,
            onDismiss = { showEditEntry = false },
            onSave = { amount ->
                showEditEntry = false
                onSetEntry(habit.id, selectedDateText, amount)
            }
        )
    }
}

@Composable
private fun DetailMetric(label: String, value: String, suffix: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.padding(11.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(3.dp))
                Text(suffix, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

@Composable
private fun EditDayEntryDialog(
    habit: HabitRecord,
    date: LocalDate,
    currentTotal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var amountText by rememberSaveable(habit.id, date.toString()) {
        mutableStateOf(currentTotal.toString())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (currentTotal > 0) "Edit saved entry" else "Add past entry") },
        text = {
            if (habit.kind == HabitKind.CHECK) {
                Text("Mark this day as completed or clear its check-in.")
            } else {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(9) },
                    singleLine = true,
                    label = { Text("Amount (" + habit.unit + ")") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            if (habit.kind == HabitKind.CHECK) {
                TextButton(onClick = { onSave(if (currentTotal > 0) 0 else 1) }) {
                    Text(if (currentTotal > 0) "Clear check-in" else "Mark completed")
                }
            } else {
                TextButton(
                    onClick = { onSave(amountText.toIntOrNull()?.coerceAtLeast(0) ?: 0) },
                    enabled = amountText.toIntOrNull() != null
                ) { Text("Save entry") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun formatSessionDuration(durationMillis: Long): String {
    val minutes = durationMillis.coerceAtLeast(0L) / 60_000L
    val hours = minutes / 60L
    val remainder = minutes % 60L
    return if (hours > 0L) "${hours}h ${remainder}m" else "${remainder}m"
}

private fun formatHabitValue(value: Int, habit: HabitRecord): String = when (habit.kind) {
    HabitKind.CHECK -> if (value > 0) "Done" else "Not done"
    HabitKind.COUNT -> value.toString() + " " + habit.unit
    HabitKind.AMOUNT -> {
        if (habit.unit == "ml" && value >= 1000) {
            java.lang.String.format(java.util.Locale.US, "%.2f", value / 1000f)
                .trimEnd('0').trimEnd('.') + " L"
        } else value.toString() + " " + habit.unit
    }
}

private fun habitGoal(habit: HabitRecord): String = when {
    habit.kind == HabitKind.CHECK -> "Daily check-in"
    habit.kind == HabitKind.AMOUNT && habit.unit == "ml" && habit.target >= 1000 ->
        java.lang.String.format(java.util.Locale.US, "%.2f", habit.target / 1000f)
            .trimEnd('0').trimEnd('.') + " L"
    else -> habit.target.toString() + " " + habit.unit
}
