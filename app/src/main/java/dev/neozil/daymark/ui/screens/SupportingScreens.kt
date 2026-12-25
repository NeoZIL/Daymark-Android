package dev.neozil.daymark.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.core.HabitDaySummary
import dev.neozil.daymark.core.HabitKind
import dev.neozil.daymark.core.HabitProgress
import dev.neozil.daymark.core.HabitRecord
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HabitsScreen(
    habits: List<HabitRecord>,
    archivedHabits: List<HabitRecord>,
    onEdit: (HabitRecord) -> Unit,
    onArchive: (HabitRecord) -> Unit,
    onRestore: (HabitRecord) -> Unit,
    onDelete: (HabitRecord) -> Unit,
    onOpenHabit: (HabitRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var showArchived by rememberSaveable { mutableStateOf(false) }
    val visibleHabits = if (showArchived) archivedHabits else habits

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("Your habits", style = MaterialTheme.typography.headlineLarge)
        Text(
            if (showArchived) "Restorable habits, with their history intact"
            else "Shape your routines. Change them whenever life changes.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !showArchived, onClick = { showArchived = false },
                label = { Text("Active (" + habits.size + ")") })
            FilterChip(selected = showArchived, onClick = { showArchived = true },
                label = { Text("Archived (" + archivedHabits.size + ")") })
        }
        Spacer(Modifier.height(12.dp))
        if (visibleHabits.isEmpty()) {
            EmptyState(
                if (showArchived) "Nothing archived" else "Your habit library is empty",
                if (showArchived) "Archived habits appear here. You can restore them without losing their history."
                else "Create a habit to see it here. Choose a check-in, count, or measurable amount goal."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(visibleHabits, key = { it.id }) { habit ->
                    HabitLibraryRow(
                        habit = habit,
                        archived = showArchived,
                        onEdit = { onEdit(habit) },
                        onArchive = { onArchive(habit) },
                        onRestore = { onRestore(habit) },
                        onDelete = { onDelete(habit) },
                        onOpen = { onOpenHabit(habit) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitLibraryRow(
    habit: HabitRecord,
    archived: Boolean,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = Color(habit.tintColor), shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(habitIcon(habit.iconKey), contentDescription = null,
                        tint = Color(habit.accentColor), modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
                Text(habit.title, style = MaterialTheme.typography.titleMedium)
                Text(habit.category + "  ·  " + habitGoal(habit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (archived) {
                    Text("Archived · history preserved", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary)
                }
            }
            androidx.compose.material3.IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Actions for " + habit.title)
            }
            androidx.compose.material3.DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (!archived) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Edit habit") },
                        onClick = { menuExpanded = false; onEdit() }
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Archive") },
                        onClick = { menuExpanded = false; onArchive() }
                    )
                } else {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Restore") },
                        onClick = { menuExpanded = false; onRestore() }
                    )
                }
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Delete permanently", color = MaterialTheme.colorScheme.error) },
                    onClick = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}

@Composable
fun CalendarScreen(
    habits: List<HabitRecord>,
    history: List<HabitDaySummary>,
    modifier: Modifier = Modifier
) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val summaries = remember(history) { history.associateBy { it.date } }
    val selectedSummary = summaries[selectedDate.toString()]

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("Your history", style = MaterialTheme.typography.headlineLarge)
        Text("Every logged step, saved by date", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.minusMonths(1); selectedDate = month.atDay(1) }) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { month = month.plusMonths(1); selectedDate = month.atDay(1) }) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month")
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
                Spacer(Modifier.height(7.dp))
                val cells: List<LocalDate?> = List(month.atDay(1).dayOfWeek.value - 1) { null } +
                    (1..month.lengthOfMonth()).map { month.atDay(it) }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { date ->
                            if (date == null) {
                                Spacer(Modifier.weight(1f).height(40.dp))
                            } else {
                                val summary = summaries[date.toString()]
                                val count = summary?.completedHabits(habits) ?: 0
                                val hasActivity = summary?.habitTotals?.values?.any { it > 0 } == true
                                val ratio = if (habits.isEmpty()) 0f else count.toFloat() / habits.size
                                val isSelected = date == selectedDate
                                val cellColor = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    !hasActivity -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    ratio >= 1f -> MaterialTheme.colorScheme.tertiaryContainer
                                    ratio >= 0.5f -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                }
                                Surface(
                                    onClick = { selectedDate = date },
                                    color = cellColor,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f).height(40.dp)) }
                    }
                    Spacer(Modifier.height(5.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(MaterialTheme.colorScheme.surfaceContainerHighest, "No entries")
                    LegendDot(MaterialTheme.colorScheme.primaryContainer, "Started")
                    LegendDot(MaterialTheme.colorScheme.secondaryContainer, "Halfway")
                    LegendDot(MaterialTheme.colorScheme.tertiaryContainer, "All goals")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
            style = MaterialTheme.typography.titleLarge)
        Text("Daily activity", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        if (habits.isEmpty()) {
            EmptyState("Nothing to show yet", "Add habits and log progress to build your calendar.")
        } else {
            val totals = selectedSummary?.habitTotals.orEmpty()
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(habits, key = { it.id }) { habit ->
                    val value = totals[habit.id] ?: 0
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(habit.title, modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall)
                                Text(progressLabel(value, habit), style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { HabitProgress.progressRatio(value, habit.target) },
                                modifier = Modifier.fillMaxWidth().height(5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InsightsScreen(
    habits: List<HabitRecord>,
    history: List<HabitDaySummary>,
    todayTotals: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val byDate = history.associateBy { it.date }.toMutableMap()
    byDate[today.toString()] = HabitDaySummary(today.toString(), todayTotals)
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val scores = week.map { date ->
        val summary = byDate[date.toString()]
        if (summary == null || habits.isEmpty()) 0f else summary.completionRatio(habits)
    }
    val trackedDays = history.count { it.habitTotals.values.any { value -> value > 0 } }
    val average = if (scores.isEmpty()) 0 else (scores.average() * 100).toInt()

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("Your progress", style = MaterialTheme.typography.headlineLarge)
        Text("A real picture of your consistency", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("Today", HabitProgress.completedCount(todayTotals, habits).toString(),
                "goals reached", Modifier.weight(1f))
            MetricCard("7-day pace", "$average%", "average completion", Modifier.weight(1f))
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("Active days", trackedDays.toString(), "days with entries", Modifier.weight(1f))
            val best = habits.maxOfOrNull { HabitProgress.longestStreak(it.id, it.target, history) } ?: 0
            MetricCard("Best streak", best.toString(), "days in a row", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Last 7 days", style = MaterialTheme.typography.titleLarge)
                Text("Based on your saved daily entries", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(17.dp))
                Row(Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom) {
                    week.forEachIndexed { index, date ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom) {
                            val score = scores[index]
                            Box(
                                Modifier.fillMaxWidth().height((score * 88f + 3f).dp)
                                    .background(if (date == today) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(date.dayOfWeek.name.take(1), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Habit streaks", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(7.dp))
        if (habits.isEmpty()) {
            EmptyState("Your achievements start here", "As you log habits, you'll see your real streaks and activity.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(habits, key = { it.id }) { habit ->
                    val streak = HabitProgress.currentStreak(habit.id, habit.target, history, today)
                    val best = HabitProgress.longestStreak(habit.id, habit.target, history)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(habit.title, style = MaterialTheme.typography.titleSmall)
                                Text("Best: $best days", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("$streak day streak", style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.height(5.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
        }
    }
}

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Dark appearance", style = MaterialTheme.typography.titleMedium)
                        Text("Use a darker surface palette", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = darkTheme, onCheckedChange = onDarkThemeChange)
                }
                HorizontalDivider(Modifier.padding(vertical = 14.dp))
                Text("Offline by design", style = MaterialTheme.typography.titleMedium)
                Text("Habits and progress are stored on this device.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Daymark · 0.2.0", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyState(title: String, message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(color = color, shape = CircleShape, modifier = Modifier.size(9.dp)) {}
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun habitIcon(key: String): ImageVector = when (key) {
    "water" -> Icons.Outlined.WaterDrop
    "read" -> Icons.Outlined.MenuBook
    "move" -> Icons.Outlined.DirectionsWalk
    "mind" -> Icons.Outlined.SelfImprovement
    else -> Icons.Outlined.CheckCircle
}

private fun habitGoal(habit: HabitRecord): String = when (habit.kind) {
    HabitKind.CHECK -> "Daily check-in"
    HabitKind.AMOUNT -> if (habit.unit == "ml" && habit.target >= 1000)
        (habit.target / 1000).toString() + " L daily" else habit.target.toString() + " " + habit.unit + " daily"
    HabitKind.COUNT -> habit.target.toString() + " " + habit.unit + " daily"
}

private fun progressLabel(value: Int, habit: HabitRecord): String = when {
    habit.kind == HabitKind.CHECK -> if (value > 0) "Done" else "Not done"
    habit.kind == HabitKind.AMOUNT && habit.unit == "ml" ->
        (if (value >= 1000) (value / 1000f).let { "%.1f".format(it).trimEnd('0').trimEnd('.') } + " L" else value.toString() + " ml") + " / " + habitGoal(habit)
    else -> value.toString() + " / " + habit.target + " " + habit.unit
}
