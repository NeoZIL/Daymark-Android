package dev.neozil.daymark.ui.screens

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.neozil.daymark.ui.theme.DaymarkSpacing
import dev.neozil.daymark.ui.theme.LocalDaymarkGradients
import dev.neozil.daymark.core.*
import dev.neozil.daymark.data.ActivitySession
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    habits: List<HabitRecord>,
    todayTotals: Map<String, Int>,
    sleepSessions: List<SleepSession>,
    currentTimeMillis: Long,
    sleepGoalHours: Int = 8,
    napGoalMinutes: Int = 0,
    bedtimeGoal: String = "",
    wakeTimeGoal: String = "",
    sleepCountsTowardDailyGoal: Boolean = true,
    sleepCardCompact: Boolean = true,
    onSleepGoalChange: (Int) -> Unit = {},
    onNapGoalChange: (Int) -> Unit = {},
    onBedtimeGoalChange: (String) -> Unit = {},
    onWakeTimeGoalChange: (String) -> Unit = {},
    onSleepCountsTowardDailyGoalChange: (Boolean) -> Unit = {},
    onSleepCardCompactChange: (Boolean) -> Unit = {},
    activeSessions: Map<String, ActivitySession> = emptyMap(),
    appreciation: Appreciation? = null,
    onStartActivitySession: (String, String) -> Unit = { _, _ -> },
    onStopActivitySession: (String) -> Unit = {},
    onAddProgress: (String, Int) -> Unit,
    onUndoProgress: (String) -> Unit,
    onCustomProgress: (HabitRecord) -> Unit,
    onOpenHabit: (HabitRecord) -> Unit,
    onEditHabit: (HabitRecord) -> Unit = {},
    onOpenSettings: () -> Unit,
    onStartSleep: () -> Unit,
    onEndSleep: () -> Unit,
    onEditSleepSession: (SleepSession, Long, Long, SleepKind, (Boolean) -> Unit) -> Unit = { _, _, _, _, result -> result(false) },
    onAddSleepSession: (Long, Long, SleepKind, (Boolean) -> Unit) -> Unit = { _, _, _, result -> result(false) },
    onDeleteSleepSession: (SleepSession) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val motionEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val now = Instant.ofEpochMilli(currentTimeMillis).atZone(ZoneId.systemDefault())
    val today = now.toLocalDate()
    val dailyGoals = DailyGoalProgress.eligible(habits, today)
    val habitContributions = dailyGoals.map { habit ->
        DailyGoalContribution(
            id = habit.id,
            title = habit.title,
            progress = HabitProgress.progressRatio(todayTotals[habit.id] ?: 0, habit.target),
            accentColor = habit.accentColor
        )
    }
    val zone = ZoneId.systemDefault()
    val latestNightSessions = SleepTracking.latestNightSessions(sleepSessions, currentTimeMillis, zone)
    val latestNightWakeDate = latestNightSessions.lastOrNull()?.let { session ->
        Instant.ofEpochMilli(session.endAt ?: currentTimeMillis).atZone(zone).toLocalDate()
    }
    val nightMinutesForToday = if (sleepGoalHours > 0 && latestNightWakeDate != null) {
        latestNightSessions.sumOf { session ->
            SleepTracking.nightMinutesForWakeDate(session, latestNightWakeDate, zone, currentTimeMillis)
        }
    } else 0L
    val sleepRatio = if (sleepGoalHours > 0) {
        (nightMinutesForToday.toFloat() / (sleepGoalHours * 60f)).coerceIn(0f, 1f)
    } else 0f
    val todayNapMinutes = sleepSessions.filter {
        it.kind == SleepKind.NAP && SleepTracking.sessionDate(it, zone) == today
    }.sumOf { SleepTracking.durationMinutes(it, currentTimeMillis) }
    val napRatio = if (napGoalMinutes > 0) {
        (todayNapMinutes.toFloat() / napGoalMinutes).coerceIn(0f, 1f)
    } else 0f
    val sleepContributions = buildList {
        if (sleepGoalHours > 0 && sleepCountsTowardDailyGoal) {
            add(DailyGoalContribution("sleep", "Sleep", sleepRatio, 0xFFB95D83L))
        }
        if (napGoalMinutes > 0 && sleepCountsTowardDailyGoal) {
            add(DailyGoalContribution("naps", "Naps", napRatio, 0xFFC27B2DL))
        }
    }
    val contributions = habitContributions + sleepContributions
    val dailyStatus = DailyGoalProgress.evaluateContributions(contributions)
    val completed = dailyStatus.completedCount
    val progress = if (dailyStatus.eligibleCount == 0) 0f else dailyStatus.percent / 100f
    val greeting = when (now.hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Wind down"
    }
    val reached = dailyStatus.allReached
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = DaymarkSpacing.pageHorizontal)) {
        Spacer(Modifier.height(DaymarkSpacing.pageTop))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, "Settings") }
        }
        AnimatedVisibility(
            visible = appreciation != null,
            enter = if (motionEnabled) fadeIn() + scaleIn(initialScale = 0.92f) else EnterTransition.None,
            exit = if (motionEnabled) fadeOut() + scaleOut(targetScale = 0.96f) else ExitTransition.None
        ) {
            appreciation?.let { item ->
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(when (item.animation) {
                            "confetti", "confetti_drift", "soft_fireworks", "tiny_fireworks" -> "🎉"
                            "petals", "ribbon" -> "🌸"
                            "floating_stars", "star_burst", "twinkle", "sparkle", "soft_sparkles" -> "✨"
                            "pulse", "radiant_ring", "glow" -> "💫"
                            else -> "👏"
                        }, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(10.dp))
                        Text(item.message, style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Spacer(Modifier.height(17.dp))
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(if (reached) LocalDaymarkGradients.current.successHero else LocalDaymarkGradients.current.hero)
                .animateContentSize()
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
                    when {
                        dailyStatus.eligibleCount == 0 && habits.isEmpty() ->
                            "Add your first goal to get started."
                        dailyStatus.eligibleCount == 0 ->
                            "No daily goals scheduled for today."
                        habits.isEmpty() ->
                            "Sleep & rest is your active daily goal today."
                        dailyGoals.isEmpty() ->
                            "Sleep & rest is the only goal scheduled today."
                        else ->
                            completed.toString() + " of " + dailyStatus.eligibleCount + " goals completed today"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (reached) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(11.dp))
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.sectionLarge))
        Text("Progress by goal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        DailyContributionBar(contributions, Modifier.fillMaxWidth())
        if (contributions.isNotEmpty()) {
            Spacer(Modifier.height(7.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                contributions.forEach { contribution ->
                    Surface(
                        color = (contribution.accentColor?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary)
                            .copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            "${contribution.title} ${((contribution.progress.coerceIn(0f, 1f) * 100f) + 0.5f).toInt()}%",
                            Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.section))
        SleepTrackerCard(
            sessions = sleepSessions,
            nowMillis = currentTimeMillis,
            goalHours = sleepGoalHours,
            napGoalMinutes = napGoalMinutes,
            bedtimeGoal = bedtimeGoal,
            wakeTimeGoal = wakeTimeGoal,
            includeInDailyGoal = sleepCountsTowardDailyGoal,
            compactCard = sleepCardCompact,
            onStart = onStartSleep,
            onWake = onEndSleep,
            onEditSession = onEditSleepSession,
            onAddSession = onAddSleepSession,
            onDeleteSession = onDeleteSleepSession,
            onSaveSettings = { hours, naps, bedtime, wake, include, compact ->
                onSleepGoalChange(hours)
                onNapGoalChange(naps)
                onBedtimeGoalChange(bedtime)
                onWakeTimeGoalChange(wake)
                onSleepCountsTowardDailyGoalChange(include)
                onSleepCardCompactChange(compact)
            },
            onDensityChange = onSleepCardCompactChange
        )
        Spacer(Modifier.height(DaymarkSpacing.sectionLarge))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your widgets", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Tap to open · hold to edit", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(DaymarkSpacing.grid))
        if (habits.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("Start with one small habit", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Add Steps, Water or Workout as a daily widget. Sleep & rest has its own timer and saved history.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cellGap = 12.dp
                val containerWidth = maxWidth
                val cellWidth = (containerWidth - cellGap) / 2
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cellGap),
                    verticalArrangement = Arrangement.spacedBy(cellGap),
                    maxItemsInEachRow = 2
                ) {
                    habits.forEach { habit ->
                        val widthUnits = habit.widgetColumns.coerceIn(1, 2)
                        val heightUnits = if (
                            habit.kind == HabitKind.CHECK &&
                            widthUnits == 2 &&
                            habit.widgetRows == 0.5f
                        ) 0.5f else habit.widgetRows.coerceIn(1f, 2f)
                        val cardWidth = if (widthUnits == 2) containerWidth else cellWidth
                        val cardHeight = cellWidth * heightUnits
                        val total = todayTotals[habit.id] ?: 0
                        HabitProgressCard(
                            habit, total, activeSessions[habit.id],
                            { onAddProgress(habit.id, it) },
                            { onUndoProgress(habit.id) },
                            { onCustomProgress(habit) },
                            { onOpenHabit(habit) },
                            { onEditHabit(habit) },
                            { onStartActivitySession(habit.id, habit.title) },
                            { onStopActivitySession(habit.id) },
                            modifier = Modifier.width(cardWidth).height(cardHeight)
                        )
                    }
                }
            }
        }
        // Keep the final widget fully scrollable above the floating bottom
        // navigation pill and Android gesture area. This is content clearance,
        // not a change to widget sizing or the navigation's position.
        Spacer(
            Modifier.height(112.dp)
                .testTag("today-bottom-navigation-clearance")
        )
    }
}

@Composable
private fun DailyContributionBar(
    contributions: List<DailyGoalContribution>,
    modifier: Modifier = Modifier
) {
    if (contributions.isEmpty()) {
        LinearProgressIndicator(
            progress = { 0f },
            modifier = modifier.height(7.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            contributions.forEach { contribution ->
                LinearProgressIndicator(
                    progress = { contribution.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f).height(7.dp),
                    color = contribution.accentColor?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitProgressCard(
    habit: HabitRecord,
    total: Int,
    activeSession: ActivitySession?,
    onAdd: (Int) -> Unit,
    onUndo: () -> Unit,
    onCustom: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onStartSession: () -> Unit,
    onStopSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heightUnits = habit.widgetRows.coerceIn(0.5f, 2f)
    val isTickOncePill = habit.kind == HabitKind.CHECK &&
        habit.widgetColumns == 2 && heightUnits == 0.5f
    val compact = habit.widgetLayout != WidgetLayout.EXPRESSIVE || heightUnits <= 1f
    val minimal = habit.widgetLayout == WidgetLayout.MINIMAL
    val complete = habit.goalEnabled && HabitProgress.isComplete(total, habit.target)
    val ratio = if (habit.goalEnabled) HabitProgress.progressRatio(total, habit.target) else 0f
    val shape = if (isTickOncePill) CircleShape else when (habit.widgetLayout) {
        WidgetLayout.EXPRESSIVE -> MaterialTheme.shapes.extraLarge
        WidgetLayout.COMPACT -> MaterialTheme.shapes.large
        WidgetLayout.MINIMAL -> MaterialTheme.shapes.medium
    }
    val cardPadding = when (habit.widgetLayout) {
        WidgetLayout.EXPRESSIVE -> if (compact) 11.dp else 16.dp
        WidgetLayout.COMPACT -> 9.dp
        WidgetLayout.MINIMAL -> 8.dp
    }
    val iconSize = when (habit.widgetLayout) {
        WidgetLayout.EXPRESSIVE -> if (compact) 38.dp else 48.dp
        WidgetLayout.COMPACT -> 34.dp
        WidgetLayout.MINIMAL -> 28.dp
    }
    val cardContainer = when (habit.widgetLayout) {
        WidgetLayout.EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerLow
        WidgetLayout.COMPACT -> MaterialTheme.colorScheme.surfaceContainer
        WidgetLayout.MINIMAL -> MaterialTheme.colorScheme.surface
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = cardContainer),
        modifier = modifier.animateContentSize()
            .clip(shape)
            .then(if (minimal) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape) else Modifier)
            .combinedClickable(onClick = onOpen, onLongClick = onEdit)
    ) {
        if (isTickOncePill) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color(habit.tintColor),
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(iconFor(habit.iconKey), null, tint = Color(habit.accentColor), modifier = Modifier.size(19.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(habit.title, style = MaterialTheme.typography.titleSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(habit.category, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { onAdd(1) },
                    enabled = !complete,
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (complete) "Done" else "Check in")
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(cardPadding)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(habit.tintColor),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.size(iconSize)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                iconFor(habit.iconKey), null,
                                tint = Color(habit.accentColor),
                                modifier = Modifier.size(if (compact) 21.dp else 25.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            habit.title,
                            style = when (habit.widgetLayout) {
                                WidgetLayout.EXPRESSIVE -> MaterialTheme.typography.titleMedium
                                WidgetLayout.COMPACT -> MaterialTheme.typography.titleSmall
                                WidgetLayout.MINIMAL -> MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(habit.category, style = if (minimal) MaterialTheme.typography.labelSmall
                            else MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (habit.goalEnabled) {
                        HabitProgressIndicator(habit.progressStyle, ratio, complete, Color(habit.accentColor))
                    } else if (habit.trackingMode == TrackingMode.SESSION) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("TIME LOGGED", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val elapsedToday = total.coerceAtLeast(0).toLong() * 60_000L +
                                (activeSession?.durationMillis() ?: 0L)
                            Text(
                                formatElapsedDuration(elapsedToday),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(habit.accentColor)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(when (habit.widgetLayout) {
                    WidgetLayout.EXPRESSIVE -> if (compact) 7.dp else 13.dp
                    WidgetLayout.COMPACT -> 6.dp
                    WidgetLayout.MINIMAL -> 4.dp
                }))
                Column(Modifier.fillMaxWidth().weight(1f)) {
                    HabitCardValue(
                        habit, total, activeSession, onUndo,
                        Modifier.fillMaxWidth(), compact
                    )
                    if (habit.widgetLayout == WidgetLayout.EXPRESSIVE && heightUnits > 1f) {
                        Spacer(Modifier.height(10.dp))
                        HabitCardProgressBar(habit, ratio, Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.weight(1f))
                    HabitCardAction(
                        habit, complete, activeSession, onAdd, onCustom, onStartSession, onStopSession,
                        Modifier.fillMaxWidth(), compact
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitCardProgressBar(
    habit: HabitRecord,
    ratio: Float,
    modifier: Modifier = Modifier
) {
    if (habit.goalEnabled) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Daily progress", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text("${(ratio.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(habit.accentColor))
            }
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = Color(habit.accentColor),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        }
    }
}

@Composable
private fun HabitCardValue(
    habit: HabitRecord,
    total: Int,
    activeSession: ActivitySession?,
    onUndo: () -> Unit,
    modifier: Modifier,
    compact: Boolean
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (activeSession != null) {
            Column(Modifier.weight(1f)) {
                Text("Session active", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Text(
                    "Started " + Instant.ofEpochMilli(activeSession.startAt)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("h:mm a")) +
                        " · " + formatElapsedDuration(activeSession.durationMillis()) + " elapsed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(formatAmount(total, habit),
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(5.dp))
            if (habit.goalEnabled) {
                Text("of " + formatGoal(habit), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            } else {
                Text(habit.unit, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (total > 0) {
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onUndo, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Undo, "Undo last entry", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HabitCardAction(
    habit: HabitRecord,
    complete: Boolean,
    activeSession: ActivitySession?,
    onAdd: (Int) -> Unit,
    onCustom: () -> Unit,
    onStartSession: () -> Unit,
    onStopSession: () -> Unit,
    modifier: Modifier,
    compact: Boolean
) {
    when {
        habit.trackingMode == TrackingMode.SESSION -> {
            FilledTonalButton(
                onClick = if (activeSession == null) onStartSession else onStopSession,
                modifier = modifier.height(if (compact) 38.dp else 44.dp),
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)
            ) {
                Icon(if (activeSession == null) Icons.Outlined.PlayArrow else Icons.Outlined.Stop, null,
                    modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (activeSession == null) "Start session" else "Stop & save",
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        habit.kind == HabitKind.CHECK -> {
            FilledTonalButton(
                onClick = { onAdd(1) },
                modifier = modifier.height(if (compact) 38.dp else 44.dp),
                enabled = !complete,
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (complete) "Completed" else "Check in", maxLines = 1)
            }
        }
        else -> {
            val quickAdd = habit.quickAdds.firstOrNull()?.coerceAtLeast(1) ?: 1
            Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { onAdd(quickAdd) },
                    modifier = Modifier.weight(1f).height(if (compact) 38.dp else 44.dp),
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Add " + formatIncrement(quickAdd, habit), maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onCustom, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.Tune, "Custom amount")
                }
            }
        }
    }
}

@Composable
private fun HabitProgressIndicator(style: ProgressStyle, progress: Float, complete: Boolean, accent: Color) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f), label = "habit-progress")
    when (style) {
        ProgressStyle.DOTTED_RING -> GoalRing(animated, 54.dp, if (complete) "✓" else (animated * 100).toInt().toString() + "%", accent)
        ProgressStyle.BAR -> Column(Modifier.width(68.dp), horizontalAlignment = Alignment.End) {
            Text((animated * 100).toInt().toString() + "%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress = { animated }, modifier = Modifier.fillMaxWidth().height(6.dp))
        }
        ProgressStyle.NUMBER -> Text(if (complete) "Done" else (animated * 100).toInt().toString() + "%",
            style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
        ProgressStyle.BATTERY -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 45.dp, height = 23.dp)
                .border(1.dp, accent, RoundedCornerShape(5.dp)).padding(2.dp)) {
                Box(Modifier.fillMaxWidth(animated).fillMaxHeight().background(accent, RoundedCornerShape(3.dp)))
            }
            Box(Modifier.width(3.dp).height(9.dp).background(accent, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)))
        }
    }
}

@Composable
private fun SleepTrackerCard(
    sessions: List<SleepSession>,
    nowMillis: Long,
    goalHours: Int,
    napGoalMinutes: Int,
    bedtimeGoal: String,
    wakeTimeGoal: String,
    includeInDailyGoal: Boolean,
    compactCard: Boolean,
    onStart: () -> Unit,
    onWake: () -> Unit,
    onEditSession: (SleepSession, Long, Long, SleepKind, (Boolean) -> Unit) -> Unit,
    onAddSession: (Long, Long, SleepKind, (Boolean) -> Unit) -> Unit,
    onDeleteSession: (SleepSession) -> Unit,
    onSaveSettings: (Int, Int, String, String, Boolean, Boolean) -> Unit,
    onDensityChange: (Boolean) -> Unit
) {
    val zone = ZoneId.systemDefault()
    var editingSession by remember { mutableStateOf<SleepSession?>(null) }
    var addingSession by remember { mutableStateOf(false) }
    var editStartText by remember { mutableStateOf("") }
    var editEndText by remember { mutableStateOf("") }
    var editKind by remember { mutableStateOf(SleepKind.NIGHT_SLEEP) }
    var editError by remember { mutableStateOf<String?>(null) }
    var savingEdit by remember { mutableStateOf(false) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var showSettingsFirst by rememberSaveable { mutableStateOf(false) }

    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val today = now.toLocalDate()
    val active = sessions.firstOrNull { it.endAt == null }
    val nightSessions = SleepTracking.latestNightSessions(sessions, nowMillis, zone)
    val wakeSession = nightSessions.filter { it.endAt != null }.maxByOrNull { it.endAt ?: 0L }
    val firstNightSession = nightSessions.minByOrNull { it.startAt }
    val futureNightSession = sessions.filter {
        it.kind == SleepKind.NIGHT_SLEEP && it.endAt != null && it.endAt > nowMillis
    }.maxByOrNull { it.endAt ?: 0L }
    val lastNightRecordedMinutes = nightSessions.sumOf { SleepTracking.durationMinutes(it, nowMillis) }
    val todayNaps = sessions.filter {
        it.kind == SleepKind.NAP && SleepTracking.sessionDate(it, zone) == today
    }
    val napMinutes = todayNaps.sumOf { SleepTracking.durationMinutes(it, nowMillis) }
    val lastNap = todayNaps.maxByOrNull { it.endAt ?: it.startAt }
    val timeFormat = DateTimeFormatter.ofPattern("h:mm a")
    val nightRange = if (firstNightSession != null && wakeSession != null) {
        Instant.ofEpochMilli(firstNightSession.startAt).atZone(zone).format(timeFormat) + " – " +
            Instant.ofEpochMilli(wakeSession.endAt!!).atZone(zone).format(timeFormat)
    } else "No completed night session yet"

    fun beginAddPastSleep() {
        editingSession = null
        addingSession = true
        editStartText = Instant.ofEpochMilli(nowMillis - 8L * 60L * 60L * 1000L)
            .atZone(zone).format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm"))
        editEndText = Instant.ofEpochMilli(nowMillis)
            .atZone(zone).format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm"))
        editKind = SleepKind.NIGHT_SLEEP
        editError = null
        savingEdit = false
    }

    fun beginEditSession(session: SleepSession) {
        editingSession = session
        addingSession = false
        editStartText = Instant.ofEpochMilli(session.startAt).atZone(zone)
            .format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm"))
        editEndText = Instant.ofEpochMilli(session.endAt!!).atZone(zone)
            .format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm"))
        editKind = session.kind
        editError = null
        savingEdit = false
    }

    Card(
        onClick = {
            showSettingsFirst = false
            showDetails = true
        },
        shape = if (compactCard) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().animateContentSize()
            .testTag("sleep-density-card")
    ) {
        Column(Modifier.padding(if (compactCard) 13.dp else 17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.size(if (compactCard) 40.dp else 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Bedtime, null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(if (compactCard) 21.dp else 25.dp)
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Sleep & rest",
                        style = if (compactCard) MaterialTheme.typography.titleLarge
                            else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "Night sleep and daytime naps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                    )
                }
                IconButton(
                    onClick = {
                        showSettingsFirst = true
                        showDetails = true
                    },
                    modifier = Modifier.testTag("sleep-settings-button")
                ) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = "Sleep and rest settings",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SleepTimeTile(
                    "Last night",
                    durationLabel(lastNightRecordedMinutes),
                    nightRange,
                    Modifier.weight(1f)
                )
                SleepWakeSummaryTile(
                    wakeValue = wakeSession?.endAt?.let {
                        Instant.ofEpochMilli(it).atZone(zone).format(timeFormat)
                    } ?: "—",
                    wakeDetail = wakeSession?.endAt?.let {
                        Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
                            .format(DateTimeFormatter.ofPattern("d MMM"))
                    } ?: "No wake time saved",
                    sleepValue = firstNightSession?.let {
                        Instant.ofEpochMilli(it.startAt).atZone(zone).format(timeFormat)
                    } ?: "—",
                    sleepDetail = firstNightSession?.let {
                        Instant.ofEpochMilli(it.startAt).atZone(zone).toLocalDate()
                            .format(DateTimeFormatter.ofPattern("d MMM"))
                    } ?: "No sleep start saved",
                    modifier = Modifier.weight(1f)
                )
            }
            if (!compactCard) {
                Spacer(Modifier.height(13.dp))
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "Your sleep routine",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    val routineTargets = buildList {
                        if (bedtimeGoal.isNotBlank()) add("Bedtime $bedtimeGoal")
                        if (wakeTimeGoal.isNotBlank()) add("Wake-up $wakeTimeGoal")
                    }
                    Text(
                        if (routineTargets.isEmpty()) "Add bedtime and wake-up targets in Sleep settings."
                        else routineTargets.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                    )
                }
            }
            futureNightSession?.let { future ->
                val futureWake = Instant.ofEpochMilli(future.endAt!!).atZone(zone)
                Text(
                    "Future-dated sleep · " + futureWake.format(DateTimeFormatter.ofPattern("d MMM, h:mm a")) +
                        ". It isn't included in progress yet. Edit the history entry if this date is incorrect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (goalHours > 0) {
                Spacer(Modifier.height(if (compactCard) 10.dp else 17.dp))
                val wakeDate = nightSessions.lastOrNull()?.let {
                    Instant.ofEpochMilli(it.endAt ?: nowMillis).atZone(zone).toLocalDate()
                }
                val goalMinutes = goalHours * 60L
                val nightGoalMinutes = if (wakeDate == null) 0L else nightSessions.sumOf {
                    SleepTracking.nightMinutesForWakeDate(it, wakeDate, zone, nowMillis)
                }
                val ratio = (nightGoalMinutes.toFloat() / goalMinutes).coerceIn(0f, 1f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Sleep goal",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        durationLabel(lastNightRecordedMinutes) + " / " + goalHours + "h · " +
                            ((ratio * 100f) + 0.5f).toInt() + "%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.18f)
                )
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Sleep goal disabled",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }

            if (active != null) {
                Spacer(Modifier.height(DaymarkSpacing.grid))
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (active.kind == SleepKind.NIGHT_SLEEP) "Night sleep in progress" else "Nap in progress",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Started " + Instant.ofEpochMilli(active.startAt).atZone(zone).format(timeFormat) +
                                    " · " + durationLabel(SleepTracking.durationMinutes(active, nowMillis)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Outlined.Alarm, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(Modifier.height(if (compactCard) 9.dp else 17.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                SleepActionPill(
                    label = if (active == null) "Start sleep / nap" else "Wake up & save",
                    icon = if (active == null) Icons.Outlined.Bedtime else Icons.Outlined.Check,
                    onClick = if (active == null) onStart else onWake,
                    height = if (compactCard) 42.dp else 46.dp
                )
            }
            TextButton(
                onClick = ::beginAddPastSleep,
                modifier = Modifier.align(Alignment.End)
            ) { Text("Add past sleep") }

            Spacer(Modifier.height(if (compactCard) 10.dp else 18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Naps today",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.weight(1f))
                Text(
                    durationLabel(napMinutes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                "Last nap · " + (lastNap?.let {
                    durationLabel(SleepTracking.durationMinutes(it, nowMillis))
                } ?: "None yet"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
            )
            if (napGoalMinutes > 0) {
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Nap goal " + durationLabel(napMinutes) + " / " + durationLabel(napGoalMinutes.toLong()),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        (napMinutes.toFloat() / napGoalMinutes).coerceIn(0f, 1f)
                            .let { (it * 100).toInt().toString() + "%" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                LinearProgressIndicator(
                    progress = { (napMinutes.toFloat() / napGoalMinutes).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            val recent = sessions.filter {
                it.endAt != null && SleepTracking.durationMinutes(it, nowMillis) >= 1
            }.sortedByDescending { it.startAt }.take(if (compactCard) 1 else 3)
            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Recent sleep history",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.height(2.dp))
                recent.forEach { session ->
                    SleepHistorySummaryRow(session = session, zone = zone, timeFormat = timeFormat)
                }
            }
        }
    }

    if (showDetails) {
        SleepDetailsSheet(
            sessions = sessions,
            nowMillis = nowMillis,
            goalHours = goalHours,
            napGoalMinutes = napGoalMinutes,
            bedtimeGoal = bedtimeGoal,
            wakeTimeGoal = wakeTimeGoal,
            includeInDailyGoal = includeInDailyGoal,
            compactCard = compactCard,
            showSettingsFirst = showSettingsFirst,
            onDismiss = {
                showDetails = false
                showSettingsFirst = false
            },
            onStart = onStart,
            onWake = onWake,
            onAddPastSleep = {
                showDetails = false
                beginAddPastSleep()
            },
            onEditSession = { session ->
                showDetails = false
                beginEditSession(session)
            },
            onDeleteSession = { session ->
                showDetails = false
                onDeleteSession(session)
            },
            onSaveSettings = { hours, naps, bedtime, wake, include, compact ->
                onSaveSettings(hours, naps, bedtime, wake, include, compact)
                showDetails = false
                showSettingsFirst = false
            },
            onDensityChange = onDensityChange
        )
    }

    if (editingSession != null || addingSession) {
        val session = editingSession
        AlertDialog(
            onDismissRequest = { editingSession = null; addingSession = false },
            title = {
                Text(
                    if (session == null) "Add past sleep"
                    else "Edit " + if (session.kind == SleepKind.NIGHT_SLEEP) "night sleep" else "nap"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter local date and time as YYYY-MM-DD HH:mm. Night sleep is assigned to the wake-up date. Future wake-up times cannot be saved as completed sleep.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = editStartText,
                        onValueChange = { editStartText = it.take(16); editError = null },
                        label = { Text("Start") },
                        singleLine = true,
                        enabled = !savingEdit
                    )
                    OutlinedTextField(
                        value = editEndText,
                        onValueChange = { editEndText = it.take(16); editError = null },
                        label = { Text("End / wake time") },
                        singleLine = true,
                        enabled = !savingEdit
                    )
                    Text("Session type", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = editKind == SleepKind.NIGHT_SLEEP,
                            onClick = { editKind = SleepKind.NIGHT_SLEEP },
                            enabled = !savingEdit,
                            label = { Text("Night sleep") }
                        )
                        FilterChip(
                            selected = editKind == SleepKind.NAP,
                            onClick = { editKind = SleepKind.NAP },
                            enabled = !savingEdit,
                            label = { Text("Nap / rest") }
                        )
                    }
                    editError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
                        .withResolverStyle(ResolverStyle.STRICT)
                    val startAt = runCatching {
                        LocalDateTime.parse(editStartText.trim(), formatter).atZone(zone).toInstant().toEpochMilli()
                    }.getOrNull()
                    val endAt = runCatching {
                        LocalDateTime.parse(editEndText.trim(), formatter).atZone(zone).toInstant().toEpochMilli()
                    }.getOrNull()
                    when {
                        startAt == null || endAt == null ->
                            editError = "Enter valid local dates and times, for example 2026-12-25 23:15."
                        !SleepTracking.validCompletedInterval(startAt, endAt) ->
                            editError = "End time must be at least one minute after the start."
                        endAt > System.currentTimeMillis() ->
                            editError = "That wake-up time is in the future. Check the date; completed sleep must end by now."
                        else -> {
                            savingEdit = true
                            val complete: (Boolean) -> Unit = { saved ->
                                savingEdit = false
                                if (saved) {
                                    editingSession = null
                                    addingSession = false
                                } else {
                                    editError = "This session overlaps another record or could not be saved."
                                }
                            }
                            if (session == null) onAddSession(startAt, endAt, editKind, complete)
                            else onEditSession(session, startAt, endAt, editKind, complete)
                        }
                    }
                }, enabled = !savingEdit) {
                    Text(if (savingEdit) "Saving…" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSession = null; addingSession = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SleepActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    height: Dp
) {
    val gradients = LocalDaymarkGradients.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = Modifier.height(height).animateContentSize()
    ) {
        Row(
            Modifier.background(gradients.action, CircleShape)
                .padding(horizontal = 19.dp, vertical = 0.dp)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = gradients.actionContent,
                modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge,
                color = gradients.actionContent, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SleepHistorySummaryRow(
    session: SleepSession,
    zone: ZoneId,
    timeFormat: DateTimeFormatter
) {
    val date = SleepTracking.sessionDate(session, zone).format(DateTimeFormatter.ofPattern("d MMM"))
    val start = Instant.ofEpochMilli(session.startAt).atZone(zone).format(timeFormat)
    val end = Instant.ofEpochMilli(session.endAt!!).atZone(zone).format(timeFormat)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (session.kind == SleepKind.NIGHT_SLEEP) "Night sleep" else "Nap / rest",
            modifier = Modifier.weight(0.8f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "$date · $start – $end",
            modifier = Modifier.weight(1.2f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.76f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepDetailsSheet(
    sessions: List<SleepSession>,
    nowMillis: Long,
    goalHours: Int,
    napGoalMinutes: Int,
    bedtimeGoal: String,
    wakeTimeGoal: String,
    includeInDailyGoal: Boolean,
    compactCard: Boolean,
    showSettingsFirst: Boolean,
    onDismiss: () -> Unit,
    onStart: () -> Unit,
    onWake: () -> Unit,
    onAddPastSleep: () -> Unit,
    onEditSession: (SleepSession) -> Unit,
    onDeleteSession: (SleepSession) -> Unit,
    onSaveSettings: (Int, Int, String, String, Boolean, Boolean) -> Unit,
    onDensityChange: (Boolean) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val today = now.toLocalDate()
    val active = sessions.firstOrNull { it.endAt == null }
    val nightSessions = SleepTracking.latestNightSessions(sessions, nowMillis, zone)
    val wakeSession = nightSessions.filter { it.endAt != null }.maxByOrNull { it.endAt ?: 0L }
    val firstNightSession = nightSessions.minByOrNull { it.startAt }
    val futureNightSession = sessions.filter {
        it.kind == SleepKind.NIGHT_SLEEP && it.endAt != null && it.endAt > nowMillis
    }.maxByOrNull { it.endAt ?: 0L }
    val recordedMinutes = nightSessions.sumOf { SleepTracking.durationMinutes(it, nowMillis) }
    val wakeDate = nightSessions.lastOrNull()?.let {
        Instant.ofEpochMilli(it.endAt ?: nowMillis).atZone(zone).toLocalDate()
    }
    val goalMinutes = goalHours.coerceAtLeast(0) * 60L
    val nightGoalMinutes = if (wakeDate == null) 0L else nightSessions.sumOf {
        SleepTracking.nightMinutesForWakeDate(it, wakeDate, zone, nowMillis)
    }
    val goalRatio = if (goalMinutes == 0L) 0f else (nightGoalMinutes.toFloat() / goalMinutes).coerceIn(0f, 1f)
    val timeFormat = DateTimeFormatter.ofPattern("h:mm a")
    val nightRange = if (firstNightSession != null && wakeSession != null) {
        Instant.ofEpochMilli(firstNightSession.startAt).atZone(zone).format(timeFormat) + " – " +
            Instant.ofEpochMilli(wakeSession.endAt!!).atZone(zone).format(timeFormat)
    } else "No completed night session yet"
    val naps = sessions.filter {
        it.kind == SleepKind.NAP && SleepTracking.sessionDate(it, zone) == today
    }
    val napMinutes = naps.sumOf { SleepTracking.durationMinutes(it, nowMillis) }
    val allHistory = sessions.filter {
        it.endAt != null && SleepTracking.durationMinutes(it, nowMillis) >= 1
    }.sortedByDescending { it.startAt }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text("Sleep & rest", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Your sleep, naps and recovery",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            if (showSettingsFirst) {
                SleepSettingsSection(
                    goalHours = goalHours,
                    napGoalMinutes = napGoalMinutes,
                    bedtimeGoal = bedtimeGoal,
                    wakeTimeGoal = wakeTimeGoal,
                    includeInDailyGoal = includeInDailyGoal,
                    compactCard = compactCard,
                    onSave = onSaveSettings,
                    onDensityChange = onDensityChange
                )
            }

            Text("Last night", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SleepTimeTile("Duration", durationLabel(recordedMinutes), nightRange, Modifier.weight(1f))
                SleepWakeSummaryTile(
                    wakeValue = wakeSession?.endAt?.let {
                        Instant.ofEpochMilli(it).atZone(zone).format(timeFormat)
                    } ?: "—",
                    wakeDetail = wakeSession?.endAt?.let {
                        Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
                            .format(DateTimeFormatter.ofPattern("d MMM"))
                    } ?: "No wake time saved",
                    sleepValue = firstNightSession?.let {
                        Instant.ofEpochMilli(it.startAt).atZone(zone).format(timeFormat)
                    } ?: "—",
                    sleepDetail = firstNightSession?.let {
                        Instant.ofEpochMilli(it.startAt).atZone(zone).toLocalDate()
                            .format(DateTimeFormatter.ofPattern("d MMM"))
                    } ?: "No sleep start saved",
                    modifier = Modifier.weight(1f)
                )
            }
            futureNightSession?.let { future ->
                val futureWake = Instant.ofEpochMilli(future.endAt!!).atZone(zone)
                Text(
                    "Future-dated sleep · " + futureWake.format(DateTimeFormatter.ofPattern("d MMM, h:mm a")) +
                        ". It isn't included in progress yet. Edit the history entry if this date is incorrect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (goalHours > 0) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sleep goal", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    Text(
                        durationLabel(recordedMinutes) + " / " + goalHours + "h · " +
                            ((goalRatio * 100f) + 0.5f).toInt() + "%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { goalRatio },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(7.dp)
                )
            }

            if (active != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            if (active.kind == SleepKind.NIGHT_SLEEP) "Night sleep in progress" else "Nap in progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Started " + Instant.ofEpochMilli(active.startAt).atZone(zone).format(timeFormat) +
                                " · " + durationLabel(SleepTracking.durationMinutes(active, nowMillis)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = onWake,
                            modifier = Modifier.align(Alignment.Start),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Outlined.Check, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Wake up & save")
                        }
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onStart,
                    modifier = Modifier.padding(top = 12.dp).align(Alignment.Start),
                    shape = CircleShape
                ) {
                    Icon(Icons.Outlined.Bedtime, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Start sleep / nap")
                }
            }
            TextButton(onClick = onAddPastSleep, modifier = Modifier.align(Alignment.Start)) {
                Text("Add past sleep")
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Naps today", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(durationLabel(napMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                if (naps.isEmpty()) "No naps recorded today" else naps.size.toString() + " nap/rest sessions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (napGoalMinutes > 0) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Nap goal", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    Text(
                        durationLabel(napMinutes) + " / " + durationLabel(napGoalMinutes.toLong()),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { (napMinutes.toFloat() / napGoalMinutes).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 5.dp).height(6.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            Text("Recent sleep history", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (allHistory.isEmpty()) {
                Text("Completed sleep sessions will appear here.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                allHistory.forEach { session ->
                    val date = SleepTracking.sessionDate(session, zone).format(DateTimeFormatter.ofPattern("d MMM"))
                    val start = Instant.ofEpochMilli(session.startAt).atZone(zone).format(timeFormat)
                    val end = Instant.ofEpochMilli(session.endAt!!).atZone(zone).format(timeFormat)
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(
                            if (session.kind == SleepKind.NIGHT_SLEEP) "Night sleep" else "Nap / rest",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "$date · $start – $end",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onEditSession(session) }) {
                                Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit session")
                            }
                            TextButton(onClick = { onDeleteSession(session) }) {
                                Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete session", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }

            if (!showSettingsFirst) {
                SleepSettingsSection(
                    goalHours = goalHours,
                    napGoalMinutes = napGoalMinutes,
                    bedtimeGoal = bedtimeGoal,
                    wakeTimeGoal = wakeTimeGoal,
                    includeInDailyGoal = includeInDailyGoal,
                    compactCard = compactCard,
                    onSave = onSaveSettings,
                    onDensityChange = onDensityChange
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SleepSettingsSection(
    goalHours: Int,
    napGoalMinutes: Int,
    bedtimeGoal: String,
    wakeTimeGoal: String,
    includeInDailyGoal: Boolean,
    compactCard: Boolean,
    onSave: (Int, Int, String, String, Boolean, Boolean) -> Unit,
    onDensityChange: (Boolean) -> Unit
) {
    var goal by remember(goalHours) { mutableStateOf(goalHours.toFloat()) }
    var napGoal by remember(napGoalMinutes) { mutableStateOf(napGoalMinutes.toFloat()) }
    var bedtime by remember(bedtimeGoal) { mutableStateOf(bedtimeGoal) }
    var wakeTime by remember(wakeTimeGoal) { mutableStateOf(wakeTimeGoal) }
    var include by remember(includeInDailyGoal) { mutableStateOf(includeInDailyGoal) }
    val compact = compactCard
    var validationError by remember { mutableStateOf<String?>(null) }
    val timePattern = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sleep settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("Nightly sleep goal", style = MaterialTheme.typography.titleSmall)
            Text(if (goal.toInt() == 0) "Disabled" else "${goal.toInt()} hours",
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Slider(value = goal, onValueChange = { goal = it.toInt().toFloat() },
                valueRange = 0f..12f, steps = 11)
            Text("Daytime nap goal", style = MaterialTheme.typography.titleSmall)
            Text(if (napGoal.toInt() == 0) "Disabled" else durationLabel(napGoal.toLong()),
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Slider(value = napGoal, onValueChange = { napGoal = ((it / 5f).toInt() * 5).toFloat() },
                valueRange = 0f..240f, steps = 47)
            OutlinedTextField(
                value = bedtime,
                onValueChange = { bedtime = it.filter { c -> c.isDigit() || c == ':' }.take(5); validationError = null },
                modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Bedtime target · HH:mm") }
            )
            OutlinedTextField(
                value = wakeTime,
                onValueChange = { wakeTime = it.filter { c -> c.isDigit() || c == ':' }.take(5); validationError = null },
                modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Wake-up target · HH:mm") }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Include sleep in daily goal", style = MaterialTheme.typography.titleSmall)
                    Text("Sleep and nap progress contribute to Today's Progress.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = include,
                    onCheckedChange = { include = it },
                    enabled = goal.toInt() > 0 || napGoal.toInt() > 0
                )
            }
            Text("Sleep card density", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf(true, false).forEach { compactOption ->
                    val selected = compact == compactOption
                    Card(
                        onClick = { onDensityChange(compactOption) },
                        modifier = Modifier.weight(1f).testTag(
                            if (compactOption) "sleep-density-compact" else "sleep-density-comfortable"
                        ),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                if (compactOption) "Compact" else "Comfortable",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(if (compactOption) 2 else 3) { index ->
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                                        shape = MaterialTheme.shapes.extraSmall,
                                        modifier = Modifier.weight(1f)
                                            .height(if (compactOption) 12.dp else 18.dp)
                                    ) {}
                                }
                            }
                            Text(
                                if (compactOption) "Essential metrics, less space"
                                else "More context and breathing room",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Text(
                "Applied immediately: " + if (compact) "Compact" else "Comfortable",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("sleep-density-current")
            )
            Text(
                "Density changes take effect right away. Save settings stores goals and time targets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            validationError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val validBedtime = bedtime.isBlank() || timePattern.matches(bedtime)
                    val validWake = wakeTime.isBlank() || timePattern.matches(wakeTime)
                    if (!validBedtime || !validWake) {
                        validationError = "Enter times in 24-hour HH:mm format, for example 22:30."
                    } else {
                        onSave(
                            goal.toInt(),
                            napGoal.toInt(),
                            bedtime.trim(),
                            wakeTime.trim(),
                            include && (goal.toInt() > 0 || napGoal.toInt() > 0),
                            compact
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save settings") }
        }
    }
}

@Composable
private fun SleepWakeSummaryTile(
    wakeValue: String,
    wakeDetail: String,
    sleepValue: String,
    sleepDetail: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Slept yesterday",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Clip
                )
                Spacer(Modifier.height(2.dp))
                Text(sleepValue, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sleepDetail, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Wake-up",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 2
                )
                Spacer(Modifier.height(2.dp))
                Text(wakeValue, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(wakeDetail, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SleepTimeTile(title: String, value: String, detail: String? = null, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
        shape = MaterialTheme.shapes.large, modifier = modifier) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun formatElapsedDuration(durationMillis: Long): String {
    val totalMinutes = durationMillis.coerceAtLeast(0L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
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

private fun iconFor(key: String): androidx.compose.ui.graphics.vector.ImageVector = habitIcon(key)
