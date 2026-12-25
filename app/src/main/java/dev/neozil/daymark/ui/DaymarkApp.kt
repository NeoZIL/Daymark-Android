package dev.neozil.daymark.ui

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
import dev.neozil.daymark.core.HabitDaySummary
import dev.neozil.daymark.core.HabitKind
import dev.neozil.daymark.core.HabitRecord
import dev.neozil.daymark.data.HabitStore
import dev.neozil.daymark.ui.screens.CalendarScreen
import dev.neozil.daymark.ui.screens.HabitsScreen
import dev.neozil.daymark.ui.screens.InsightsScreen
import dev.neozil.daymark.ui.screens.SettingsScreen
import dev.neozil.daymark.ui.screens.TodayScreen
import dev.neozil.daymark.ui.theme.DaymarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class Destination(val label: String, val icon: ImageVector, val visible: Boolean = true) {
    TODAY("Today", Icons.Outlined.Home),
    HABITS("Habits", Icons.Outlined.CheckCircle),
    CALENDAR("Calendar", Icons.Outlined.CalendarMonth),
    INSIGHTS("Insights", Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Outlined.Settings, visible = false)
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
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val todayKey = today.toString()
    var destinationName by rememberSaveable { mutableStateOf(Destination.TODAY.name) }
    var habits by remember { mutableStateOf<List<HabitRecord>>(emptyList()) }
    var todayTotals by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var history by remember { mutableStateOf<List<HabitDaySummary>>(emptyList()) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var customHabit by remember { mutableStateOf<HabitRecord?>(null) }

    suspend fun refreshAll() {
        val loaded = withContext(Dispatchers.IO) {
            Triple(
                store.getHabits(),
                store.getTotalsForDate(todayKey),
                store.getHistory(today.minusYears(10).toString(), today.toString())
            )
        }
        habits = loaded.first
        todayTotals = loaded.second
        history = loaded.third
    }

    LaunchedEffect(store, todayKey) { refreshAll() }

    fun refreshAfter(change: suspend () -> Unit) {
        scope.launch {
            change()
            refreshAll()
        }
    }

    val current = Destination.entries.firstOrNull { it.name == destinationName } ?: Destination.TODAY
    val onAddProgress: (String, Int) -> Unit = { id, amount ->
        refreshAfter { withContext(Dispatchers.IO) { store.addLog(id, todayKey, amount) } }
    }
    val onUndoProgress: (String) -> Unit = { id ->
        refreshAfter { withContext(Dispatchers.IO) { store.undoLastLog(id, todayKey) } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                Destination.entries.filter { it.visible }.forEach { item ->
                    NavigationBarItem(
                        selected = current == item,
                        onClick = { destinationName = item.name },
                        icon = { Icon(item.icon, contentDescription = item.label) },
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
                onAddProgress = onAddProgress,
                onUndoProgress = onUndoProgress,
                onCustomProgress = { customHabit = it },
                onOpenSettings = { destinationName = Destination.SETTINGS.name },
                modifier = screenModifier
            )
            Destination.HABITS -> HabitsScreen(habits = habits, modifier = screenModifier)
            Destination.CALENDAR -> CalendarScreen(habits = habits, history = history, modifier = screenModifier)
            Destination.INSIGHTS -> InsightsScreen(habits = habits, history = history, todayTotals = todayTotals, modifier = screenModifier)
            Destination.SETTINGS -> SettingsScreen(
                darkTheme = darkTheme,
                onDarkThemeChange = onDarkThemeChange,
                onBack = { destinationName = Destination.TODAY.name },
                modifier = screenModifier
            )
        }
    }

    if (showCreateDialog) {
        CreateHabitDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { habit ->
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
}

@Composable
private fun CreateHabitDialog(onDismiss: () -> Unit, onCreate: (HabitRecord) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Personal") }
    var kind by rememberSaveable { mutableStateOf(HabitKind.COUNT) }
    var targetText by rememberSaveable { mutableStateOf("8") }
    var unitChoice by rememberSaveable { mutableStateOf("times") }
    var quickAddsText by rememberSaveable { mutableStateOf("1,2,3") }
    var iconKey by rememberSaveable { mutableStateOf("check") }
    var colorIndex by rememberSaveable { mutableStateOf(0) }
    val colors = listOf(
        Pair(0xFF386B55L, 0xFFDCEFE3L),
        Pair(0xFF347A9AL, 0xFFDCEFF7L),
        Pair(0xFF8B6946L, 0xFFF1E5D2L),
        Pair(0xFF785B91L, 0xFFECE2F5L)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create a habit", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Habit name") }, placeholder = { Text("e.g. Drink water") })
                OutlinedTextField(value = category, onValueChange = { category = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Category") })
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
                            onValueChange = { targetText = it.filter(Char::isDigit).take(7) },
                            modifier = Modifier.weight(1f), singleLine = true, label = { Text("Daily goal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        if (kind == HabitKind.AMOUNT) {
                            Column {
                                FilterChip(selected = unitChoice == "ml", onClick = { unitChoice = "ml" }, label = { Text("ml") })
                                FilterChip(selected = unitChoice == "L", onClick = { unitChoice = "L" }, label = { Text("L") })
                            }
                        } else Text("times", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(
                        value = quickAddsText,
                        onValueChange = { quickAddsText = it.filter { ch -> ch.isDigit() || ch == ',' }.take(28) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Quick add amounts") },
                        supportingText = { Text(if (kind == HabitKind.AMOUNT) "Stored in ml. Example: 100,150,200" else "Example: 1,2,3") },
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
                        FilterChip(selected = colorIndex == index, onClick = { colorIndex = index },
                            label = { Text(" ") },
                            leadingIcon = {
                                Surface(color = Color(pair.second), shape = CircleShape, modifier = Modifier.size(17.dp)) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        if (colorIndex == index) Text("✓", color = Color(pair.first),
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val entered = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val baseUnit = if (kind == HabitKind.AMOUNT) "ml" else if (kind == HabitKind.COUNT) "times" else "time"
                    val baseTarget = if (kind == HabitKind.AMOUNT && unitChoice == "L") entered * 1000 else entered
                    val increments = quickAddsText.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }.take(3)
                    val palette = colors[colorIndex]
                    val defaults = when (kind) {
                        HabitKind.CHECK -> listOf(1)
                        HabitKind.COUNT -> listOf(1, 2, 3)
                        HabitKind.AMOUNT -> listOf(100, 150, 200)
                    }
                    onCreate(HabitRecord(
                        title = title.trim(),
                        category = category.trim().ifBlank { "Personal" },
                        kind = kind,
                        target = baseTarget,
                        unit = baseUnit,
                        quickAdds = increments.ifEmpty { defaults },
                        iconKey = iconKey,
                        accentColor = palette.first,
                        tintColor = palette.second
                    ))
                },
                enabled = title.isNotBlank() && (kind == HabitKind.CHECK || (targetText.toIntOrNull() ?: 0) > 0)
            ) { Text("Create habit") }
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
