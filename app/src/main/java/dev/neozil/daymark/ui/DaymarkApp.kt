package dev.neozil.daymark.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.ui.screens.CalendarScreen
import dev.neozil.daymark.ui.screens.HabitsScreen
import dev.neozil.daymark.ui.screens.InsightsScreen
import dev.neozil.daymark.ui.screens.SettingsScreen
import dev.neozil.daymark.ui.screens.TodayScreen
import dev.neozil.daymark.ui.theme.DaymarkTheme
import dev.neozil.daymark.ui.theme.Forest
import dev.neozil.daymark.ui.theme.Mint
import dev.neozil.daymark.ui.theme.Peach
import dev.neozil.daymark.ui.theme.Sky

private enum class Destination(val label: String, val icon: ImageVector, val showInNavigation: Boolean = true) {
    TODAY("Today", Icons.Outlined.Home),
    HABITS("Habits", Icons.Outlined.Checklist),
    CALENDAR("Calendar", Icons.Outlined.CalendarMonth),
    INSIGHTS("Insights", Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Outlined.Settings, showInNavigation = false)
}

data class HabitItem(
    val id: String,
    val title: String,
    val detail: String,
    val category: String,
    val icon: ImageVector,
    val accent: Color,
    val tint: Color,
    val completed: Boolean = false
)

@Composable
fun DaymarkRoot() {
    val systemDarkTheme = isSystemInDarkTheme()
    var darkTheme by rememberSaveable { mutableStateOf(systemDarkTheme) }
    DaymarkTheme(darkTheme = darkTheme) {
        DaymarkApp(
            darkTheme = darkTheme,
            onDarkThemeChange = { darkTheme = it }
        )
    }
}

@Composable
private fun DaymarkApp(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit
) {
    var destination by rememberSaveable { mutableStateOf(Destination.TODAY.name) }
    val habits = remember { mutableStateListOf<HabitItem>().apply { addAll(sampleHabits()) } }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    val current = Destination.entries.firstOrNull { it.name == destination } ?: Destination.TODAY

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                Destination.entries.filter { it.showInNavigation }.forEach { item ->
                    NavigationBarItem(
                        selected = current == item,
                        onClick = { destination = item.name },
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
                    text = { Text("New habit") },
                    containerColor = Forest,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(22.dp)
                )
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
        when (current) {
            Destination.TODAY -> TodayScreen(
                habits = habits,
                onToggleHabit = { id ->
                    val index = habits.indexOfFirst { it.id == id }
                    if (index >= 0) habits[index] = habits[index].copy(completed = !habits[index].completed)
                },
                onOpenSettings = { destination = Destination.SETTINGS.name },
                modifier = contentModifier
            )
            Destination.HABITS -> HabitsScreen(
                habits = habits,
                onToggleHabit = { id ->
                    val index = habits.indexOfFirst { it.id == id }
                    if (index >= 0) habits[index] = habits[index].copy(completed = !habits[index].completed)
                },
                modifier = contentModifier
            )
            Destination.CALENDAR -> CalendarScreen(modifier = contentModifier)
            Destination.INSIGHTS -> InsightsScreen(habits = habits, modifier = contentModifier)
            Destination.SETTINGS -> SettingsScreen(
                darkTheme = darkTheme,
                onDarkThemeChange = onDarkThemeChange,
                onBack = { destination = Destination.TODAY.name },
                modifier = contentModifier
            )
        }
    }

    if (showCreateDialog) {
        CreateHabitDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title ->
                habits.add(
                    HabitItem(
                        id = "habit-${System.currentTimeMillis()}",
                        title = title,
                        detail = "A small step, repeated often",
                        category = "Personal",
                        icon = Icons.Outlined.Checklist,
                        accent = Forest,
                        tint = Mint
                    )
                )
                showCreateDialog = false
                destination = Destination.HABITS.name
            }
        )
    }
}

@Composable
private fun CreateHabitDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("A habit worth keeping", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                Text("Start with something small and make it yours.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Habit name") },
                    placeholder = { Text("e.g. Read for 20 minutes") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(title.trim()) }, enabled = title.isNotBlank()) {
                Text("Create habit", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(30.dp)
    )
}

private fun sampleHabits(): List<HabitItem> = listOf(
    HabitItem("read", "Read 20 pages", "12 of 20 pages", "Mind", Icons.Outlined.MenuBook, Forest, Mint),
    HabitItem("walk", "Morning walk", "A little fresh air", "Body", Icons.Outlined.DirectionsWalk, Color(0xFF52798A), Sky, true),
    HabitItem("water", "Drink water", "5 of 8 glasses", "Body", Icons.Outlined.WaterDrop, Color(0xFF4B837B), Color(0xFFDDEFEA)),
    HabitItem("journal", "Write a few lines", "Clear your head", "Mind", Icons.Outlined.EditNote, Color(0xFF9A704F), Peach)
)
