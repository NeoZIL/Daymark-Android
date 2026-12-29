package dev.neozil.daymark.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shower
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import dev.neozil.daymark.core.HabitDaySummary
import dev.neozil.daymark.core.DailyGoalProgress
import dev.neozil.daymark.core.HabitKind
import dev.neozil.daymark.core.HabitProgress
import dev.neozil.daymark.core.HabitRecord
import dev.neozil.daymark.data.room.ManagedRecordModule
import dev.neozil.daymark.core.MeasurementFrequency
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking
import dev.neozil.daymark.core.TrackingMode
import dev.neozil.daymark.ui.theme.DaymarkSpacing
import dev.neozil.daymark.ui.theme.DaymarkPalettes
import dev.neozil.daymark.ui.theme.ThemeAppearance
import dev.neozil.daymark.ui.theme.ThemeMode
import dev.neozil.daymark.ui.theme.ThemeGradientDirection
import dev.neozil.daymark.ui.theme.LocalDaymarkGradients
import dev.neozil.daymark.data.WellnessEntry
import dev.neozil.daymark.data.room.ManagedRecordItem
import dev.neozil.daymark.data.room.ManagedRecordEdit
import dev.neozil.daymark.data.BackupExportSummary
import dev.neozil.daymark.data.BackupRestorePreview
import dev.neozil.daymark.data.BackupRestoreSummary
import dev.neozil.daymark.data.room.LegacyImportSummary
import kotlinx.coroutines.launch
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

    Column(modifier = modifier.fillMaxSize().padding(horizontal = DaymarkSpacing.pageHorizontal)) {
        Spacer(Modifier.height(DaymarkSpacing.pageTop))
        Text("Your habits", style = MaterialTheme.typography.headlineLarge)
        Text(
            if (showArchived) "Restorable habits, with their history intact"
            else "Shape your routines. Change them whenever life changes.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(DaymarkSpacing.section))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !showArchived, onClick = { showArchived = false },
                label = { Text("Active (" + habits.size + ")") })
            FilterChip(selected = showArchived, onClick = { showArchived = true },
                label = { Text("Archived (" + archivedHabits.size + ")") })
        }
        Spacer(Modifier.height(DaymarkSpacing.grid))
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

@OptIn(ExperimentalFoundationApi::class)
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
            Modifier.fillMaxWidth()
                .combinedClickable(onClick = onOpen, onLongClick = if (archived) null else onEdit)
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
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
            Column(Modifier.weight(1f)) {
                Text(habit.title, style = MaterialTheme.typography.titleMedium)
                Text(habit.category + "  ·  " + habitGoal(habit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!archived) {
                    Text("Hold to edit", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f))
                }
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
    activityRecords: List<ActivityCentreItem> = emptyList(),
    managedRecords: List<ManagedRecordItem> = emptyList(),
    onOpenHabit: (HabitRecord) -> Unit = {},
    onSetRecordIncluded: (ManagedRecordItem, Boolean) -> Unit = { _, _ -> },
    onEditRecord: (ManagedRecordItem, ManagedRecordEdit) -> Unit = { _, _ -> },
    onDeleteRecord: (ManagedRecordItem) -> Unit = {},
    onBulkSetRecordsIncluded: (List<ManagedRecordItem>, Boolean) -> Unit = { _, _ -> },
    onBulkDeleteRecords: (List<ManagedRecordItem>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showActivityCentre by rememberSaveable { mutableStateOf(false) }
    var showRecordManager by rememberSaveable { mutableStateOf(false) }
    var recordManagerModuleName by rememberSaveable { mutableStateOf(ManagedRecordModule.ALL.name) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val summaries = remember(history) { history.associateBy { it.date } }
    val selectedSummary = summaries[selectedDate.toString()]

    if (showRecordManager) {
        RecordManagerScreen(
            title = "Records",
            historyHeader = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Spacer(Modifier.height(DaymarkSpacing.pageTop))
                    Text("Your history", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Your saved activity and progress",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            modifier = Modifier.weight(1f).testTag("history-tab-calendar"),
                            selected = false,
                            onClick = { showActivityCentre = false; showRecordManager = false },
                            label = { Text("Calendar", maxLines = 1) }
                        )
                        FilterChip(
                            modifier = Modifier.weight(1f).testTag("history-tab-activity"),
                            selected = false,
                            onClick = { showActivityCentre = true; showRecordManager = false },
                            label = { Text("Activity", maxLines = 1) }
                        )
                        FilterChip(
                            modifier = Modifier.weight(1f).testTag("history-tab-records"),
                            selected = true,
                            onClick = { },
                            label = { Text("Records", maxLines = 1) }
                        )
                    }
                }
            },
            records = managedRecords,
            initialModule = ManagedRecordModule.entries.firstOrNull {
                it.name == recordManagerModuleName
            } ?: ManagedRecordModule.ALL,
            onSetIncluded = onSetRecordIncluded,
            onEdit = onEditRecord,
            onDelete = onDeleteRecord,
            onBulkSetIncluded = onBulkSetRecordsIncluded,
            onBulkDelete = onBulkDeleteRecords,
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = DaymarkSpacing.pageHorizontal)) {
        Spacer(Modifier.height(DaymarkSpacing.pageTop))
        Text("Your history", style = MaterialTheme.typography.headlineLarge)
        Text(
            if (showActivityCentre) "All your activity, in one place" else "Your tracking history, by date",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(DaymarkSpacing.section))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                modifier = Modifier.weight(1f),
                selected = !showActivityCentre && !showRecordManager,
                onClick = { showActivityCentre = false; showRecordManager = false },
                label = { Text("Calendar", maxLines = 1) }
            )
            FilterChip(
                modifier = Modifier.weight(1f),
                selected = showActivityCentre,
                onClick = { showActivityCentre = true; showRecordManager = false },
                label = { Text("Activity", maxLines = 1) }
            )
            FilterChip(
                modifier = Modifier.weight(1f),
                selected = showRecordManager,
                onClick = {
                    recordManagerModuleName = ManagedRecordModule.ALL.name
                    showRecordManager = true
                    showActivityCentre = false
                },
                label = { Text("Records", maxLines = 1) }
            )
        }
        Spacer(Modifier.height(6.dp))
        if (showActivityCentre) {
            ActivityCentreScreen(
                records = activityRecords,
                managedRecords = managedRecords,
                onBulkSetIncluded = onBulkSetRecordsIncluded,
                onBulkDelete = onBulkDeleteRecords,
                onManageRecords = { module ->
                    recordManagerModuleName = module.name
                    showActivityCentre = false
                    showRecordManager = true
                },
                modifier = Modifier.weight(1f)
            )
        } else {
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
                                Spacer(Modifier.weight(1f).height(44.dp))
                            } else {
                                val summary = summaries[date.toString()]
                                val totals = summary?.habitTotals.orEmpty()
                                val dayStatus = DailyGoalProgress.evaluate(habits, totals, date)
                                val count = dayStatus.completedCount
                                val hasActivity = totals.values.any { it > 0 }
                                val ratio = dayStatus.percent / 100f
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
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                        if (dayStatus.eligibleCount > 0) {
                                            Text(dayStatus.percent.toString() + "%", style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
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
        val selectedStatus = DailyGoalProgress.evaluate(habits, selectedSummary?.habitTotals.orEmpty(), selectedDate)
        Text("Daily activity · " + selectedStatus.completedCount + "/" + selectedStatus.eligibleCount +
            " goals · " + selectedStatus.percent + "%",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                progress = { if (habit.goalEnabled) HabitProgress.progressRatio(value, habit.target) else 0f },
                                modifier = Modifier.fillMaxWidth().height(5.dp)
                            )
                        }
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
    calorieEntries: List<WellnessEntry> = emptyList(),
    weightEntries: List<WellnessEntry> = emptyList(),
    calorieGoalKcal: Int = 0,
    weightRangeDays: Int = 30,
    onCalorieGoalChange: (Int) -> Unit = {},
    onWeightRangeChange: (Int) -> Unit = {},
    onAddCalories: (Double, String) -> Unit = { _, _ -> },
    onAddWeight: (Double, String) -> Unit = { _, _ -> },
    sleepSessions: List<SleepSession> = emptyList(),
    showCalories: Boolean = true,
    showWeight: Boolean = true,
    onShowCaloriesChange: (Boolean) -> Unit = {},
    onShowWeightChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showInsightsSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showCaloriesDialog by rememberSaveable { mutableStateOf(false) }
    var showWeightDialog by rememberSaveable { mutableStateOf(false) }
    var showCalorieGoalDialog by rememberSaveable { mutableStateOf(false) }
    var calorieGoalText by rememberSaveable { mutableStateOf(calorieGoalKcal.toString()) }
    var wellnessValue by rememberSaveable { mutableStateOf("") }
    var wellnessNote by rememberSaveable { mutableStateOf("") }
    var weightUnit by rememberSaveable { mutableStateOf("kg") }
    var calorieGoalTextSetting by rememberSaveable { mutableStateOf(calorieGoalKcal.toString()) }
    val today = LocalDate.now()
    var periodDays by rememberSaveable { mutableStateOf(7) }
    val byDate = history.associateBy { it.date }.toMutableMap()
    byDate[today.toString()] = HabitDaySummary(today.toString(), todayTotals)
    val dates = (periodDays - 1 downTo 0).map { today.minusDays(it.toLong()) }
    val previousDates = (periodDays * 2 - 1 downTo periodDays).map { today.minusDays(it.toLong()) }
    fun averageFor(days: List<LocalDate>): Int? {
        val scores = days.mapNotNull { date ->
            if (DailyGoalProgress.eligible(habits, date).isEmpty()) null
            else DailyGoalProgress.evaluate(habits, byDate[date.toString()]?.habitTotals.orEmpty(), date).percent
        }
        return if (scores.isEmpty()) null else scores.average().toInt()
    }
    val average = averageFor(dates)
    val previousAverage = averageFor(previousDates)
    val trackedDays = dates.count { date -> byDate[date.toString()]?.habitTotals?.values?.any { it > 0 } == true }
    val completedGoalDays = dates.sumOf { date ->
        DailyGoalProgress.evaluate(habits, byDate[date.toString()]?.habitTotals.orEmpty(), date).completedCount
    }
    val todayStatus = DailyGoalProgress.evaluate(habits, todayTotals, today)
    val best = habits.maxOfOrNull { HabitProgress.longestStreak(it, history) } ?: 0
    val change = if (average != null && previousAverage != null) average - previousAverage else null
    val chartValues = if (periodDays == 7) dates.map { date ->
        if (DailyGoalProgress.eligible(habits, date).isEmpty()) null
        else DailyGoalProgress.evaluate(habits, byDate[date.toString()]?.habitTotals.orEmpty(), date).percent
    } else (0..6).map { bucket ->
        val bucketDates = dates.drop(bucket * 4).take(if (bucket == 6) 6 else 4)
        val values = bucketDates.mapNotNull { date ->
            if (DailyGoalProgress.eligible(habits, date).isEmpty()) null
            else DailyGoalProgress.evaluate(habits, byDate[date.toString()]?.habitTotals.orEmpty(), date).percent
        }
        if (values.isEmpty()) null else values.average().toInt()
    }

    val nightSessionsInPeriod = sleepSessions.filter { session ->
        session.kind == SleepKind.NIGHT_SLEEP && session.endAt != null &&
            SleepTracking.sessionDate(session) in dates
    }
    val napSessionsInPeriod = sleepSessions.filter { session ->
        session.kind == SleepKind.NAP && session.endAt != null &&
            SleepTracking.sessionDate(session) in dates
    }
    val averageNightDuration = nightSessionsInPeriod.takeIf { it.isNotEmpty() }
        ?.map { SleepTracking.durationMinutes(it) }?.average()?.toLong()
    val totalNapDuration = napSessionsInPeriod.sumOf { SleepTracking.durationMinutes(it) }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = DaymarkSpacing.pageHorizontal)) {
        Spacer(Modifier.height(DaymarkSpacing.pageTop))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your progress", style = MaterialTheme.typography.headlineLarge)
                Text("See patterns, not just numbers.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { showInsightsSettingsDialog = true }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Insights settings")
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.grid))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = periodDays == 7, onClick = { periodDays = 7 }, label = { Text("7 days") })
            FilterChip(selected = periodDays == 30, onClick = { periodDays = 30 }, label = { Text("30 days") })
        }
        Spacer(Modifier.height(DaymarkSpacing.grid))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard(
                "Goal completion",
                average?.let { it.toString() + "%" } ?: "—",
                change?.let { delta ->
                    (if (delta > 0) "↑ " else if (delta < 0) "↓ " else "") +
                        kotlin.math.abs(delta) + " pp vs previous " + periodDays + " days"
                } ?: "No previous-period baseline",
                Modifier.weight(1f)
            )
            MetricCard(
                "Active days",
                trackedDays.toString() + "/" + periodDays,
                "days with saved activity",
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard(
                "Best streak",
                if (best == 0) "—" else best.toString() + " days",
                "scheduled days in a row",
                Modifier.weight(1f)
            )
            MetricCard(
                "Goals reached",
                completedGoalDays.toString(),
                "completed goal-days",
                Modifier.weight(1f)
            )
        }
        Text(
            "Today: " + if (todayStatus.eligibleCount == 0) "no goals scheduled"
                else "${todayStatus.completedCount}/${todayStatus.eligibleCount} goals reached",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(Modifier.height(DaymarkSpacing.section))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Consistency trend", style = MaterialTheme.typography.titleLarge)
                Text(if (periodDays == 7) "Each bar represents one day" else "Each bar averages a group of days",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(17.dp))
                if (chartValues.none { it != null }) {
                    Text("No goal data for this period yet. Add a scheduled goal and log some progress to start your trend.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 28.dp))
                } else {
                    Row(Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom) {
                        chartValues.forEachIndexed { index, score ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom) {
                                Box(
                                    Modifier.fillMaxWidth().height(((score ?: 0) * 0.88f + 3f).dp)
                                        .background(if (index == chartValues.lastIndex && periodDays == 7)
                                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.shapes.small)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(if (periodDays == 7) dates[index].dayOfWeek.name.take(1) else "W" + (index + 1),
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.section))
        Text("Habit trends", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(7.dp))
        if (habits.isEmpty()) {
            EmptyState("Your achievements start here", "As you log habits, you'll see their completion rates and schedule-aware streaks.")
        } else {
            habits.forEach { habit ->
                val createdOn = runCatching { LocalDate.parse(habit.createdOn) }.getOrNull()
                val expectedDates = dates.filter { date ->
                    (createdOn == null || !date.isBefore(createdOn)) &&
                        date.dayOfWeek.value in habit.scheduleDays
                }
                val values = expectedDates.map { date ->
                    byDate[date.toString()]?.habitTotals?.get(habit.id) ?: 0
                }
                val loggedDays = values.count { it > 0 }
                val reachedDays = if (habit.goalEnabled) {
                    values.count { HabitProgress.isComplete(it, habit.target) }
                } else loggedDays
                val completionRate = if (expectedDates.isEmpty()) 0
                    else (reachedDays * 100f / expectedDates.size).toInt()
                val averageOnActiveDays = values.filter { it > 0 }.takeIf { it.isNotEmpty() }
                    ?.average()?.let { kotlin.math.round(it).toInt() }
                val streak = HabitProgress.currentStreak(habit, history, today)
                val longest = HabitProgress.longestStreak(habit, history)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(habit.title, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold)
                                Text(habit.category, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                if (expectedDates.isEmpty()) "—" else "$completionRate%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(habit.accentColor)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completionRate / 100f },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = Color(habit.accentColor)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                when {
                                    expectedDates.isEmpty() -> "No scheduled days in this period"
                                    habit.goalEnabled -> "$reachedDays/${expectedDates.size} scheduled goals"
                                    else -> "$loggedDays/${expectedDates.size} active days"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.weight(1f))
                            Text("Current $streak · Best $longest",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        if (habit.kind != HabitKind.CHECK || habit.trackingMode == TrackingMode.SESSION) {
                            Text(
                                averageOnActiveDays?.let { "Average on active days: $it ${habit.unit}" }
                                    ?: "No amount logged in this period",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.section))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sleep & rest", style = MaterialTheme.typography.titleLarge)
                Text("Completed sessions in the selected $periodDays-day period.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Average night", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(averageNightDuration?.let { durationLabelForInsights(it) } ?: "—",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${nightSessionsInPeriod.size} sessions",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Nap time", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(durationLabelForInsights(totalNapDuration),
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${napSessionsInPeriod.size} sessions",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (nightSessionsInPeriod.isEmpty() && napSessionsInPeriod.isEmpty()) {
                    Text("No sleep records saved for this period yet.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.section))
        val todayCalories = calorieEntries.filter { it.date == today.toString() }.sumOf { it.value }
        val sevenDayCalories = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            date to calorieEntries.filter { it.date == date.toString() }.sumOf { it.value }
        }
        val calorieRecent = calorieEntries.take(6)
        val latestWeight = weightEntries.firstOrNull()
        val weightDateStart = today.minusDays((weightRangeDays - 1).toLong())
        val weightInRange = weightEntries.filter { entry ->
            runCatching {
                val date = LocalDate.parse(entry.date)
                !date.isBefore(weightDateStart) && !date.isAfter(today)
            }.getOrDefault(false)
        }.sortedByDescending { it.date }
        val weightUnit = latestWeight?.unit ?: "kg"
        fun weightInDisplayUnit(entry: WellnessEntry): Double = when {
            entry.unit == weightUnit -> entry.value
            entry.unit == "lb" && weightUnit == "kg" -> entry.value * 0.45359237
            entry.unit == "kg" && weightUnit == "lb" -> entry.value * 2.20462262
            else -> entry.value
        }
        fun formatWeight(value: Double): String =
            "%.1f %s".format(java.util.Locale.US, value, weightUnit)
        fun formatDate(date: String): String =
            runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE, d MMM")) }
                .getOrDefault(date)

        if (showCalories) {
            val calorieMaximum = maxOf(
                calorieGoalKcal.toDouble(),
                sevenDayCalories.maxOfOrNull { it.second } ?: 0.0,
                1.0
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Fastfood, null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Calories", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("Daily food intake", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { wellnessValue = ""; wellnessNote = ""; showCaloriesDialog = true }) {
                            Text("Add entry")
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text("Today · " + today.format(DateTimeFormatter.ofPattern("d MMM")),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (todayCalories == 0.0) "—" else "%,d".format(java.util.Locale.US, todayCalories.toInt()) + " kcal",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (calorieGoalKcal > 0) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Daily target", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("%,d kcal".format(java.util.Locale.US, calorieGoalKcal),
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Text("No target set", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (calorieGoalKcal > 0) {
                        LinearProgressIndicator(
                            progress = { (todayCalories / calorieGoalKcal).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (todayCalories >= calorieGoalKcal) "Daily target reached"
                                else "%,d kcal remaining".format(java.util.Locale.US,
                                    (calorieGoalKcal - todayCalories).coerceAtLeast(0.0).toInt()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { calorieGoalText = calorieGoalKcal.toString(); showCalorieGoalDialog = true }) {
                                Text("Edit target")
                            }
                            TextButton(onClick = { onCalorieGoalChange(0) }) { Text("Disable") }
                        }
                    } else {
                        TextButton(onClick = { calorieGoalText = ""; showCalorieGoalDialog = true }) {
                            Text("Set daily target")
                        }
                    }

                    Text("Last 7 days", style = MaterialTheme.typography.titleSmall)
                    Row(
                        Modifier.fillMaxWidth().height(100.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        sevenDayCalories.forEach { (date, value) ->
                            Column(
                                Modifier.weight(1f).fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    if (value == 0.0) "—" else (value / 1000.0).let {
                                        if (it >= 1.0) "%.1fk".format(java.util.Locale.US, it)
                                        else value.toInt().toString()
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    Modifier.width(20.dp).height(56.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth()
                                            .height(if (value <= 0.0) 3.dp else (value / calorieMaximum * 56.0).toFloat().coerceIn(5f, 56f).dp)
                                            .background(
                                                if (date == today) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.shapes.small
                                            )
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    date.format(DateTimeFormatter.ofPattern("EEEEE")),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text("Recent entries", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (calorieRecent.isEmpty()) {
                        Text("Your dated food entries will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(
                            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.shapes.small).padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DATE", Modifier.weight(0.9f), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("MEAL / ENTRY", Modifier.weight(1.5f), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("KCAL", Modifier.weight(0.7f), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                        calorieRecent.forEach { entry ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(formatDate(entry.date), Modifier.weight(0.9f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(entry.note.ifBlank { "Food entry" }, Modifier.weight(1.5f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text("%,d".format(java.util.Locale.US, entry.value.toInt()),
                                    Modifier.weight(0.7f), style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(DaymarkSpacing.grid))
        }

        if (showWeight) {
            val chronologicalWeight = weightInRange.asReversed()
            val weightValues = chronologicalWeight.map(::weightInDisplayUnit)
            val minWeight = weightValues.minOrNull() ?: 0.0
            val maxWeight = weightValues.maxOrNull() ?: 0.0
            val weightSpread = (maxWeight - minWeight).coerceAtLeast(0.25)
            val previousWeight = weightEntries.drop(1).firstOrNull()
            val latestChange = if (latestWeight != null && previousWeight != null) {
                weightInDisplayUnit(latestWeight) - weightInDisplayUnit(previousWeight)
            } else null
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.MonitorWeight, null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Weight", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("Dated body measurements", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { wellnessValue = ""; showWeightDialog = true }) {
                            Text("Record")
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                latestWeight?.let { formatDate(it.date) } ?: "No measurement yet",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                latestWeight?.let { formatWeight(weightInDisplayUnit(it)) } ?: "—",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Since previous", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                latestChange?.let {
                                    val sign = if (it > 0.0001) "+" else if (it < -0.0001) "−" else ""
                                    sign + formatWeight(kotlin.math.abs(it))
                                } ?: "Baseline",
                                style = MaterialTheme.typography.titleMedium,
                                // Direction is factual, not a positive/negative judgement.
                                color = if (latestChange == null) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text("History range", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(7, 30, 90).forEach { days ->
                            FilterChip(
                                selected = weightRangeDays == days,
                                onClick = { onWeightRangeChange(days) },
                                label = { Text("$days days") }
                            )
                        }
                    }
                    Text(
                        "Showing measurements from " + weightDateStart.format(DateTimeFormatter.ofPattern("d MMM")) +
                            " to " + today.format(DateTimeFormatter.ofPattern("d MMM yyyy")) +
                            ". This changes the view only, not how often you record.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (weightValues.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Trend", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Text(
                                formatWeight(minWeight) + " – " + formatWeight(maxWeight),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val weightLineColor = MaterialTheme.colorScheme.primary
                        Canvas(Modifier.fillMaxWidth().height(88.dp)) {
                            val points = weightValues.mapIndexed { index, value ->
                                val x = if (weightValues.size <= 1) size.width / 2f
                                    else size.width * index / (weightValues.size - 1).toFloat()
                                val normalized = ((value - minWeight) / weightSpread).toFloat().coerceIn(0f, 1f)
                                val y = size.height * (0.88f - normalized * 0.72f)
                                androidx.compose.ui.geometry.Offset(x, y)
                            }
                            points.zipWithNext().forEach { (from, to) ->
                                drawLine(
                                    color = weightLineColor,
                                    start = from,
                                    end = to,
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            points.forEach { point ->
                                drawCircle(weightLineColor, radius = 5.dp.toPx(), center = point)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(chronologicalWeight.first().date.let(::formatDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.weight(1f))
                            Text(chronologicalWeight.last().date.let(::formatDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Dated measurements", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(
                            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.shapes.small).padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DATE", Modifier.weight(1.1f), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("WEIGHT", Modifier.weight(0.9f), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("CHANGE", Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                        weightInRange.take(8).forEachIndexed { index, entry ->
                            val prior = weightInRange.getOrNull(index + 1)
                            val delta = prior?.let { weightInDisplayUnit(entry) - weightInDisplayUnit(it) }
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(formatDate(entry.date), Modifier.weight(1.1f),
                                    style = MaterialTheme.typography.bodySmall)
                                Text(formatWeight(weightInDisplayUnit(entry)), Modifier.weight(0.9f),
                                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    delta?.let {
                                        val sign = if (it > 0.0001) "+" else if (it < -0.0001) "−" else ""
                                        sign + "%.1f".format(java.util.Locale.US, kotlin.math.abs(it))
                                    } ?: "—",
                                    Modifier.weight(0.8f),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        delta == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        delta > 0.0001 -> MaterialTheme.colorScheme.tertiary
                                        delta < -0.0001 -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    } else {
                        Text(
                            "No measurements in this range yet. Record your first weight to establish a dated baseline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "One reading is kept per date. Recording again today updates today's measurement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

    }
    if (showInsightsSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showInsightsSettingsDialog = false },
            title = { Text("Insights settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Calories", style = MaterialTheme.typography.titleMedium)
                            Text("Show calorie tracking in Insights", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = showCalories, onCheckedChange = onShowCaloriesChange)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Weight", style = MaterialTheme.typography.titleMedium)
                            Text("Show weight tracking in Insights", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = showWeight, onCheckedChange = onShowWeightChange)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInsightsSettingsDialog = false }) { Text("Done") }
            }
        )
    }
    if (showCaloriesDialog) {
        AlertDialog(
            onDismissRequest = { showCaloriesDialog = false },
            title = { Text("Add calorie entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wellnessValue, onValueChange = { wellnessValue = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text("Calories (kcal)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = wellnessNote, onValueChange = { wellnessNote = it.take(80) },
                        label = { Text("Food / meal (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    wellnessValue.toDoubleOrNull()?.takeIf { value -> value > 0.0 }?.let { value -> onAddCalories(value, wellnessNote.trim()) }
                    showCaloriesDialog = false
                }, enabled = (wellnessValue.toDoubleOrNull() ?: 0.0) > 0.0) { Text("Save entry") }
            },
            dismissButton = { TextButton(onClick = { showCaloriesDialog = false }) { Text("Cancel") } }
        )
    }
    if (showWeightDialog) {
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Record body weight") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wellnessValue, onValueChange = { wellnessValue = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text("Weight") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = weightUnit == "kg", onClick = { weightUnit = "kg" }, label = { Text("kg") })
                        FilterChip(selected = weightUnit == "lb", onClick = { weightUnit = "lb" }, label = { Text("lb") })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    wellnessValue.toDoubleOrNull()?.takeIf { value -> value > 0.0 }?.let { value -> onAddWeight(value, weightUnit) }
                    showWeightDialog = false
                }, enabled = (wellnessValue.toDoubleOrNull() ?: 0.0) > 0.0) { Text("Save measurement") }
            },
            dismissButton = { TextButton(onClick = { showWeightDialog = false }) { Text("Cancel") } }
        )
    }
    if (showCalorieGoalDialog) {
        AlertDialog(
            onDismissRequest = { showCalorieGoalDialog = false },
            title = { Text("Set daily calorie target") },
            text = {
                OutlinedTextField(value = calorieGoalText,
                    onValueChange = { calorieGoalText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Calories per day (kcal)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            },
            confirmButton = {
                TextButton(onClick = {
                    calorieGoalText.toIntOrNull()?.let { value -> onCalorieGoalChange(value) }
                    showCalorieGoalDialog = false
                }, enabled = (calorieGoalText.toIntOrNull() ?: 0) > 0) { Text("Save target") }
            },
            dismissButton = { TextButton(onClick = { showCalorieGoalDialog = false }) { Text("Cancel") } }
        )
    }


}

private fun durationLabelForInsights(minutes: Long): String {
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
    appearance: ThemeAppearance,
    onAppearanceChange: (ThemeAppearance) -> Unit,
    onBack: () -> Unit,
    onExportBackup: suspend (Uri) -> BackupExportSummary,
    onRehearseMigration: suspend () -> LegacyImportSummary,
    onPreviewRestore: suspend (Uri) -> BackupRestorePreview,
    onRestoreBackup: suspend (Uri) -> BackupRestoreSummary,
    onPreferencesRestored: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedSection by rememberSaveable { mutableStateOf("presets") }
    var customName by rememberSaveable { mutableStateOf(appearance.customName) }
    var customPrimary by rememberSaveable { mutableStateOf(appearance.customPrimary) }
    var customSecondary by rememberSaveable { mutableStateOf(appearance.customSecondary) }
    var customAccent by rememberSaveable { mutableStateOf(appearance.customAccent) }
    var paletteError by rememberSaveable { mutableStateOf<String?>(null) }
    var colorPickerTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var backupStatus by rememberSaveable { mutableStateOf("No verified backup created yet.") }
    var backupBusy by rememberSaveable { mutableStateOf(false) }
    var migrationBusy by rememberSaveable { mutableStateOf(false) }
    var migrationStatus by rememberSaveable { mutableStateOf("Migration rehearsal has not been run.") }
    var restoreBusy by rememberSaveable { mutableStateOf(false) }
    var restoreStatus by rememberSaveable { mutableStateOf("No restore file selected.") }
    var restorePreview by remember { mutableStateOf<BackupRestorePreview?>(null) }
    var restoreUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var showRestoreConfirmation by rememberSaveable { mutableStateOf(false) }
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) {
            backupStatus = "Backup cancelled."
        } else {
            coroutineScope.launch {
                backupBusy = true
                backupStatus = "Creating and verifying backup…"
                try {
                    val result = onExportBackup(uri)
                    val fileSummary = "${result.recordCount} records · ${(result.archiveBytes / 1024.0).let { "%.1f KB".format(it) }}"
                    backupStatus = if (result.persistentReadPermission) {
                        "Verified · $fileSummary · can be checked again after restart."
                    } else {
                        "File verified · $fileSummary · this provider did not allow persistent read access. Choose a different backup location before migration."
                    }
                } catch (error: Exception) {
                    backupStatus = "Backup failed: ${error.message ?: "Unknown error"}"
                } finally {
                    backupBusy = false
                }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            restoreStatus = "Restore selection cancelled."
        } else {
            coroutineScope.launch {
                restoreBusy = true
                restoreStatus = "Checking backup contents and checksums…"
                restorePreview = null
                restoreUriString = null
                try {
                    val preview = onPreviewRestore(uri)
                    restorePreview = preview
                    restoreUriString = uri.toString()
                    restoreStatus = "Backup validated. Review its contents before replacing Daymark data."
                } catch (error: Exception) {
                    restoreStatus = "Backup validation failed: ${error.message ?: "Unknown error"}"
                } finally {
                    restoreBusy = false
                }
            }
        }
    }
    val themePreferences = remember(context) { context.getSharedPreferences("daymark_preferences", 0) }
    var savedPalettes by remember {
        mutableStateOf(themePreferences.getStringSet("theme_saved_palettes", emptySet()).orEmpty().toList().sorted())
    }
    val validHex = Regex("^#?(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = DaymarkSpacing.pageHorizontal)) {
        Spacer(Modifier.height(DaymarkSpacing.pageTop))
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
        Spacer(Modifier.height(DaymarkSpacing.grid))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Data safety", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Export your habits, dated logs, sleep and activity sessions, wellness records and app preferences to a file you control.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    enabled = !backupBusy,
                    onClick = { backupLauncher.launch("Daymark-backup-${LocalDate.now()}.daymarkbackup") }
                ) {
                    Text(if (backupBusy) "Preparing backup…" else "Create verified backup")
                }
                val hasVerifiedBackup = themePreferences.getLong("data_last_verified_backup_at", 0L) > 0L
                TextButton(
                    enabled = hasVerifiedBackup && !backupBusy && !migrationBusy,
                    onClick = {
                        coroutineScope.launch {
                            migrationBusy = true
                            migrationStatus = "Checking backup and rehearsing import in a temporary database…"
                            try {
                                val result = onRehearseMigration()
                                migrationStatus =
                                    "Passed · ${result.habits} habits · ${result.habitLogs} logs · " +
                                    "${result.sleepSessions} sleep sessions · ${result.activitySessions} activity sessions · " +
                                    "${result.wellnessEntries} wellness entries · ${result.savedPalettes} palettes · ${result.preferences} preferences" +
                                    if (result.quarantinedPaletteRecords > 0) {
                                        " · ${result.quarantinedPaletteRecords} palette records need review"
                                    } else {
                                        " · no quarantined records"
                                    } +
                                    ". Original databases were not changed."
                            } catch (error: Exception) {
                                migrationStatus = "Rehearsal blocked: ${error.message ?: "Unknown error"}"
                            } finally {
                                migrationBusy = false
                            }
                        }
                    }
                ) {
                    Text(if (migrationBusy) "Rehearsing…" else "Verify migration safely")
                }
                Text(
                    migrationStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (migrationStatus.startsWith("Rehearsal blocked")) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                Text("Restore from backup", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Choose a Daymark backup to validate first. Restore replaces all current records and settings; merge is not available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    enabled = !restoreBusy && !backupBusy && !migrationBusy,
                    onClick = {
                        restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    }
                ) {
                    Text(if (restoreBusy) "Checking backup…" else "Choose backup to restore")
                }
                restorePreview?.let { preview ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Backup preview", style = MaterialTheme.typography.titleSmall)
                            Text("Created: " + preview.createdAt, style = MaterialTheme.typography.bodySmall)
                            Text("Backup app version: " + preview.appVersionName, style = MaterialTheme.typography.bodySmall)
                            Text(
                                preview.databaseCount.toString() + " databases · " +
                                    preview.tableCount + " tables · " + preview.recordCount + " records",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            preview.databases.forEach { database ->
                                Text(
                                    database.fileName + " · " + database.recordCount + " rows · schema " + database.schemaVersion,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                enabled = !restoreBusy,
                                onClick = { showRestoreConfirmation = true }
                            ) { Text("Replace existing Daymark data") }
                        }
                    }
                }
                Text(
                    restoreStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (restoreStatus.startsWith("Backup validation failed") ||
                        restoreStatus.startsWith("Restore failed")) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showRestoreConfirmation) {
                    AlertDialog(
                        onDismissRequest = { if (!restoreBusy) showRestoreConfirmation = false },
                        title = { Text("Replace all Daymark data?") },
                        text = {
                            Text(
                                "This replaces your current habits, progress history, sleep and activity sessions, wellness records and app preferences with the selected backup. Daymark first creates a verified rollback archive. Do not close the app during restore."
                            )
                        },
                        confirmButton = {
                            TextButton(
                                enabled = !restoreBusy && restoreUriString != null,
                                onClick = {
                                    val selectedUri = restoreUriString?.let(Uri::parse) ?: return@TextButton
                                    coroutineScope.launch {
                                        restoreBusy = true
                                        restoreStatus = "Creating a safety snapshot and restoring backup…"
                                        try {
                                            val result = onRestoreBackup(selectedUri)
                                            onPreferencesRestored()
                                            restoreStatus = "Restored " + result.preview.recordCount +
                                                " records from the selected backup."
                                            restorePreview = null
                                            restoreUriString = null
                                            showRestoreConfirmation = false
                                        } catch (error: Exception) {
                                            restoreStatus = "Restore failed: ${error.message ?: "Unknown error"}"
                                        } finally {
                                            restoreBusy = false
                                        }
                                    }
                                }
                            ) { Text(if (restoreBusy) "Restoring…" else "Replace data") }
                        },
                        dismissButton = {
                            TextButton(
                                enabled = !restoreBusy,
                                onClick = { showRestoreConfirmation = false }
                            ) { Text("Cancel") }
                        }
                    )
                }
                Text(
                    backupStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (backupStatus.startsWith("Backup failed")) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "The original databases are not changed by export. Keep a copy outside this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.grid))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleLarge)
                val currentPaletteName = DaymarkPalettes.firstOrNull { it.id == appearance.presetId }?.name
                    ?: if (appearance.presetId == "custom") appearance.customName else "Daymark"
                Text("Current: " + currentPaletteName,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ThemeStudioSection(
                    title = "Colour presets",
                    expanded = expandedSection == "presets",
                    onToggle = { expandedSection = if (expandedSection == "presets") "" else "presets" }
                ) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DaymarkPalettes.forEach { preset ->
                            FilterChip(
                                selected = appearance.presetId == preset.id,
                                onClick = { onAppearanceChange(appearance.copy(presetId = preset.id)) },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
                ThemeStudioSection(
                    title = "Gradients & styles",
                    expanded = expandedSection == "styles",
                    onToggle = { expandedSection = if (expandedSection == "styles") "" else "styles" }
                ) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = appearance.mode == mode,
                                onClick = { onAppearanceChange(appearance.copy(mode = mode)) },
                                label = { Text(mode.title) }
                            )
                        }
                    }
                    Text("Intensity · " + (appearance.intensity * 100).toInt() + "%",
                        style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = appearance.intensity,
                        onValueChange = { onAppearanceChange(appearance.copy(intensity = it)) },
                        valueRange = 0f..1f
                    )
                    Text("Gradient direction", style = MaterialTheme.typography.labelLarge)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeGradientDirection.entries.forEach { direction ->
                            FilterChip(
                                selected = appearance.gradientDirection == direction,
                                onClick = { onAppearanceChange(appearance.copy(gradientDirection = direction)) },
                                label = { Text(direction.title) }
                            )
                        }
                    }
                    Text("Live gradient preview", style = MaterialTheme.typography.labelLarge)
                    Box(
                        Modifier.fillMaxWidth().height(84.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(LocalDaymarkGradients.current.hero)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Daily goal progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "72% completed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    currentPaletteName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                ThemeStudioSection(
                    title = "Dual-tone palettes",
                    expanded = expandedSection == "dual",
                    onToggle = { expandedSection = if (expandedSection == "dual") "" else "dual" }
                ) {
                    Text("Choose a coordinated pair, then use Dual-tone mode.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DaymarkPalettes.forEach { preset ->
                            FilterChip(
                                selected = appearance.presetId == preset.id && appearance.mode == ThemeMode.DUAL_TONE,
                                onClick = {
                                    onAppearanceChange(appearance.copy(presetId = preset.id, mode = ThemeMode.DUAL_TONE))
                                },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
                ThemeStudioSection(
                    title = "Custom palette",
                    expanded = expandedSection == "custom",
                    onToggle = { expandedSection = if (expandedSection == "custom") "" else "custom" }
                ) {
                    OutlinedTextField(
                        value = customName, onValueChange = { customName = it.take(32) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Palette name") }
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customPrimary,
                            onValueChange = { customPrimary = it.take(9); paletteError = null },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Primary · HEX") }
                        )
                        Surface(
                            onClick = { colorPickerTarget = "primary" },
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = runCatching {
                                Color(android.graphics.Color.parseColor(
                                    if (customPrimary.startsWith("#")) customPrimary else "#${customPrimary}"
                                ))
                            }.getOrDefault(MaterialTheme.colorScheme.primary),
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            tonalElevation = 2.dp
                        ) {}
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customSecondary,
                            onValueChange = { customSecondary = it.take(9); paletteError = null },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Secondary · HEX") }
                        )
                        Surface(
                            onClick = { colorPickerTarget = "secondary" },
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = runCatching {
                                Color(android.graphics.Color.parseColor(
                                    if (customSecondary.startsWith("#")) customSecondary else "#${customSecondary}"
                                ))
                            }.getOrDefault(MaterialTheme.colorScheme.primary),
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            tonalElevation = 2.dp
                        ) {}
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customAccent,
                            onValueChange = { customAccent = it.take(9); paletteError = null },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Accent · HEX") }
                        )
                        Surface(
                            onClick = { colorPickerTarget = "accent" },
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = runCatching {
                                Color(android.graphics.Color.parseColor(
                                    if (customAccent.startsWith("#")) customAccent else "#${customAccent}"
                                ))
                            }.getOrDefault(MaterialTheme.colorScheme.primary),
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            tonalElevation = 2.dp
                        ) {}
                    }
                    if (listOf(customPrimary, customSecondary, customAccent).all(validHex::matches)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(customPrimary, customSecondary, customAccent).forEach { hex ->
                                val normalized = if (hex.startsWith("#")) hex else "#$hex"
                                Surface(
                                    color = Color(android.graphics.Color.parseColor(normalized)),
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.weight(1f).height(34.dp)
                                ) {}
                            }
                        }
                        val primaryColor = Color(android.graphics.Color.parseColor(if (customPrimary.startsWith("#")) customPrimary else "#$customPrimary"))
                        // Evaluate the selected ARGB colour after it is actually painted
                        // over a Daymark surface; transparent HEX values must not receive
                        // an artificially high contrast score from their raw RGB channels.
                        val compositedPrimary = primaryColor.compositeOver(MaterialTheme.colorScheme.surface)
                        val lighter = Color.White
                        val darker = Color(0xFF171629)
                        val lightContrast = (maxOf(lighter.luminance(), compositedPrimary.luminance()) + 0.05f) /
                            (minOf(lighter.luminance(), compositedPrimary.luminance()) + 0.05f)
                        val darkContrast = (maxOf(darker.luminance(), compositedPrimary.luminance()) + 0.05f) /
                            (minOf(darker.luminance(), compositedPrimary.luminance()) + 0.05f)
                        Text(
                            if (maxOf(lightContrast, darkContrast) >= 4.5f) "Primary colour has readable text contrast."
                            else "Low text contrast. Choose a lighter or darker primary colour.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (maxOf(lightContrast, darkContrast) >= 4.5f)
                                MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                        )
                    }
                    paletteError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    TextButton(
                        onClick = {
                            if (listOf(customPrimary, customSecondary, customAccent).all(validHex::matches) && customName.isNotBlank()) {
                                val primary = if (customPrimary.startsWith("#")) customPrimary else "#$customPrimary"
                                val secondary = if (customSecondary.startsWith("#")) customSecondary else "#$customSecondary"
                                val accent = if (customAccent.startsWith("#")) customAccent else "#$customAccent"
                                val updated = appearance.copy(
                                    presetId = "custom",
                                    customName = customName.trim(),
                                    customPrimary = primary,
                                    customSecondary = secondary,
                                    customAccent = accent
                                )
                                onAppearanceChange(updated)
                                paletteError = null
                            } else {
                                paletteError = "Enter a name and three six- or eight-digit HEX colours."
                            }
                        }
                    ) { Text("Apply custom palette") }
                    TextButton(
                        onClick = {
                            if (listOf(customPrimary, customSecondary, customAccent).all(validHex::matches) && customName.isNotBlank()) {
                                val primary = if (customPrimary.startsWith("#")) customPrimary else "#$customPrimary"
                                val secondary = if (customSecondary.startsWith("#")) customSecondary else "#$customSecondary"
                                val accent = if (customAccent.startsWith("#")) customAccent else "#$customAccent"
                                val entry = listOf(customName.trim(), primary, secondary, accent).joinToString("|")
                                savedPalettes = (savedPalettes.filterNot { it.substringBefore("|") == customName.trim() } + entry).sorted()
                                themePreferences.edit().putStringSet("theme_saved_palettes", savedPalettes.toSet()).apply()
                                onAppearanceChange(appearance.copy(
                                    presetId = "custom", customName = customName.trim(),
                                    customPrimary = primary, customSecondary = secondary, customAccent = accent
                                ))
                                paletteError = null
                            } else {
                                paletteError = "Enter a name and three six-digit HEX colours."
                            }
                        }
                    ) { Text("Save palette") }
                    if (savedPalettes.isEmpty()) {
                        Text("No saved custom palettes yet.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Saved palettes", style = MaterialTheme.typography.labelLarge)
                        savedPalettes.forEach { entry ->
                            val parts = entry.split("|")
                            if (parts.size == 4) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(parts[0], Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1)
                                    TextButton(onClick = {
                                        customName = parts[0]
                                        customPrimary = parts[1]
                                        customSecondary = parts[2]
                                        customAccent = parts[3]
                                        onAppearanceChange(appearance.copy(
                                            presetId = "custom", customName = parts[0],
                                            customPrimary = parts[1], customSecondary = parts[2], customAccent = parts[3]
                                        ))
                                    }) { Text("Use") }
                                    TextButton(onClick = {
                                        savedPalettes = savedPalettes.filterNot { it == entry }
                                        themePreferences.edit().putStringSet("theme_saved_palettes", savedPalettes.toSet()).apply()
                                    }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
                ThemeStudioSection(
                    title = "Advanced controls",
                    expanded = expandedSection == "advanced",
                    onToggle = { expandedSection = if (expandedSection == "advanced") "" else "advanced" }
                ) {
                    Text("Theme changes preview immediately. Your current palette is saved on this device.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = {
                        onAppearanceChange(ThemeAppearance())
                        customName = "My palette"
                        customPrimary = "#5055C8"
                        customSecondary = "#B94F83"
                        customAccent = "#B66C20"
                    }) { Text("Restore Daymark default") }
                }
            }
        }
        colorPickerTarget?.let { target ->
            val initialColor = when (target) {
                "primary" -> customPrimary
                "secondary" -> customSecondary
                else -> customAccent
            }
            val resetColor = when (target) {
                "primary" -> "#5055C8"
                "secondary" -> "#B94F83"
                else -> "#B66C20"
            }
            DaymarkColorPicker(
                title = "Choose ${target.replaceFirstChar { it.uppercase() }} colour",
                initialHex = initialColor,
                resetHex = resetColor,
                onDismiss = { colorPickerTarget = null },
                onApply = { selectedHex ->
                    when (target) {
                        "primary" -> customPrimary = selectedHex
                        "secondary" -> customSecondary = selectedHex
                        else -> customAccent = selectedHex
                    }
                    paletteError = null
                    colorPickerTarget = null
                }
            )
        }
        Spacer(Modifier.height(DaymarkSpacing.grid))
        Text("Daymark · 0.4.2 dev", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(DaymarkSpacing.pageTop))
    }
}

@Composable
private fun ThemeStudioSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Surface(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = Color.Transparent
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 11.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title"
                )
            }
        }
        if (expanded) {
            Column(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) { content() }
        }
        HorizontalDivider()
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
    "check" -> Icons.Outlined.CheckCircle
    "star" -> Icons.Outlined.StarOutline
    "flag" -> Icons.Outlined.Flag
    "target" -> Icons.Outlined.GpsFixed
    "heart", "pulse" -> Icons.Outlined.FavoriteBorder
    "scale" -> Icons.Outlined.MonitorWeight
    "pill" -> Icons.Outlined.Medication
    "thermometer" -> Icons.Outlined.DeviceThermostat
    "brain" -> Icons.Outlined.Psychology
    "eye" -> Icons.Outlined.Visibility
    "droplet", "water" -> Icons.Outlined.WaterDrop
    "apple", "salad", "milk" -> Icons.Outlined.Fastfood
    "coffee" -> Icons.Outlined.LocalCafe
    "utensils" -> Icons.Outlined.Restaurant
    "flame", "fire" -> Icons.Outlined.Whatshot
    "moon", "bed" -> Icons.Outlined.Bedtime
    "sun" -> Icons.Outlined.WbSunny
    "footprints", "walk", "move" -> Icons.Outlined.DirectionsWalk
    "run" -> Icons.Outlined.DirectionsRun
    "bike" -> Icons.Outlined.DirectionsBike
    "dumbbell" -> Icons.Outlined.FitnessCenter
    "yoga", "meditation", "mind" -> Icons.Outlined.SelfImprovement
    "swim", "waves" -> Icons.Outlined.Pool
    "sports" -> Icons.Outlined.Sports
    "book", "read", "book-open" -> Icons.Outlined.MenuBook
    "graduation" -> Icons.Outlined.School
    "pencil", "journal" -> Icons.Outlined.Edit
    "language" -> Icons.Outlined.Translate
    "lightbulb" -> Icons.Outlined.Lightbulb
    "calculator" -> Icons.Outlined.Calculate
    "laptop" -> Icons.Outlined.Laptop
    "briefcase" -> Icons.Outlined.Work
    "clock" -> Icons.Outlined.AccessTime
    "calendar" -> Icons.Outlined.CalendarToday
    "list" -> Icons.Outlined.Checklist
    "mail" -> Icons.Outlined.MailOutline
    "code" -> Icons.Outlined.Code
    "wallet" -> Icons.Outlined.AccountBalanceWallet
    "bank" -> Icons.Outlined.AccountBalance
    "coins" -> Icons.Outlined.Paid
    "chart" -> Icons.Outlined.ShowChart
    "receipt" -> Icons.Outlined.ReceiptLong
    "home" -> Icons.Outlined.Home
    "shower" -> Icons.Outlined.Shower
    "plant", "flower" -> Icons.Outlined.LocalFlorist
    "music" -> Icons.Outlined.MusicNote
    "headphones" -> Icons.Outlined.Headphones
    "camera" -> Icons.Outlined.CameraAlt
    "game" -> Icons.Outlined.SportsEsports
    "mountain" -> Icons.Outlined.Landscape
    "tree" -> Icons.Outlined.Park
    "compass" -> Icons.Outlined.Explore
    "cloud" -> Icons.Outlined.Cloud
    "paw" -> Icons.Outlined.Pets
    "brush" -> Icons.Outlined.Brush
    "shirt" -> Icons.Outlined.Checkroom
    "car" -> Icons.Outlined.DirectionsCar
    "train" -> Icons.Outlined.Train
    "plane" -> Icons.Outlined.Flight
    "map" -> Icons.Outlined.Map
    "leaf" -> Icons.Outlined.Spa
    "smile" -> Icons.Outlined.Mood
    "breathing" -> Icons.Outlined.Air
    "hands", "volunteer" -> Icons.Outlined.VolunteerActivism
    "phone" -> Icons.Outlined.Smartphone
    "bell" -> Icons.Outlined.Notifications
    "gift" -> Icons.Outlined.CardGiftcard
    "trophy" -> Icons.Outlined.EmojiEvents
    "shield" -> Icons.Outlined.Shield
    "lock" -> Icons.Outlined.Lock
    "message" -> Icons.Outlined.Forum
    "people" -> Icons.Outlined.People
    "chat" -> Icons.Outlined.ChatBubbleOutline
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
