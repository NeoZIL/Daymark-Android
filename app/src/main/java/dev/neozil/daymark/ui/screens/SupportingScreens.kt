package dev.neozil.daymark.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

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
@OptIn(ExperimentalFoundationApi::class)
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
            Column(Modifier.weight(1f).combinedClickable(onClick = onOpen, onLongClick = onEdit)) {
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
    sleepSessions: List<SleepSession> = emptyList(),
    modifier: Modifier = Modifier
) {
    var selectedDays by rememberSaveable { mutableStateOf(7) }
    val today = LocalDate.now()
    val allHistory = remember(history, todayTotals, today) {
        history.filterNot { it.date == today.toString() } +
            HabitDaySummary(today.toString(), todayTotals)
    }
    val allHistoryByDate = allHistory.associateBy { it.date }

    fun eligibleHabitsOn(date: LocalDate): List<HabitRecord> = habits.filter { habit ->
        val created = runCatching { LocalDate.parse(habit.createdOn) }.getOrDefault(today)
        !created.isAfter(date)
    }

    fun summarize(dates: List<LocalDate>): Triple<Int, Int, Int> {
        var completedGoals = 0
        var possibleGoals = 0
        var activeDays = 0
        dates.forEach { date ->
            val eligible = eligibleHabitsOn(date)
            val totals = allHistoryByDate[date.toString()]?.habitTotals.orEmpty()
            val dayCompleted = eligible.count { (totals[it.id] ?: 0) >= it.target }
            completedGoals += dayCompleted
            possibleGoals += eligible.size
            if (eligible.any { (totals[it.id] ?: 0) > 0 }) activeDays++
        }
        return Triple(completedGoals, possibleGoals, activeDays)
    }

    val currentDates = (selectedDays - 1 downTo 0).map { today.minusDays(it.toLong()) }
    val previousDates = (selectedDays - 1 downTo 0).map {
        today.minusDays((selectedDays + it).toLong())
    }
    val currentSummary = summarize(currentDates)
    val previousSummary = summarize(previousDates)
    val completion = if (currentSummary.second == 0) 0
        else (currentSummary.first * 100f / currentSummary.second).roundToInt()
    val previousCompletion = if (previousSummary.second == 0) null
        else (previousSummary.first * 100f / previousSummary.second).roundToInt()
    val change = previousCompletion?.let { completion - it }
    val bestStreak = habits.maxOfOrNull {
        HabitProgress.longestStreak(it.id, it.target, history)
    } ?: 0
    val dateBuckets = run {
        val desiredBuckets = when {
            selectedDays <= 7 -> 7
            selectedDays <= 30 -> 10
            else -> 12
        }
        val bucketSize = kotlin.math.ceil(selectedDays.toDouble() / desiredBuckets).toInt()
        currentDates.chunked(bucketSize)
    }

    Column(
        modifier = modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text("Your progress", style = MaterialTheme.typography.headlineLarge)
        Text(
            "See patterns, not just numbers.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(7, 30, 90, 365).forEach { range ->
                FilterChip(
                    selected = selectedDays == range,
                    onClick = { selectedDays = range },
                    label = { Text(if (range == 365) "1 year" else "$range days") }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard(
                "Goal completion",
                "$completion%",
                when {
                    change == null -> "No previous-period comparison"
                    change > 0 -> "↑ $change pp vs previous period"
                    change < 0 -> "↓ ${-change} pp vs previous period"
                    else -> "Same as previous period"
                },
                Modifier.weight(1f)
            )
            MetricCard(
                "Active days",
                "${currentSummary.third}/$selectedDays",
                "Days with saved activity",
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard(
                "Best streak",
                "$bestStreak days",
                "Across active habits",
                Modifier.weight(1f)
            )
            MetricCard(
                "Goals reached",
                currentSummary.first.toString(),
                "Completed goal-days",
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(18.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Consistency trend", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (selectedDays <= 7) "Each bar represents one day"
                    else "Grouped daily completion across the selected period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(17.dp))
                if (currentSummary.second == 0) {
                    Box(Modifier.fillMaxWidth().height(112.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No goal data for this period yet. Add a habit and log progress to start your trend.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().height(132.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        dateBuckets.forEach { dates ->
                            val bucket = summarize(dates)
                            val ratio = if (bucket.second == 0) 0f
                                else bucket.first.toFloat() / bucket.second
                            val start = dates.first()
                            Column(
                                Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    if (bucket.second == 0) "—" else "${(ratio * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    Modifier.fillMaxWidth().height(88.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    val animatedHeight by androidx.compose.animation.core.animateFloatAsState(
                                        targetValue = ratio.coerceIn(0f, 1f),
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.78f, stiffness = 260f
                                        ),
                                        label = "consistency-bar"
                                    )
                                    Box(
                                        Modifier.fillMaxWidth(0.62f)
                                            .height((animatedHeight * 82f + 3f).dp)
                                            .background(
                                                if (dates.last() == today) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.shapes.small
                                            )
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    if (selectedDays <= 7) start.dayOfWeek.name.take(1)
                                    else start.format(DateTimeFormatter.ofPattern("d MMM")),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Habit trends", style = MaterialTheme.typography.titleLarge)
        Text(
            "Completion, average progress and streaks from saved entries.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (habits.isEmpty()) {
            EmptyState(
                "Your habit trends start here",
                "Create a habit and log progress. Daymark will calculate its completion rate and streaks."
            )
        } else {
            habits.forEach { habit ->
                val eligibleDates = currentDates.filter { date ->
                    val created = runCatching { LocalDate.parse(habit.createdOn) }.getOrDefault(today)
                    !created.isAfter(date)
                }
                val completedDays = eligibleDates.count { date ->
                    (allHistoryByDate[date.toString()]?.habitTotals?.get(habit.id) ?: 0) >= habit.target
                }
                val rate = if (eligibleDates.isEmpty()) 0
                    else (completedDays * 100f / eligibleDates.size).roundToInt()
                val recordedValues = eligibleDates.mapNotNull { date ->
                    allHistoryByDate[date.toString()]?.habitTotals?.get(habit.id)?.takeIf { it > 0 }
                }
                val averageAmount = if (recordedValues.isEmpty()) null
                    else recordedValues.average().roundToInt()
                val currentStreak = HabitProgress.currentStreak(
                    habit.id, habit.target, allHistory, today
                )
                val streakBest = HabitProgress.longestStreak(habit.id, habit.target, history)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(habit.title, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold)
                                Text(habit.category, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("$rate%", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, color = Color(habit.accentColor))
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { rate / 100f },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = Color(habit.accentColor)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (eligibleDates.isEmpty()) "No eligible days yet"
                                else "$completedDays/${eligibleDates.size} goals completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.weight(1f))
                            Text("Now $currentStreak · Best $streakBest",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (habit.kind != HabitKind.CHECK) {
                            Text(
                                averageAmount?.let {
                                    "Average on active days: $it ${habit.unit}"
                                } ?: "No amount logged in this period",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Sleep rhythm", style = MaterialTheme.typography.titleLarge)
        Text(
            "Completed night sessions and daytime rests in this period.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        val nights = sleepSessions.filter {
            it.kind == SleepKind.NIGHT_SLEEP && it.endAt != null &&
                !SleepTracking.sessionDate(it).isBefore(currentDates.first()) &&
                !SleepTracking.sessionDate(it).isAfter(today)
        }
        val naps = sleepSessions.filter {
            it.kind == SleepKind.NAP && it.endAt != null &&
                !SleepTracking.sessionDate(it).isBefore(currentDates.first()) &&
                !SleepTracking.sessionDate(it).isAfter(today)
        }
        val averageNight = if (nights.isEmpty()) null
            else nights.map { SleepTracking.durationMinutes(it) }.average().roundToInt().toLong()
        val totalNapMinutes = naps.sumOf { SleepTracking.durationMinutes(it) }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Average night", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(averageNight?.let { formatInsightsDuration(it) } ?: "—",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${nights.size} completed nights", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Nap time", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInsightsDuration(totalNapMinutes), style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text("${naps.size} completed rests", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (nights.isEmpty() && naps.isEmpty()) {
                    Text("No sleep data saved for this period yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

private fun formatInsightsDuration(minutes: Long): String {
    val safe = minutes.coerceAtLeast(0L)
    val hours = safe / 60L
    val remainder = safe % 60L
    return if (hours == 0L) "${remainder}m" else "${hours}h ${remainder}m"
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

fun habitIcon(key: String): ImageVector = when (key) {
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
