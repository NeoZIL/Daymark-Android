package dev.neozil.daymark.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.core.*
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TodayScreen(
    habits: List<HabitRecord>,
    todayTotals: Map<String, Int>,
    sleepSessions: List<SleepSession>,
    currentTimeMillis: Long,
    onAddProgress: (String, Int) -> Unit,
    onUndoProgress: (String) -> Unit,
    onCustomProgress: (HabitRecord) -> Unit,
    onOpenHabit: (HabitRecord) -> Unit,
    onOpenSettings: () -> Unit,
    onStartSleep: () -> Unit,
    onEndSleep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completed = HabitProgress.completedCount(todayTotals, habits)
    val progress = HabitProgress.ratio(todayTotals, habits)
    val now = Instant.ofEpochMilli(currentTimeMillis).atZone(ZoneId.systemDefault())
    val today = now.toLocalDate()
    val greeting = when (now.hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Wind down"
    }
    val reached = habits.isNotEmpty() && completed == habits.size
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, "Settings") }
        }
        Spacer(Modifier.height(17.dp))
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = if (reached)
                MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth().animateContentSize()
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GoalRing(
                    progress = progress,
                    size = 148.dp,
                    value = (progress * 100).toInt().toString() + "%",
                    color = if (reached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    track = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                    valueColor = if (reached) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    if (reached) "Daily goal reached!" else "Daily goal progress",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (reached) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (habits.isEmpty()) "Add your first goal to get started."
                    else completed.toString() + " of " + habits.size + " goals completed today",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (reached) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(11.dp))
                Surface(
                    color = (if (reached) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary).copy(alpha = 0.13f),
                    shape = CircleShape
                ) {
                    Text(
                        if (reached) "You're all caught up ✨"
                        else (habits.size - completed).coerceAtLeast(0).toString() + " left to go",
                        Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (reached) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Today's Progress", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(completed.toString() + " of " + habits.size + " goals reached",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text((progress * 100).toInt().toString() + "%",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(10.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your widgets", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Tap a goal for details · use + for quick progress", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                Text(completed.toString() + "/" + habits.size,
                    Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (habits.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("Start with one small habit", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Add Steps, Water or Workout as a daily widget. Sleep & rest has its own timer and history below.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else habits.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { habit ->
                    val total = todayTotals[habit.id] ?: 0
                    HabitProgressCard(habit, total,
                        { onAddProgress(habit.id, it) }, { onUndoProgress(habit.id) },
                        { onCustomProgress(habit) }, { onOpenHabit(habit) },
                        modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(12.dp))
        SleepTrackerCard(sleepSessions, currentTimeMillis, onStartSleep, onEndSleep)
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun GoalRing(
    progress: Float, size: Dp, value: String,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f), label = "goal-ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            // Dotted 270° goal arc: closer to the dashboard style in the user's reference.
            val dotCount = if (size >= 100.dp) 32 else 20
            val dotRadius = this.size.minDimension * 0.026f
            val orbitRadius = this.size.minDimension / 2f - dotRadius * 2.2f
            val activeDots = (animated * dotCount).toInt()
            for (index in 0 until dotCount) {
                val angle = Math.toRadians(135.0 + (270.0 / (dotCount - 1)) * index)
                val center = Offset(
                    x = this.size.width / 2f + cos(angle).toFloat() * orbitRadius,
                    y = this.size.height / 2f + sin(angle).toFloat() * orbitRadius
                )
                drawCircle(
                    color = if (index < activeDots) color else track,
                    radius = dotRadius,
                    center = center
                )
            }
        }
        Text(value, style = if (size >= 100.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun HabitProgressCard(
    habit: HabitRecord, total: Int, onAdd: (Int) -> Unit,
    onUndo: () -> Unit, onCustom: () -> Unit, onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val complete = HabitProgress.isComplete(total, habit.target)
    val ratio = HabitProgress.progressRatio(total, habit.target)
    Card(shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth().animateContentSize()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color(habit.tintColor), shape = MaterialTheme.shapes.large, modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(iconFor(habit.iconKey), null, tint = Color(habit.accentColor), modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(habit.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(habit.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GoalRing(ratio, 54.dp, if (complete) "✓" else (ratio * 100).toInt().toString() + "%",
                    if (complete) MaterialTheme.colorScheme.tertiary else Color(habit.accentColor))
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatAmount(total, habit), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Text("of " + formatGoal(habit), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                if (total > 0) IconButton(onClick = onUndo, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Undo, "Undo last entry", modifier = Modifier.size(19.dp))
                }
                if (complete) Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = CircleShape) {
                    Text("Goal met", Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
            Spacer(Modifier.height(10.dp))
            when (habit.kind) {
                HabitKind.CHECK -> FilledTonalButton(onClick = { onAdd(1) }, modifier = Modifier.fillMaxWidth(), enabled = !complete) {
                    Icon(Icons.Outlined.Check, null); Spacer(Modifier.width(7.dp))
                    Text(if (complete) "Completed today" else "Check in")
                }
                HabitKind.COUNT, HabitKind.AMOUNT -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val quickAdd = habit.quickAdds.firstOrNull() ?: 1
                        FilledTonalButton(
                            onClick = { onAdd(quickAdd) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(formatIncrement(quickAdd, habit), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = onCustom, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Outlined.Tune, "Custom amount")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepTrackerCard(
    sessions: List<SleepSession>, nowMillis: Long, onStart: () -> Unit, onWake: () -> Unit
) {
    val zone = ZoneId.systemDefault()
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val today = now.toLocalDate()
    val active = sessions.firstOrNull { it.endAt == null }
    val wakeSession = sessions.filter { it.kind == SleepKind.NIGHT_SLEEP && it.endAt != null }
        .filter { Instant.ofEpochMilli(it.endAt!!).atZone(zone).toLocalDate() == today }
        .maxByOrNull { it.endAt ?: 0L }
    val naps = sessions.filter { it.kind == SleepKind.NAP && it.endAt != null }
        .filter { SleepTracking.sessionDate(it, zone) == today }
        .sumOf { SleepTracking.durationMinutes(it, nowMillis) }
    val timeFormat = DateTimeFormatter.ofPattern("h:mm a")
    val bedtime = LocalTime.of(20, 0).format(timeFormat)
    val afterFive = now.toLocalTime() >= LocalTime.of(17, 0)

    Card(shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
                    shape = MaterialTheme.shapes.large, modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Bedtime, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Sleep & rest", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("Night sleep 8 PM–8 AM · daytime rests are naps", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                }
            }
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                SleepTimeTile("Wake-up today",
                    wakeSession?.endAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(timeFormat) } ?: "—",
                    modifier = Modifier.weight(1f))
                SleepTimeTile(if (afterFive) "Sleep tonight" else "Bedtime goal",
                    if (active != null) "In progress" else bedtime,
                    if (afterFive && active == null) "Night window opens at 8 PM" else null,
                    Modifier.weight(1f))
            }
            if (active != null) {
                Spacer(Modifier.height(12.dp))
                val elapsed = SleepTracking.durationMinutes(active, nowMillis)
                Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), shape = MaterialTheme.shapes.large) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (active.kind == SleepKind.NIGHT_SLEEP) "Night sleep in progress" else "Nap in progress",
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Started " + Instant.ofEpochMilli(active.startAt).atZone(zone).format(timeFormat) +
                                " · " + durationLabel(elapsed), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.Alarm, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                Spacer(Modifier.height(12.dp))
                Text(if (afterFive) "When you turn in, start a session. Daymark will save the time you wake up."
                    else "Check in when you rest. Daymark records the start time and saves the session when you wake.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f))
            }
            Spacer(Modifier.height(11.dp))
            FilledTonalButton(onClick = if (active == null) onStart else onWake, modifier = Modifier.fillMaxWidth()) {
                Icon(if (active == null) Icons.Outlined.Bedtime else Icons.Outlined.Check, null)
                Spacer(Modifier.width(8.dp)); Text(if (active == null) "Start sleep / nap" else "Wake up & save")
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Nap time today", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.weight(1f))
                Text(durationLabel(naps), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            wakeSession?.let {
                Spacer(Modifier.height(4.dp))
                Text("Last night: " + durationLabel(SleepTracking.durationMinutes(it, nowMillis)) +
                    " · woke at " + Instant.ofEpochMilli(it.endAt!!).atZone(zone).format(timeFormat),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f))
            }
            val recent = sessions.filter { it.endAt != null }.take(4)
            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(15.dp))
                Text("Recent sleep history", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.height(5.dp))
                recent.forEach { session ->
                    val date = SleepTracking.sessionDate(session, zone).format(DateTimeFormatter.ofPattern("d MMM"))
                    val start = Instant.ofEpochMilli(session.startAt).atZone(zone).format(timeFormat)
                    val end = Instant.ofEpochMilli(session.endAt!!).atZone(zone).format(timeFormat)
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (session.kind == SleepKind.NIGHT_SLEEP) "Night sleep" else "Nap / rest",
                            modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(date + " · " + start + " – " + end, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.76f))
                        Spacer(Modifier.width(8.dp))
                        Text(durationLabel(SleepTracking.durationMinutes(session, nowMillis)),
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepTimeTile(title: String, value: String, detail: String? = null, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
        shape = MaterialTheme.shapes.large, modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(3.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (detail != null) Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun durationLabel(minutes: Long): String {
    val safe = minutes.coerceAtLeast(0L)
    val hours = safe / 60
    val remainder = safe % 60
    return if (hours == 0L) remainder.toString() + "m" else hours.toString() + "h " + remainder + "m"
}

private fun formatAmount(value: Int, habit: HabitRecord): String = when (habit.kind) {
    HabitKind.CHECK -> if (value > 0) "Done" else "Not yet"
    HabitKind.COUNT -> value.toString()
    HabitKind.AMOUNT -> {
        if (habit.unit == "ml" && value >= 1000)
            java.lang.String.format(java.util.Locale.US, "%.2f", value / 1000f).trimEnd('0').trimEnd('.') + " L"
        else value.toString() + " " + habit.unit
    }
}

private fun formatGoal(habit: HabitRecord): String = when {
    habit.kind == HabitKind.CHECK -> "1 time"
    habit.kind == HabitKind.AMOUNT && habit.unit == "ml" && habit.target >= 1000 ->
        java.lang.String.format(java.util.Locale.US, "%.2f", habit.target / 1000f).trimEnd('0').trimEnd('.') + " L"
    else -> habit.target.toString() + " " + habit.unit
}

private fun formatIncrement(value: Int, habit: HabitRecord): String =
    if (habit.kind == HabitKind.AMOUNT && habit.unit == "ml" && value >= 1000) (value / 1000).toString() + " L"
    else if (habit.kind == HabitKind.AMOUNT) value.toString() + " " + habit.unit
    else value.toString()

private fun iconFor(key: String): androidx.compose.ui.graphics.vector.ImageVector = when (key) {
    "water" -> Icons.Outlined.WaterDrop
    "read" -> Icons.Outlined.MenuBook
    "move" -> Icons.Outlined.DirectionsWalk
    "mind" -> Icons.Outlined.SelfImprovement
    else -> Icons.Outlined.CheckCircle
}
