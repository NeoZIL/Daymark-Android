package dev.neozil.daymark.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.core.AmountUnits
import dev.neozil.daymark.core.HabitDaySummary
import dev.neozil.daymark.core.HabitKind
import dev.neozil.daymark.core.HabitRecord
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.data.HabitStore
import dev.neozil.daymark.data.SleepStore
import dev.neozil.daymark.ui.screens.CalendarScreen
import dev.neozil.daymark.ui.screens.HabitsScreen
import dev.neozil.daymark.ui.screens.HabitDetailScreen
import dev.neozil.daymark.ui.screens.InsightsScreen
import dev.neozil.daymark.ui.screens.SettingsScreen
import dev.neozil.daymark.ui.screens.TodayScreen
import dev.neozil.daymark.ui.theme.DaymarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class Destination(val label: String, val icon: ImageVector, val visible: Boolean = true) {
    TODAY("Today", Icons.Outlined.Home),
    HABITS("Habits", Icons.Outlined.CheckCircle),
    CALENDAR("Calendar", Icons.Outlined.CalendarMonth),
    INSIGHTS("Insights", Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Outlined.Settings, visible = false),
    HABIT_DETAIL("Habit details", Icons.Outlined.CheckCircle, visible = false)
}

@Composable
fun DaymarkRoot() {
    val systemDarkTheme = isSystemInDarkTheme()
    var darkTheme by rememberSaveable { mutableStateOf(systemDarkTheme) }
    DaymarkTheme(darkTheme = darkTheme) {
        DaymarkApp(darkTheme = darkTheme, onDarkThemeChange = { darkTheme = it })
    }
}

@Composable
private fun DaymarkApp(darkTheme: Boolean, onDarkThemeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { HabitStore(context.applicationContext) }
    val sleepStore = remember(context) { SleepStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    val todayKey = today.toString()
    var destinationName by rememberSaveable { mutableStateOf(Destination.TODAY.name) }
    var previousDestinationName by rememberSaveable { mutableStateOf(Destination.TODAY.name) }
    var selectedHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var habits by remember { mutableStateOf<List<HabitRecord>>(emptyList()) }
    var archivedHabits by remember { mutableStateOf<List<HabitRecord>>(emptyList()) }
    var todayTotals by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var history by remember { mutableStateOf<List<HabitDaySummary>>(emptyList()) }
    var sleepSessions by remember { mutableStateOf<List<SleepSession>>(emptyList()) }
    var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var sleepGoalHours by rememberSaveable { mutableStateOf(8) }
    val preferences = remember(context) { context.getSharedPreferences("daymark_preferences", 0) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitRecord?>(null) }
    var deleteCandidate by remember { mutableStateOf<HabitRecord?>(null) }
    var customHabit by remember { mutableStateOf<HabitRecord?>(null) }

    suspend fun refreshAll() {
        val activeAndArchived = withContext(Dispatchers.IO) {
            val all = store.getHabits(includeArchived = true)
            all.filterNot { it.archived } to all.filter { it.archived }
        }
        habits = activeAndArchived.first
        archivedHabits = activeAndArchived.second
        todayTotals = withContext(Dispatchers.IO) { store.getTotalsForDate(todayKey) }
        history = withContext(Dispatchers.IO) {
            store.getHistory(today.minusYears(10).toString(), today.toString())
        }
        sleepSessions = withContext(Dispatchers.IO) { sleepStore.getSessions() }
    }

    LaunchedEffect(store, todayKey) { refreshAll() }
    LaunchedEffect(preferences) { sleepGoalHours = preferences.getInt("sleep_goal_hours", 8).coerceIn(0, 12) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            currentTimeMillis = System.currentTimeMillis()
        }
    }

    fun refreshAfter(change: suspend () -> Unit) {
        scope.launch {
            change()
            refreshAll()
        }
    }

    val current = Destination.entries.firstOrNull { it.name == destinationName } ?: Destination.TODAY
    BackHandler(enabled = current != Destination.TODAY || showCreateDialog || editingHabit != null || deleteCandidate != null || customHabit != null) {
        when {
            deleteCandidate != null -> deleteCandidate = null
            customHabit != null -> customHabit = null
            editingHabit != null -> editingHabit = null
            showCreateDialog -> showCreateDialog = false
            current == Destination.HABIT_DETAIL -> { selectedHabitId = null; destinationName = previousDestinationName }
            current == Destination.SETTINGS -> destinationName = previousDestinationName
            current != Destination.TODAY -> destinationName = Destination.TODAY.name
        }
    }
    val openHabit: (HabitRecord) -> Unit = { habit ->
        previousDestinationName = current.name
        selectedHabitId = habit.id
        destinationName = Destination.HABIT_DETAIL.name
    }
    val onAddProgress: (String, Int) -> Unit = { id, amount ->
        refreshAfter { withContext(Dispatchers.IO) { store.addLog(id, todayKey, amount) } }
    }
    val onUndoProgress: (String) -> Unit = { id ->
        refreshAfter { withContext(Dispatchers.IO) { store.undoLastLog(id, todayKey) } }
    }
    val onStartSleep: () -> Unit = {
        refreshAfter { withContext(Dispatchers.IO) { sleepStore.startSession(System.currentTimeMillis()) } }
    }
    val onEndSleep: () -> Unit = {
        refreshAfter { withContext(Dispatchers.IO) { sleepStore.finishActiveSession(System.currentTimeMillis()) } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(modifier = Modifier.animateContentSize()) {
                Destination.entries.filter { it.visible }.forEach { item ->
                    NavigationBarItem(
                        selected = current == item,
                        onClick = { destinationName = item.name },
                        icon = { Icon(item.icon, contentDescription = item.label, modifier = Modifier.animateContentSize()) },
                        label = { Text(item.label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (current == Destination.TODAY || current == Destination.HABITS) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("New habit") }
                )
            }
        }
    ) { innerPadding ->
        val screenModifier = Modifier.fillMaxSize().padding(innerPadding)
        when (current) {
            Destination.TODAY -> TodayScreen(
                habits = habits,
                todayTotals = todayTotals,
                sleepSessions = sleepSessions,
                currentTimeMillis = currentTimeMillis,
                sleepGoalHours = sleepGoalHours,
                onStartSleep = onStartSleep,
                onEndSleep = onEndSleep,
                onAddProgress = onAddProgress,
                onUndoProgress = onUndoProgress,
                onCustomProgress = { customHabit = it },
                onOpenHabit = openHabit,
                onOpenSettings = { previousDestinationName = current.name; destinationName = Destination.SETTINGS.name },
                modifier = screenModifier
            )
            Destination.HABITS -> HabitsScreen(
                habits = habits,
                archivedHabits = archivedHabits,
                onEdit = { editingHabit = it },
                onArchive = { habit ->
                    refreshAfter { withContext(Dispatchers.IO) { store.setArchived(habit.id, true) } }
                },
                onRestore = { habit ->
                    refreshAfter { withContext(Dispatchers.IO) { store.setArchived(habit.id, false) } }
                },
                onDelete = { deleteCandidate = it },
                onOpenHabit = openHabit,
                modifier = screenModifier
            )
            Destination.HABIT_DETAIL -> {
                val selectedHabit = (habits + archivedHabits).firstOrNull { it.id == selectedHabitId }
                if (selectedHabit == null) {
                    Column(modifier = screenModifier.padding(20.dp)) {
                        Text("This habit is no longer available.")
                        TextButton(onClick = { destinationName = previousDestinationName }) { Text("Go back") }
                    }
                } else {
                    HabitDetailScreen(
                        habit = selectedHabit,
                        history = history,
                        todayTotals = todayTotals,
                        onBack = { destinationName = previousDestinationName },
                        onEdit = { editingHabit = it },
                        onArchive = { habit ->
                            refreshAfter {
                                withContext(Dispatchers.IO) { store.setArchived(habit.id, habit.archived) }
                                destinationName = previousDestinationName
                            }
                        },
                        onDelete = { deleteCandidate = it },
                        onSetEntry = { habitId, date, amount ->
                            refreshAfter {
                                withContext(Dispatchers.IO) { store.setDailyTotal(habitId, date, amount) }
                            }
                        },
                        modifier = screenModifier
                    )
                }
            }
            Destination.CALENDAR -> CalendarScreen(habits = habits, history = history, modifier = screenModifier)
            Destination.INSIGHTS -> InsightsScreen(habits = habits, history = history, todayTotals = todayTotals, modifier = screenModifier)
            Destination.SETTINGS -> SettingsScreen(
                darkTheme = darkTheme,
                onDarkThemeChange = onDarkThemeChange,
                sleepGoalHours = sleepGoalHours,
                onSleepGoalChange = { hours ->
                    sleepGoalHours = hours.coerceIn(0, 12)
                    preferences.edit().putInt("sleep_goal_hours", sleepGoalHours).apply()
                },
                onBack = { destinationName = previousDestinationName },
                modifier = screenModifier
            )
        }
    }

    if (showCreateDialog) {
        HabitEditorDialog(
            initialHabit = null,
            onDismiss = { showCreateDialog = false },
            onSave = { habit ->
                showCreateDialog = false
                refreshAfter { withContext(Dispatchers.IO) { store.insertHabit(habit) } }
            }
        )
    }

    customHabit?.let { habit ->
        CustomProgressDialog(
            habit = habit,
            onDismiss = { customHabit = null },
            onSave = { amount ->
                customHabit = null
                onAddProgress(habit.id, amount)
            }
        )
    }

    editingHabit?.let { habit ->
        HabitEditorDialog(
            initialHabit = habit,
            onDismiss = { editingHabit = null },
            onSave = { updated ->
                editingHabit = null
                refreshAfter { withContext(Dispatchers.IO) { store.updateHabit(updated) } }
            }
        )
    }

    deleteCandidate?.let { habit ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete " + habit.title + "?") },
            text = {
                Text("This permanently deletes the habit and all of its saved progress history. Archive it instead if you may want to return to it.")
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate = null
                    val leavingDetail = selectedHabitId == habit.id
                    scope.launch {
                        withContext(Dispatchers.IO) { store.deleteHabit(habit.id) }
                        refreshAll()
                        if (leavingDetail) {
                            selectedHabitId = null
                            destinationName = previousDestinationName
                        }
                    }
                }) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun HabitEditorDialog(
    initialHabit: HabitRecord?,
    onDismiss: () -> Unit,
    onSave: (HabitRecord) -> Unit
) {
    val colors = listOf(
        Pair(0xFF5A58C9L, 0xFFE6E6FFL),
        Pair(0xFF386EBDL, 0xFFDCE9FFL),
        Pair(0xFFB95D83L, 0xFFF8E0E9L),
        Pair(0xFFC27B2DL, 0xFFFFEBD2L),
        Pair(0xFF7652A6L, 0xFFEDE3FFL)
    )
    var title by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.title ?: "") }
    var category by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.category ?: "Personal") }
    var kind by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.kind ?: HabitKind.COUNT) }
    var targetText by rememberSaveable(initialHabit?.id) {
        mutableStateOf(
            if (initialHabit?.kind == HabitKind.AMOUNT && initialHabit.target >= 1000 && initialHabit.target % 1000 == 0)
                (initialHabit.target / 1000).toString()
            else (initialHabit?.target ?: 8).toString()
        )
    }
    var unitChoice by rememberSaveable(initialHabit?.id) {
        mutableStateOf(
            if (initialHabit?.kind == HabitKind.AMOUNT && initialHabit.unit == "ml" &&
                initialHabit.target >= 1000 && initialHabit.target % 1000 == 0) "L"
            else if (initialHabit?.kind == HabitKind.AMOUNT) "ml"
            else initialHabit?.unit ?: "times"
        )
    }
    var quickAddsText by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.quickAdds?.joinToString(",") ?: "1,2,3")
    }
    var iconKey by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.iconKey ?: "check") }
    var colorIndex by rememberSaveable(initialHabit?.id) {
        mutableStateOf(colors.indexOfFirst { it.first == initialHabit?.accentColor && it.second == initialHabit?.tintColor }.coerceAtLeast(0))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialHabit == null) "Create a habit" else "Edit habit",
                style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Habit name") }, placeholder = { Text("e.g. Drink water") }
                )
                OutlinedTextField(
                    value = category, onValueChange = { category = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Category") }
                )
                Text("How do you track it?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = kind == HabitKind.CHECK, onClick = {
                        kind = HabitKind.CHECK; targetText = "1"; unitChoice = "time"; quickAddsText = "1"
                    }, label = { Text("Check-in") })
                    FilterChip(selected = kind == HabitKind.COUNT, onClick = {
                        kind = HabitKind.COUNT; targetText = "8"; unitChoice = "times"; quickAddsText = "1,2,3"
                    }, label = { Text("Count") })
                    FilterChip(selected = kind == HabitKind.AMOUNT, onClick = {
                        kind = HabitKind.AMOUNT; targetText = "2"; unitChoice = "L"; quickAddsText = "100,150,200"
                    }, label = { Text("Amount") })
                }
                if (kind != HabitKind.CHECK) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = {
                                targetText = if (kind == HabitKind.AMOUNT)
                                    it.filter { ch -> ch.isDigit() || ch == '.' }.take(9)
                                else it.filter(Char::isDigit).take(7)
                            },
                            modifier = Modifier.weight(1f), singleLine = true,
                            label = { Text("Daily goal") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (kind == HabitKind.AMOUNT) KeyboardType.Decimal else KeyboardType.Number
                            )
                        )
                        if (kind == HabitKind.AMOUNT) {
                            Column {
                                FilterChip(selected = unitChoice == "ml", onClick = {
                                    if (unitChoice == "L") {
                                        val litres = targetText.toDoubleOrNull() ?: 1.0
                                        targetText = AmountUnits.formatInput(AmountUnits.convert(litres, "L", "ml"))
                                    }
                                    unitChoice = "ml"
                                }, label = { Text("ml") })
                                FilterChip(selected = unitChoice == "L", onClick = {
                                    if (unitChoice == "ml") {
                                        val millilitres = targetText.toDoubleOrNull() ?: 1000.0
                                        targetText = AmountUnits.formatInput(AmountUnits.convert(millilitres, "ml", "L"))
                                    }
                                    unitChoice = "L"
                                }, label = { Text("L") })
                            }
                        } else Text("times", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(
                        value = quickAddsText,
                        onValueChange = { quickAddsText = it.filter { ch -> ch.isDigit() || ch == ',' }.take(28) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Quick add amounts") },
                        supportingText = {
                            Text(if (kind == HabitKind.AMOUNT) "Values are in ml. Example: 100,150,200" else "Example: 1,2,3")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("check", "water", "read").forEach { key ->
                            FilterChip(selected = iconKey == key, onClick = { iconKey = key },
                                label = { Text(key.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("move", "mind").forEach { key ->
                            FilterChip(selected = iconKey == key, onClick = { iconKey = key },
                                label = { Text(key.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                }
                Text("Colour", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    colors.forEachIndexed { index, pair ->
                        FilterChip(
                            selected = colorIndex == index,
                            onClick = { colorIndex = index },
                            label = { Text(" ") },
                            leadingIcon = {
                                Surface(color = Color(pair.second), shape = CircleShape, modifier = Modifier.size(17.dp)) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        if (colorIndex == index) Text("✓", color = Color(pair.first),
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val entered = targetText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1.0
                    val baseUnit = if (kind == HabitKind.AMOUNT) "ml"
                        else if (kind == HabitKind.COUNT) "times" else "time"
                    val baseTarget = if (kind == HabitKind.AMOUNT)
                        AmountUnits.toMillilitres(entered, unitChoice) else entered.roundToInt()
                    val increments = quickAddsText.split(",").mapNotNull { it.trim().toIntOrNull() }
                        .filter { it > 0 }.distinct().take(3)
                    val palette = colors[colorIndex]
                    val defaults = when (kind) {
                        HabitKind.CHECK -> listOf(1)
                        HabitKind.COUNT -> listOf(1, 2, 3)
                        HabitKind.AMOUNT -> listOf(100, 150, 200)
                    }
                    val saved = initialHabit?.copy(
                        title = title.trim(),
                        category = category.trim().ifBlank { "Personal" },
                        kind = kind,
                        target = if (kind == HabitKind.CHECK) 1 else baseTarget,
                        unit = baseUnit,
                        quickAdds = increments.ifEmpty { defaults },
                        iconKey = iconKey,
                        accentColor = palette.first,
                        tintColor = palette.second
                    ) ?: HabitRecord(
                        title = title.trim(),
                        category = category.trim().ifBlank { "Personal" },
                        kind = kind,
                        target = if (kind == HabitKind.CHECK) 1 else baseTarget,
                        unit = baseUnit,
                        quickAdds = increments.ifEmpty { defaults },
                        iconKey = iconKey,
                        accentColor = palette.first,
                        tintColor = palette.second
                    )
                    onSave(saved)
                },
                enabled = title.isNotBlank() && (kind == HabitKind.CHECK || (targetText.toIntOrNull() ?: 0) > 0)
            ) { Text(if (initialHabit == null) "Create habit" else "Save changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
private fun CustomProgressDialog(habit: HabitRecord, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var amount by rememberSaveable(habit.id) { mutableStateOf("") }
    val label = if (habit.kind == HabitKind.AMOUNT) "Amount to add (" + habit.unit + ")" else "Number to add"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to " + habit.title) },
        text = {
            OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit).take(8) },
                modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(label) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        },
        confirmButton = {
            TextButton(onClick = { amount.toIntOrNull()?.takeIf { it > 0 }?.let(onSave) },
                enabled = (amount.toIntOrNull() ?: 0) > 0) { Text("Add entry") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
