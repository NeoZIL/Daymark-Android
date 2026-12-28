package dev.neozil.daymark.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.neozil.daymark.core.AmountUnits
import dev.neozil.daymark.core.HabitDaySummary
import dev.neozil.daymark.core.HabitLog
import dev.neozil.daymark.core.HabitKind
import dev.neozil.daymark.core.HabitRecord
import dev.neozil.daymark.core.TrackingMode
import dev.neozil.daymark.core.WidgetLayout
import dev.neozil.daymark.core.ProgressStyle
import dev.neozil.daymark.core.MeasurementFrequency
import dev.neozil.daymark.core.HabitSymbolLibrary
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.Appreciation
import dev.neozil.daymark.core.AppreciationLibrary
import dev.neozil.daymark.data.ActivitySession
import dev.neozil.daymark.data.ActivitySessionStore
import dev.neozil.daymark.data.ActivitySessionProgressReconciler
import dev.neozil.daymark.data.LegacyRecordManagerRepository
import dev.neozil.daymark.data.WellnessStore
import dev.neozil.daymark.data.WellnessEntry
import dev.neozil.daymark.data.WellnessMetric
import dev.neozil.daymark.data.HabitStore
import dev.neozil.daymark.data.SleepStore
import dev.neozil.daymark.data.LegacyBackupManager
import dev.neozil.daymark.data.LegacyRestoreManager
import dev.neozil.daymark.data.room.DaymarkDatabaseProvider
import dev.neozil.daymark.data.room.LegacyImportSummary
import dev.neozil.daymark.data.room.LegacyRoomImporter
import dev.neozil.daymark.data.room.ManagedRecordItem
import dev.neozil.daymark.data.room.ManagedRecordEdit
import dev.neozil.daymark.ui.screens.ActivityCentreItem
import dev.neozil.daymark.ui.screens.buildActivityCentreItems
import dev.neozil.daymark.ui.screens.CalendarScreen
import dev.neozil.daymark.ui.screens.HabitsScreen
import dev.neozil.daymark.ui.screens.HabitDetailScreen
import dev.neozil.daymark.ui.screens.InsightsScreen
import dev.neozil.daymark.ui.screens.SettingsScreen
import dev.neozil.daymark.ui.screens.TodayScreen
import dev.neozil.daymark.ui.screens.habitIcon
import dev.neozil.daymark.ui.theme.DaymarkTheme
import dev.neozil.daymark.ui.theme.ThemeAppearance
import dev.neozil.daymark.ui.theme.ThemeMode
import dev.neozil.daymark.ui.theme.ThemeGradientDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private enum class Destination(val label: String, val icon: ImageVector, val visible: Boolean = true) {
    TODAY("Today", Icons.Outlined.Home),
    HABITS("Habits", Icons.Outlined.CheckCircle),
    CALENDAR("History", Icons.Outlined.CalendarMonth),
    INSIGHTS("Insights", Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Outlined.Settings, visible = false),
    HABIT_DETAIL("Habit details", Icons.Outlined.CheckCircle, visible = false)
}

private data class ProgressUndoCandidate(
    val logId: Long,
    val habitTitle: String,
    val amount: Int
)

private enum class SavedRecordUndoType { SLEEP_SESSION, WELLNESS_ENTRY, ACTIVITY_SESSION }

private data class SavedRecordUndoCandidate(
    val type: SavedRecordUndoType,
    val recordId: String,
    val summary: String
)

private data class RecordSaveReceipt(
    val committed: Boolean,
    val undoCandidate: SavedRecordUndoCandidate? = null
)

private data class RecordSaveOutcome(
    val committed: Boolean,
    val undoCandidate: SavedRecordUndoCandidate?,
    val refreshFailed: Boolean
)

private fun themeAppearanceFromPreferences(preferences: android.content.SharedPreferences): ThemeAppearance =
    ThemeAppearance(
        presetId = preferences.getString("theme_preset", "daymark") ?: "daymark",
        mode = ThemeMode.fromKey(preferences.getString("theme_mode", "gradient") ?: "gradient"),
        intensity = preferences.getFloat("theme_intensity", 0.36f),
        gradientDirection = ThemeGradientDirection.fromKey(
            preferences.getString("theme_gradient_direction", "diagonal") ?: "diagonal"
        ),
        customName = preferences.getString("theme_custom_name", "My palette") ?: "My palette",
        customPrimary = preferences.getString("theme_custom_primary", "#5055C8") ?: "#5055C8",
        customSecondary = preferences.getString("theme_custom_secondary", "#B94F83") ?: "#B94F83",
        customAccent = preferences.getString("theme_custom_accent", "#B66C20") ?: "#B66C20"
    )

@Composable
fun DaymarkRoot(isForeground: Boolean) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val preferences = remember(context) {
        context.getSharedPreferences("daymark_preferences", 0)
    }
    var darkTheme by rememberSaveable { mutableStateOf(preferences.getBoolean("appearance_dark", systemDarkTheme)) }
    var appearance by remember { mutableStateOf(themeAppearanceFromPreferences(preferences)) }
    var restoreRecoveryComplete by remember(context) { mutableStateOf(false) }
    var restoreRecoveryError by remember(context) { mutableStateOf<String?>(null) }
    LaunchedEffect(context) {
        try {
            withContext(Dispatchers.IO) {
                LegacyRestoreManager.recoverInterruptedRestore(context)
            }
            darkTheme = preferences.getBoolean("appearance_dark", systemDarkTheme)
            appearance = themeAppearanceFromPreferences(preferences)
            restoreRecoveryComplete = true
        } catch (error: Exception) {
            restoreRecoveryError = error.message ?: "Unknown recovery error"
        }
    }
    DaymarkTheme(darkTheme = darkTheme, appearance = appearance) {
        when {
            !restoreRecoveryComplete -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Checking Daymark data safety…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            restoreRecoveryError != null -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text("Data recovery needs attention", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    restoreRecoveryError ?: "Daymark could not recover its previous data.",
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Daymark has blocked database startup to protect your records. Keep the app data intact and contact support before clearing storage or uninstalling.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> DaymarkApp(
                isForeground = isForeground,
                darkTheme = darkTheme,
                onDarkThemeChange = { enabled ->
                    darkTheme = enabled
                    preferences.edit().putBoolean("appearance_dark", enabled).apply()
                },
                themeAppearance = appearance,
                onThemeAppearanceChange = { updated ->
                    appearance = updated
                    preferences.edit()
                        .putString("theme_preset", updated.presetId)
                        .putString("theme_mode", updated.mode.key)
                        .putFloat("theme_intensity", updated.intensity)
                        .putString("theme_gradient_direction", updated.gradientDirection.key)
                        .putString("theme_custom_name", updated.customName)
                        .putString("theme_custom_primary", updated.customPrimary)
                        .putString("theme_custom_secondary", updated.customSecondary)
                        .putString("theme_custom_accent", updated.customAccent)
                        .apply()
                },
                onPreferencesRestored = {
                    darkTheme = preferences.getBoolean("appearance_dark", systemDarkTheme)
                    appearance = themeAppearanceFromPreferences(preferences)
                },
                onRecoveryBlocked = { message ->
                    restoreRecoveryError = message
                    restoreRecoveryComplete = false
                }
            )
        }
    }
}

@Composable
private fun DaymarkApp(
    isForeground: Boolean,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    themeAppearance: ThemeAppearance,
    onThemeAppearanceChange: (ThemeAppearance) -> Unit,
    onPreferencesRestored: () -> Unit,
    onRecoveryBlocked: (String) -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { HabitStore(context.applicationContext) }
    val sleepStore = remember(context) { SleepStore(context.applicationContext) }
    val activitySessionStore = remember(context) { ActivitySessionStore(context.applicationContext) }
    val wellnessStore = remember(context) { WellnessStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val dataMutex = remember { Mutex() }
    val snackbarHostState = remember { SnackbarHostState() }
    val activityProgressReconciler = remember(activitySessionStore, store) {
        ActivitySessionProgressReconciler(activitySessionStore, store)
    }
    val recordManagerRepository = remember(store, sleepStore, activitySessionStore, wellnessStore, activityProgressReconciler) {
        LegacyRecordManagerRepository(
            store, sleepStore, activitySessionStore, wellnessStore, activityProgressReconciler
        )
    }
    val today = LocalDate.now()
    val todayKey = today.toString()
    var destinationName by rememberSaveable { mutableStateOf(Destination.TODAY.name) }
    var previousDestinationName by rememberSaveable { mutableStateOf(Destination.TODAY.name) }
    var selectedHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var habits by remember { mutableStateOf<List<HabitRecord>>(emptyList()) }
    var archivedHabits by remember { mutableStateOf<List<HabitRecord>>(emptyList()) }
    var todayTotals by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var history by remember { mutableStateOf<List<HabitDaySummary>>(emptyList()) }
    var activityCentreHabitLogs by remember { mutableStateOf<List<HabitLog>>(emptyList()) }
    var activityCentreSleepSessions by remember { mutableStateOf<List<SleepSession>>(emptyList()) }
    var activityCentreActivitySessions by remember { mutableStateOf<List<ActivitySession>>(emptyList()) }
    var activityCentreCalories by remember { mutableStateOf<List<WellnessEntry>>(emptyList()) }
    var activityCentreWeights by remember { mutableStateOf<List<WellnessEntry>>(emptyList()) }
    var managedRecords by remember { mutableStateOf<List<ManagedRecordItem>>(emptyList()) }
    var sleepSessions by remember { mutableStateOf<List<SleepSession>>(emptyList()) }
    var activitySessions by remember { mutableStateOf<List<ActivitySession>>(emptyList()) }
    var calorieEntries by remember { mutableStateOf<List<WellnessEntry>>(emptyList()) }
    var weightEntries by remember { mutableStateOf<List<WellnessEntry>>(emptyList()) }
    var appreciation by remember { mutableStateOf<Appreciation?>(null) }
    var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var sleepGoalHours by rememberSaveable { mutableStateOf(8) }
    var napGoalMinutes by rememberSaveable { mutableStateOf(0) }
    var bedtimeGoal by rememberSaveable { mutableStateOf("") }
    var wakeTimeGoal by rememberSaveable { mutableStateOf("") }
    var sleepCountsTowardDailyGoal by rememberSaveable { mutableStateOf(true) }
    var sleepCardCompact by rememberSaveable { mutableStateOf(true) }
    var calorieGoalKcal by rememberSaveable { mutableStateOf(0) }
    var showCaloriesInInsights by rememberSaveable { mutableStateOf(true) }
    var showWeightInInsights by rememberSaveable { mutableStateOf(true) }
    var weightRangeDays by rememberSaveable { mutableStateOf(30) }
    val preferences = remember(context) { context.getSharedPreferences("daymark_preferences", 0) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitRecord?>(null) }
    var deleteCandidate by remember { mutableStateOf<HabitRecord?>(null) }
    var progressUndoCandidate by remember { mutableStateOf<ProgressUndoCandidate?>(null) }
    var savedRecordUndoCandidate by remember { mutableStateOf<SavedRecordUndoCandidate?>(null) }
    var sleepDeleteCandidate by remember { mutableStateOf<SleepSession?>(null) }
    var customHabit by remember { mutableStateOf<HabitRecord?>(null) }

    suspend fun refreshAll() {
        val reconciliation = withContext(Dispatchers.IO) {
            activityProgressReconciler.reconcilePending()
        }
        if (reconciliation.failedCount > 0) {
            android.util.Log.w(
                "Daymark",
                "${reconciliation.failedCount} timed-session progress handoff(s) remain pending and will be retried."
            )
        }
        val activeAndArchived = withContext(Dispatchers.IO) {
            val all = store.getHabits(includeArchived = true)
            all.filterNot { it.archived } to all.filter { it.archived }
        }
        habits = activeAndArchived.first
        archivedHabits = activeAndArchived.second
        managedRecords = withContext(Dispatchers.IO) {
            recordManagerRepository.getRecords(activeAndArchived.first + activeAndArchived.second)
        }
        todayTotals = withContext(Dispatchers.IO) { store.getTotalsForDate(todayKey) }
        history = withContext(Dispatchers.IO) {
            store.getHistory(today.minusYears(10).toString(), today.toString())
        }
        activityCentreHabitLogs = withContext(Dispatchers.IO) {
            store.getLogsForRange("0001-01-01", "9999-12-31", limit = Int.MAX_VALUE)
        }
        activityCentreSleepSessions = withContext(Dispatchers.IO) {
            sleepStore.getSessions(limit = Int.MAX_VALUE)
        }
        activityCentreActivitySessions = withContext(Dispatchers.IO) {
            activitySessionStore.getSessions(limit = Int.MAX_VALUE)
        }
        activityCentreCalories = withContext(Dispatchers.IO) { wellnessStore.getEntries(WellnessMetric.CALORIE_INTAKE) }
        activityCentreWeights = withContext(Dispatchers.IO) { wellnessStore.getEntries(WellnessMetric.BODY_WEIGHT) }
        sleepSessions = withContext(Dispatchers.IO) { sleepStore.getSessions().filter { it.included } }
        activitySessions = withContext(Dispatchers.IO) { activitySessionStore.getSessions().filter { it.included } }
        calorieEntries = withContext(Dispatchers.IO) {
            wellnessStore.getEntries(WellnessMetric.CALORIE_INTAKE, today.minusDays(30).toString(), todayKey)
                .filter { it.included }
        }
        weightEntries = withContext(Dispatchers.IO) {
            wellnessStore.getEntries(WellnessMetric.BODY_WEIGHT, today.minusDays(365).toString(), todayKey)
                .filter { it.included }
        }
    }

    suspend fun persistRecord(
        save: suspend () -> RecordSaveReceipt
    ): RecordSaveOutcome {
        var committed = false
        var candidate: SavedRecordUndoCandidate? = null
        var refreshFailed = false
        var saveFailed = false
        try {
            dataMutex.withLock {
                val receipt = save()
                committed = receipt.committed
                candidate = receipt.undoCandidate
                if (committed) {
                    try {
                        refreshAll()
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        refreshFailed = true
                    }
                }
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            if (committed) refreshFailed = true else saveFailed = true
        }

        if (committed) {
            // Every newer successful mutation replaces an older pending Undo action.
            progressUndoCandidate = null
            savedRecordUndoCandidate = null
            snackbarHostState.currentSnackbarData?.dismiss()
        } else if (saveFailed) {
            snackbarHostState.showSnackbar(
                message = "Daymark couldn't save that entry. No Undo action was created.",
                withDismissAction = true
            )
        }
        return RecordSaveOutcome(committed, candidate, refreshFailed)
    }

    suspend fun offerSavedRecordUndo(outcome: RecordSaveOutcome) {
        if (!outcome.committed) return
        val candidate = outcome.undoCandidate
        if (candidate == null) {
            if (outcome.refreshFailed) {
                snackbarHostState.showSnackbar(
                    message = "Saved, but Daymark couldn't refresh the screen. Reopen the app before retrying.",
                    withDismissAction = true
                )
            }
            return
        }
        val result = withTimeoutOrNull(8_000L) {
            snackbarHostState.showSnackbar(
                message = if (outcome.refreshFailed) {
                    "${candidate.summary} · refresh failed"
                } else {
                    candidate.summary
                },
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Indefinite
            )
        }
        if (result == SnackbarResult.ActionPerformed) {
            savedRecordUndoCandidate = candidate
        }
    }

    LaunchedEffect(store, todayKey) { dataMutex.withLock { refreshAll() } }
    LaunchedEffect(preferences) {
        sleepGoalHours = preferences.getInt("sleep_goal_hours", 8).coerceIn(0, 12)
        napGoalMinutes = preferences.getInt("nap_goal_minutes", 0).coerceIn(0, 240)
        bedtimeGoal = preferences.getString("bedtime_goal", "").orEmpty()
        wakeTimeGoal = preferences.getString("wake_time_goal", "").orEmpty()
        sleepCountsTowardDailyGoal = preferences.getBoolean("sleep_daily_goal", true)
        sleepCardCompact = preferences.getBoolean("sleep_card_compact", true)
        calorieGoalKcal = preferences.getInt("calorie_goal_kcal", 0).coerceIn(0, 6000)
        showCaloriesInInsights = preferences.getBoolean("insights_show_calories", true)
        showWeightInInsights = preferences.getBoolean("insights_show_weight", true)
        weightRangeDays = preferences.getInt("weight_range_days", 30).let { if (it in listOf(7, 30, 90)) it else 30 }
    }
    LaunchedEffect(appreciation) {
        appreciation?.let { message ->
            delay(AppreciationLibrary.durationMillis(message.message))
            appreciation = null
        }
    }

    // The saved session timestamps remain the source of truth. Refresh only while
    // the Activity is resumed, and only poll while a sleep/activity session is active.
    // Returning to the foreground always recalculates elapsed time immediately.
    LaunchedEffect(isForeground, activitySessions, sleepSessions) {
        if (isForeground) {
            currentTimeMillis = System.currentTimeMillis()
            val hasActiveSession = activitySessions.any { it.endAt == null } ||
                sleepSessions.any { it.endAt == null }
            if (hasActiveSession) {
                while (true) {
                    delay(30_000L)
                    currentTimeMillis = System.currentTimeMillis()
                }
            }
        }
    }

    fun refreshAfter(
        afterCommit: () -> Unit = {},
        change: suspend () -> Unit
    ) {
        scope.launch {
            var writeCommitted = false
            try {
                dataMutex.withLock {
                    change()
                    writeCommitted = true
                    // The data mutation is committed. Apply dialog/route/celebration
                    // state now so a refresh failure cannot invite a duplicate save.
                    afterCommit()
                    refreshAll()
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                val message = if (writeCommitted) {
                    "Saved, but Daymark couldn't refresh the screen. Reopen the app before retrying."
                } else {
                    "Daymark couldn't complete that save. Your existing records have been retained; please retry."
                }
                snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "Dismiss",
                    withDismissAction = true
                )
            }
        }
    }

    val current = Destination.entries.firstOrNull { it.name == destinationName } ?: Destination.TODAY

    val primaryDestinations = remember { Destination.entries.filter { it.visible } }
    val currentPrimaryIndex = primaryDestinations.indexOf(current)
    val pagerState = rememberPagerState(initialPage = currentPrimaryIndex.coerceAtLeast(0)) {
        primaryDestinations.size
    }

    LaunchedEffect(currentPrimaryIndex) {
        if (currentPrimaryIndex >= 0 && pagerState.currentPage != currentPrimaryIndex) {
            pagerState.animateScrollToPage(currentPrimaryIndex)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settledPage ->
            val destination = primaryDestinations.getOrNull(settledPage)
            val activeRoute = Destination.entries.firstOrNull { it.name == destinationName }
            if (destination != null && activeRoute?.visible == true && destinationName != destination.name) {
                destinationName = destination.name
                previousDestinationName = destination.name
            }
        }
    }
    BackHandler(enabled = current != Destination.TODAY || showCreateDialog || editingHabit != null || deleteCandidate != null || progressUndoCandidate != null || savedRecordUndoCandidate != null || customHabit != null || sleepDeleteCandidate != null) {
        when {
            savedRecordUndoCandidate != null -> savedRecordUndoCandidate = null
            progressUndoCandidate != null -> progressUndoCandidate = null
            sleepDeleteCandidate != null -> sleepDeleteCandidate = null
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
        val habit = habits.firstOrNull { it.id == id }
        val before = todayTotals[id] ?: 0
        val after = before + amount
        val reachedGoal = habit != null && habit.goalEnabled && before < habit.target && after >= habit.target
        scope.launch {
            var insertedLogId: Long? = null
            var committed = false
            var refreshFailed = false
            try {
                dataMutex.withLock {
                    insertedLogId = withContext(Dispatchers.IO) { store.addLog(id, todayKey, amount) }
                    committed = true
                    if (reachedGoal) appreciation = AppreciationLibrary.entries().random()
                    try {
                        refreshAll()
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        refreshFailed = true
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (!committed) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = "Daymark couldn't save that progress entry. Your existing records were kept.",
                        actionLabel = "Dismiss",
                        withDismissAction = true
                    )
                    return@launch
                }
                refreshFailed = true
            }

            val savedId = insertedLogId ?: return@launch
            // A new successful save replaces the previous Undo window and any older confirmation.
            progressUndoCandidate = null
            savedRecordUndoCandidate = null
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = withTimeoutOrNull(8_000L) {
                snackbarHostState.showSnackbar(
                    message = if (refreshFailed) "Progress saved, but the screen couldn't refresh" else "Progress saved",
                    actionLabel = "Undo",
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
            }
            if (result == SnackbarResult.ActionPerformed) {
                progressUndoCandidate = ProgressUndoCandidate(
                    logId = savedId,
                    habitTitle = habit?.title ?: "habit",
                    amount = amount
                )
            }
        }
    }
    val activeSessions = activitySessions.filter { it.endAt == null }.associateBy { it.habitId }
    val onStartActivitySession: (String, String) -> Unit = { id, type ->
        refreshAfter { withContext(Dispatchers.IO) { activitySessionStore.startSession(id, type) } }
    }
    val onStopActivitySession: (String) -> Unit = { habitId ->
        scope.launch {
            val finishedAt = System.currentTimeMillis()
            val outcome = persistRecord {
                val activeSession = withContext(Dispatchers.IO) {
                    activitySessionStore.getSessions(habitId, Int.MAX_VALUE)
                        .firstOrNull { it.endAt == null }
                }
                if (activeSession == null) {
                    RecordSaveReceipt(committed = false)
                } else {
                    // Completion and its durable progress handoff commit together. The
                    // exact session ID is retained so Undo can remove only this session
                    // and its linked progress contribution, even after a later session.
                    val completed = withContext(Dispatchers.IO) {
                        activitySessionStore.finishSession(habitId, finishedAt)
                    }
                    if (!completed) {
                        RecordSaveReceipt(committed = false)
                    } else {
                        val minutes = ((finishedAt - activeSession.startAt).coerceAtLeast(0L) / 60_000L)
                        val label = habits.firstOrNull { it.id == habitId }?.title
                            ?.takeIf { it.isNotBlank() } ?: activeSession.type
                        RecordSaveReceipt(
                            committed = true,
                            undoCandidate = SavedRecordUndoCandidate(
                                type = SavedRecordUndoType.ACTIVITY_SESSION,
                                recordId = activeSession.id,
                                summary = "$label · $minutes min saved"
                            )
                        )
                    }
                }
            }
            offerSavedRecordUndo(outcome)
        }
    }
    val onUndoProgress: (String) -> Unit = { id ->
        scope.launch {
            val latestEntry = withContext(Dispatchers.IO) {
                store.getLogsForDate(todayKey).firstOrNull { it.habitId == id }
            }
            if (latestEntry == null) {
                snackbarHostState.showSnackbar(
                    message = "There is no progress entry for this habit today.",
                    withDismissAction = true
                )
            } else {
                snackbarHostState.currentSnackbarData?.dismiss()
                progressUndoCandidate = ProgressUndoCandidate(
                    logId = latestEntry.id,
                    habitTitle = habits.firstOrNull { it.id == id }?.title ?: "habit",
                    amount = latestEntry.amount
                )
            }
        }
    }
    val onStartSleep: () -> Unit = {
        refreshAfter { withContext(Dispatchers.IO) { sleepStore.startSession(System.currentTimeMillis()) } }
    }
    val onEndSleep: () -> Unit = {
        refreshAfter { withContext(Dispatchers.IO) { sleepStore.finishActiveSession(System.currentTimeMillis()) } }
    }
    val onEditSleepSession: (SleepSession, Long, Long, SleepKind, (Boolean) -> Unit) -> Unit =
        { session, startAt, endAt, kind, onResult ->
            scope.launch {
                dataMutex.withLock {
                    val saved = runCatching {
                        withContext(Dispatchers.IO) {
                            sleepStore.editSession(session.id, startAt, endAt, kind)
                        }
                    }.getOrDefault(false)
                    if (saved) runCatching { refreshAll() }
                    onResult(saved)
                }
            }
        }
    val onAddSleepSession: (Long, Long, SleepKind, (Boolean) -> Unit) -> Unit =
        { startAt, endAt, kind, onResult ->
            scope.launch {
                val outcome = persistRecord {
                    val insertedId = withContext(Dispatchers.IO) {
                        sleepStore.addCompletedSession(startAt, endAt, kind)
                    }
                    if (insertedId == null) {
                        RecordSaveReceipt(committed = false)
                    } else {
                        val minutes = (endAt - startAt).coerceAtLeast(0L) / 60_000L
                        val typeLabel = if (kind == SleepKind.NIGHT_SLEEP) "Night sleep" else "Nap / rest"
                        RecordSaveReceipt(
                            committed = true,
                            undoCandidate = SavedRecordUndoCandidate(
                                type = SavedRecordUndoType.SLEEP_SESSION,
                                recordId = insertedId.toString(),
                                summary = "$typeLabel · $minutes min saved"
                            )
                        )
                    }
                }
                onResult(outcome.committed)
                offerSavedRecordUndo(outcome)
            }
        }
    val onDeleteSleepSession: (SleepSession) -> Unit = { session ->
        sleepDeleteCandidate = session
    }
    val activityCentreItems = remember(
        habits,
        archivedHabits,
        activityCentreHabitLogs,
        activityCentreSleepSessions,
        activityCentreActivitySessions,
        activityCentreCalories,
        activityCentreWeights,
        currentTimeMillis
    ) {
        buildActivityCentreItems(
            habits = habits + archivedHabits,
            habitLogs = activityCentreHabitLogs,
            sleepSessions = activityCentreSleepSessions,
            activitySessions = activityCentreActivitySessions,
            calorieEntries = activityCentreCalories,
            weightEntries = activityCentreWeights,
            now = currentTimeMillis
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            // This full-width wrapper is deliberately transparent. It only
            // positions the floating controls above the gesture-navigation inset.
            Column(
                modifier = Modifier.fillMaxWidth()
                    .testTag("floating-navigation-clear-area")
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (current == Destination.HABITS) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        FilledTonalButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.padding(bottom = 8.dp).height(44.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("New habit", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Only this capsule paints a surface. The elevation shadow follows
                // CircleShape; no full-width rectangular Surface exists behind it.
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .height(66.dp)
                        .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("floating-navigation-pill")
                ) {
                    val destinations = primaryDestinations
                    val selectedIndex = pagerState.targetPage.coerceIn(0, destinations.lastIndex)
                    BoxWithConstraints(
                        Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 5.dp)
                    ) {
                        val itemWidth = maxWidth / destinations.size
                        val pagerPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                            .coerceIn(0f, destinations.lastIndex.toFloat())
                        val pillOffset = itemWidth * pagerPosition
                        Box(
                            modifier = Modifier.offset(x = pillOffset)
                                .width(itemWidth)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("floating-navigation-selection")
                        )
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            destinations.forEachIndexed { index, item ->
                                val selected = index == selectedIndex
                                val tint by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
                                    label = "navigation-icon-tint"
                                )
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                        .clip(CircleShape)
                                        .clickable {
                                            previousDestinationName = item.name
                                            destinationName = item.name
                                        }
                                        .testTag("destination-${item.label.lowercase()}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        item.icon,
                                        contentDescription = item.label,
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tint,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val screenModifier = Modifier.fillMaxSize().padding(innerPadding)
        if (current.visible) {
            HorizontalPager(
                state = pagerState,
                modifier = screenModifier.testTag("primary-destination-pager"),
                key = { page -> primaryDestinations[page].name },
                userScrollEnabled = true,
                beyondViewportPageCount = 1
            ) { page ->
                Box(Modifier.fillMaxSize().testTag(
                    if (pagerState.settledPage == page)
                        "selected-page-${primaryDestinations[page].label.lowercase()}"
                    else "offscreen-page-${primaryDestinations[page].label.lowercase()}"
                )) {
                    val pageModifier = Modifier.fillMaxSize()
                    when (primaryDestinations[page]) {
            Destination.TODAY -> TodayScreen(
                habits = habits,
                todayTotals = todayTotals,
                sleepSessions = sleepSessions,
                currentTimeMillis = currentTimeMillis,
                sleepGoalHours = sleepGoalHours,
                napGoalMinutes = napGoalMinutes,
                bedtimeGoal = bedtimeGoal,
                wakeTimeGoal = wakeTimeGoal,
                sleepCountsTowardDailyGoal = sleepCountsTowardDailyGoal,
                sleepCardCompact = sleepCardCompact,
                onSleepGoalChange = { value ->
                    sleepGoalHours = value.coerceIn(0, 12)
                    preferences.edit().putInt("sleep_goal_hours", sleepGoalHours).apply()
                },
                onNapGoalChange = { value ->
                    napGoalMinutes = value.coerceIn(0, 240)
                    preferences.edit().putInt("nap_goal_minutes", napGoalMinutes).apply()
                },
                onBedtimeGoalChange = { value ->
                    bedtimeGoal = value
                    preferences.edit().putString("bedtime_goal", value).apply()
                },
                onWakeTimeGoalChange = { value ->
                    wakeTimeGoal = value
                    preferences.edit().putString("wake_time_goal", value).apply()
                },
                onSleepCountsTowardDailyGoalChange = { value ->
                    sleepCountsTowardDailyGoal = value
                    preferences.edit().putBoolean("sleep_daily_goal", value).apply()
                },
                onSleepCardCompactChange = { value ->
                    sleepCardCompact = value
                    preferences.edit().putBoolean("sleep_card_compact", value).apply()
                },
                activeSessions = activeSessions,
                appreciation = appreciation,
                onStartActivitySession = onStartActivitySession,
                onStopActivitySession = onStopActivitySession,
                onStartSleep = onStartSleep,
                onEndSleep = onEndSleep,
                onEditSleepSession = onEditSleepSession,
                onAddSleepSession = onAddSleepSession,
                onDeleteSleepSession = onDeleteSleepSession,
                onAddProgress = onAddProgress,
                onUndoProgress = onUndoProgress,
                onCustomProgress = { customHabit = it },
                onOpenHabit = openHabit,
                onEditHabit = { editingHabit = it },
                onOpenSettings = { previousDestinationName = current.name; destinationName = Destination.SETTINGS.name },
                modifier = pageModifier
            )
            Destination.HABITS -> HabitsScreen(
                habits = habits,
                archivedHabits = archivedHabits,
                onEdit = { editingHabit = it },
                onArchive = { habit ->
                    refreshAfter {
                        val changed = withContext(Dispatchers.IO) { store.setArchived(habit.id, true) }
                        check(changed) { "The habit could not be archived because it no longer exists." }
                    }
                },
                onRestore = { habit ->
                    refreshAfter {
                        val changed = withContext(Dispatchers.IO) { store.setArchived(habit.id, false) }
                        check(changed) { "The archived habit could not be restored because it no longer exists." }
                    }
                },
                onDelete = { deleteCandidate = it },
                onOpenHabit = openHabit,
                modifier = pageModifier
            )
            Destination.CALENDAR -> CalendarScreen(
                habits = habits,
                history = history,
                activityRecords = activityCentreItems,
                managedRecords = managedRecords,
                onOpenHabit = openHabit,
                onSetRecordIncluded = { record, included ->
                    refreshAfter(change = {
                        val changed = withContext(Dispatchers.IO) {
                            recordManagerRepository.setIncluded(record, included)
                        }
                        if (!changed) snackbarHostState.showSnackbar(
                            "The change is saved but its linked timed-session update is still retrying."
                        )
                    })
                },
                onEditRecord = { record, change ->
                    refreshAfter(change = {
                        val changed = withContext(Dispatchers.IO) {
                            recordManagerRepository.edit(record, change)
                        }
                        if (!changed) snackbarHostState.showSnackbar(
                            "Daymark could not finish updating this record. Check it again after refresh."
                        )
                    })
                },
                onDeleteRecord = { record ->
                    refreshAfter(change = {
                        val deleted = withContext(Dispatchers.IO) {
                            recordManagerRepository.delete(record)
                        }
                        if (!deleted) snackbarHostState.showSnackbar(
                            "The record could not be fully removed yet. Daymark will retry any pending timed-session cleanup."
                        )
                    })
                },
                onBulkSetRecordsIncluded = { records, included ->
                    refreshAfter(change = {
                        val result = withContext(Dispatchers.IO) {
                            recordManagerRepository.setIncludedBulk(records, included)
                        }
                        if (!result.succeeded) snackbarHostState.showSnackbar(
                            "${result.affectedCount} changed; ${result.failedKeys.size} could not be updated."
                        )
                    })
                },
                onBulkDeleteRecords = { records ->
                    refreshAfter(change = {
                        val result = withContext(Dispatchers.IO) {
                            recordManagerRepository.permanentlyDeleteBulk(records)
                        }
                        if (!result.succeeded) snackbarHostState.showSnackbar(
                            "${result.affectedCount} deleted; ${result.failedKeys.size} could not be removed."
                        )
                    })
                },
                modifier = pageModifier
            )
            Destination.INSIGHTS -> InsightsScreen(
                habits = habits, history = history, todayTotals = todayTotals,
                calorieEntries = calorieEntries, weightEntries = weightEntries,
                sleepSessions = sleepSessions,
                calorieGoalKcal = calorieGoalKcal,
                weightRangeDays = weightRangeDays,
                showCalories = showCaloriesInInsights,
                showWeight = showWeightInInsights,
                onShowCaloriesChange = { visible ->
                    showCaloriesInInsights = visible
                    preferences.edit().putBoolean("insights_show_calories", visible).apply()
                },
                onShowWeightChange = { visible ->
                    showWeightInInsights = visible
                    preferences.edit().putBoolean("insights_show_weight", visible).apply()
                },
                onCalorieGoalChange = { value ->
                    calorieGoalKcal = value.coerceIn(0, 6000)
                    preferences.edit().putInt("calorie_goal_kcal", calorieGoalKcal).apply()
                },
                onWeightRangeChange = { days ->
                    weightRangeDays = days.coerceIn(7, 90)
                    preferences.edit().putInt("weight_range_days", weightRangeDays).apply()
                },
                onAddCalories = { amount, note ->
                    scope.launch {
                        val outcome = persistRecord {
                            val insertedId = withContext(Dispatchers.IO) {
                                wellnessStore.addCalories(LocalDate.now(), amount, note)
                            }
                            RecordSaveReceipt(
                                committed = true,
                                undoCandidate = SavedRecordUndoCandidate(
                                    type = SavedRecordUndoType.WELLNESS_ENTRY,
                                    recordId = insertedId.toString(),
                                    summary = "${amount.roundToInt()} kcal saved"
                                )
                            )
                        }
                        offerSavedRecordUndo(outcome)
                    }
                },
                onAddWeight = { amount, unit ->
                    scope.launch {
                        val date = LocalDate.now()
                        val outcome = persistRecord {
                            // Updating today's existing measurement is not an inserted record,
                            // so it does not offer Undo.
                            val existing = weightEntries.firstOrNull { it.date == date.toString() }
                            if (existing != null) {
                                val updated = withContext(Dispatchers.IO) {
                                    wellnessStore.updateEntry(existing.id, date.toString(), amount, unit)
                                }
                                check(updated) { "The saved weight could not be updated." }
                                RecordSaveReceipt(committed = true)
                            } else {
                                val insertedId = withContext(Dispatchers.IO) {
                                    wellnessStore.addWeight(date, amount, unit)
                                }
                                RecordSaveReceipt(
                                    committed = true,
                                    undoCandidate = SavedRecordUndoCandidate(
                                        type = SavedRecordUndoType.WELLNESS_ENTRY,
                                        recordId = insertedId.toString(),
                                        summary = "$amount $unit saved"
                                    )
                                )
                            }
                        }
                        offerSavedRecordUndo(outcome)
                    }
                },
                modifier = pageModifier
            )
                    else -> Unit
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 18 }) togetherWith
                        (fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { -it / 20 })
                },
                label = "secondary-route-transition"
            ) { screen ->
                when (screen) {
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
                        activitySessions = activitySessions,
                        currentTimeMillis = currentTimeMillis,
                        onBack = { destinationName = previousDestinationName },
                        onEdit = { editingHabit = it },
                        onArchive = { habit ->
                            refreshAfter(
                                afterCommit = { destinationName = previousDestinationName },
                                change = {
                                    val changed = withContext(Dispatchers.IO) {
                                        store.setArchived(habit.id, habit.archived)
                                    }
                                    check(changed) { "The habit could not be updated." }
                                }
                            )
                        },
                        onDelete = { deleteCandidate = it },
                        onSetEntry = { habitId, date, amount ->
                            refreshAfter {
                                val saved = withContext(Dispatchers.IO) {
                                    store.setDailyTotal(habitId, date, amount)
                                }
                                check(saved) { "The historical habit entry could not be saved." }
                            }
                        },
                        modifier = screenModifier
                    )
                }
            }
            Destination.SETTINGS -> SettingsScreen(
                darkTheme = darkTheme,
                onDarkThemeChange = onDarkThemeChange,
                appearance = themeAppearance,
                onAppearanceChange = onThemeAppearanceChange,
                onBack = { destinationName = previousDestinationName },
                onExportBackup = { uri ->
                    dataMutex.withLock {
                        try {
                            withContext(Dispatchers.IO) {
                                // Close every live helper before snapshotting the raw SQLite files.
                                store.close()
                                sleepStore.close()
                                activitySessionStore.close()
                                wellnessStore.close()
                                LegacyBackupManager.exportToUri(context, uri)
                            }
                        } finally {
                            // Reopen the existing stores even when export or verification fails.
                            refreshAll()
                        }
                    }
                },
                onRehearseMigration = {
                    dataMutex.withLock {
                        try {
                            withContext(Dispatchers.IO) {
                                store.close()
                                sleepStore.close()
                                activitySessionStore.close()
                                wellnessStore.close()
                                val rehearsalDb = DaymarkDatabaseProvider.createInMemory(context)
                                try {
                                    LegacyRoomImporter(context, rehearsalDb).importAfterVerifiedBackup()
                                } finally {
                                    rehearsalDb.close()
                                }
                            }
                        } finally {
                            refreshAll()
                        }
                    }
                },
                onPreviewRestore = { uri ->
                    withContext(Dispatchers.IO) { LegacyRestoreManager.preview(context, uri) }
                },
                onRestoreBackup = { uri ->
                    dataMutex.withLock {
                        var safeToRefresh = false
                        try {
                            val result = withContext(Dispatchers.IO) {
                                store.close()
                                sleepStore.close()
                                activitySessionStore.close()
                                wellnessStore.close()
                                LegacyRestoreManager.restoreReplace(context, uri)
                            }
                            safeToRefresh = true
                            result
                        } catch (error: Exception) {
                            try {
                                withContext(Dispatchers.IO) {
                                    LegacyRestoreManager.recoverInterruptedRestore(context)
                                }
                                safeToRefresh = true
                            } catch (recoveryError: Exception) {
                                error.addSuppressed(recoveryError)
                                onRecoveryBlocked(
                                    "Automatic rollback could not finish: ${recoveryError.message ?: "unknown recovery error"}. Daymark has blocked database access. Restart the app to retry recovery; do not clear storage or uninstall."
                                )
                            }
                            throw error
                        } finally {
                            if (safeToRefresh) refreshAll()
                        }
                    }
                },
                onPreferencesRestored = onPreferencesRestored,
                modifier = screenModifier
            )
                    else -> Unit
                }
            }
        }
    }

    if (showCreateDialog) {
        HabitEditorDialog(
            initialHabit = null,
            onDismiss = { showCreateDialog = false },
            onSave = { habit ->
                refreshAfter(
                    afterCommit = { showCreateDialog = false },
                    change = { withContext(Dispatchers.IO) { store.insertHabit(habit) } }
                )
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
                refreshAfter(
                    afterCommit = { editingHabit = null },
                    change = {
                        val saved = withContext(Dispatchers.IO) { store.updateHabit(updated) }
                        check(saved) { "The habit could not be updated because it no longer exists." }
                    }
                )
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
                    val leavingDetail = selectedHabitId == habit.id
                    refreshAfter(
                        afterCommit = {
                            deleteCandidate = null
                            if (leavingDetail) {
                                selectedHabitId = null
                                destinationName = previousDestinationName
                            }
                        },
                        change = {
                            val deleted = withContext(Dispatchers.IO) { store.deleteHabit(habit.id) }
                            check(deleted) { "The habit could not be deleted because it no longer exists." }
                        }
                    )
                }) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }

    progressUndoCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { progressUndoCandidate = null },
            title = { Text("Undo this progress entry?") },
            text = {
                Text(
                    "This removes only the ${candidate.amount} progress entry selected for " +
                        candidate.habitTitle + ". All other saved entries will remain unchanged."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    refreshAfter(
                        afterCommit = { progressUndoCandidate = null },
                        change = {
                            val removed = withContext(Dispatchers.IO) {
                                store.undoLogById(candidate.logId)
                            }
                            check(removed) {
                                "That exact progress entry could not be found. No other entry was removed."
                            }
                        }
                    )
                }) {
                    Text("Undo entry", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { progressUndoCandidate = null }) {
                    Text("Keep entry")
                }
            }
        )
    }

    savedRecordUndoCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { savedRecordUndoCandidate = null },
            title = { Text("Undo this saved entry?") },
            text = {
                Text(
                    "This permanently removes only the exact entry you just saved. " +
                        "Other records and their calculations will remain unchanged."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    refreshAfter(
                        afterCommit = { savedRecordUndoCandidate = null },
                        change = {
                            val deleted = withContext(Dispatchers.IO) {
                                when (candidate.type) {
                                    SavedRecordUndoType.SLEEP_SESSION ->
                                        sleepStore.deleteSession(candidate.recordId.toLongOrNull() ?: -1L)
                                    SavedRecordUndoType.WELLNESS_ENTRY ->
                                        wellnessStore.deleteEntry(candidate.recordId.toLongOrNull() ?: -1L)
                                    SavedRecordUndoType.ACTIVITY_SESSION -> {
                                        val requested = activitySessionStore.requestDeleteCompletedSession(candidate.recordId)
                                        val stillExists = activitySessionStore.getSessions(limit = Int.MAX_VALUE)
                                            .any { it.id == candidate.recordId }
                                        if (!requested && stillExists) {
                                            false
                                        } else {
                                            activityProgressReconciler.reconcilePending()
                                            activitySessionStore.getSessions(limit = Int.MAX_VALUE)
                                                .none { it.id == candidate.recordId }
                                        }
                                    }
                                }
                            }
                            check(deleted) {
                                "That exact saved entry could not be found. No other record was removed."
                            }
                        }
                    )
                }) {
                    Text("Undo entry", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { savedRecordUndoCandidate = null }) {
                    Text("Keep entry")
                }
            }
        )
    }

    sleepDeleteCandidate?.let { session ->
        AlertDialog(
            onDismissRequest = { sleepDeleteCandidate = null },
            title = { Text("Delete sleep entry?") },
            text = {
                Text("This permanently removes this recorded sleep session from your history. Other sleep records and your goals will remain unchanged.")
            },
            confirmButton = {
                TextButton(onClick = {
                    sleepDeleteCandidate = null
                    refreshAfter(
                        afterCommit = { sleepDeleteCandidate = null },
                        change = {
                            val deleted = withContext(Dispatchers.IO) { sleepStore.deleteSession(session.id) }
                            check(deleted) { "The sleep session could not be deleted." }
                        }
                    )
                }) { Text("Delete entry", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { sleepDeleteCandidate = null }) { Text("Keep entry") }
            }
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
        Pair(0xFF7652A6L, 0xFFEDE3FFL),
        Pair(0xFF177E78L, 0xFFDAF2EFL),
        Pair(0xFF2E7D54L, 0xFFDCF1E3L),
        Pair(0xFFB65E32L, 0xFFFFE5D9L),
        Pair(0xFFC04D52L, 0xFFFFE0E1L),
        Pair(0xFF526577L, 0xFFE4ECF2L),
        Pair(0xFFAD4D91L, 0xFFF7DFF0L),
        Pair(0xFF6C741FL, 0xFFEFF2D5L),
        Pair(0xFF126F95L, 0xFFD9F0FAL),
        Pair(0xFF825A3FL, 0xFFF0E4D9L)
    )
    var title by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.title ?: "") }
    var category by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.category ?: "Personal") }
    var kind by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.kind ?: HabitKind.COUNT) }
    var trackingMode by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.trackingMode ?: TrackingMode.COUNTER) }
    var goalEnabled by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.goalEnabled ?: true) }
    var countsTowardDailyGoal by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.countsTowardDailyGoal ?: true) }
    var scheduleDays by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.scheduleDays?.toSet() ?: (1..7).toSet()) }
    var widgetLayout by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.widgetLayout ?: WidgetLayout.EXPRESSIVE) }
    var widgetRows by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.widgetRows ?: 1f) }
    var widgetColumns by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.widgetColumns ?: 1) }
    var progressStyle by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.progressStyle ?: ProgressStyle.DOTTED_RING) }
    var measurementFrequency by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.measurementFrequency ?: MeasurementFrequency.DAILY) }
    var symbolSearch by rememberSaveable(initialHabit?.id) { mutableStateOf("") }
    var showAllSymbols by rememberSaveable(initialHabit?.id) { mutableStateOf(false) }
    var targetText by rememberSaveable(initialHabit?.id) {
        mutableStateOf((initialHabit?.target ?: if (kind == HabitKind.AMOUNT) 2000 else 8).toString())
    }
    var unitChoice by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.unit ?: if (kind == HabitKind.AMOUNT) "ml" else "times")
    }
    var quickAddsText by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.quickAdds?.firstOrNull()?.toString() ?: "1")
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
                EditorSection("Basics", initiallyExpanded = true) {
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
                    Text("Quick templates", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        FilterChip(selected = false, onClick = {
                            title = "Water"; category = "Health"; kind = HabitKind.AMOUNT
                            trackingMode = TrackingMode.AMOUNT; targetText = "2000"; unitChoice = "ml"
                            quickAddsText = "250"; iconKey = "water"
                        }, label = { Text("Water") })
                        FilterChip(selected = false, onClick = {
                            title = "Steps"; category = "Fitness"; kind = HabitKind.COUNT
                            trackingMode = TrackingMode.COUNTER; targetText = "8000"; unitChoice = "steps"
                            quickAddsText = "500"; iconKey = "footprints"
                        }, label = { Text("Steps") })
                        FilterChip(selected = false, onClick = {
                            title = "Workout"; category = "Fitness"; kind = HabitKind.COUNT
                            trackingMode = TrackingMode.SESSION; targetText = "30"; unitChoice = "min"
                            quickAddsText = "15"; iconKey = "dumbbell"
                        }, label = { Text("Workout") })
                        FilterChip(selected = false, onClick = {
                            title = "Reading"; category = "Learning"; kind = HabitKind.COUNT
                            trackingMode = TrackingMode.SESSION; targetText = "30"; unitChoice = "min"
                            quickAddsText = "15"; iconKey = "book"
                        }, label = { Text("Reading") })
                    }
                }
                EditorSection("Tracking", initiallyExpanded = true) {
                    Text("How do you track it?", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = trackingMode == TrackingMode.CHECK_IN, onClick = {
                            kind = HabitKind.CHECK; trackingMode = TrackingMode.CHECK_IN
                            targetText = "1"; unitChoice = "time"; quickAddsText = "1"
                        }, label = { Text("Check-in") })
                        FilterChip(selected = trackingMode == TrackingMode.COUNTER, onClick = {
                            kind = HabitKind.COUNT; trackingMode = TrackingMode.COUNTER
                            targetText = "8"; unitChoice = "times"; quickAddsText = "1"
                        }, label = { Text("Count") })
                        FilterChip(selected = trackingMode == TrackingMode.AMOUNT, onClick = {
                            kind = HabitKind.AMOUNT; trackingMode = TrackingMode.AMOUNT
                            targetText = "2000"; unitChoice = "ml"; quickAddsText = "250"
                        }, label = { Text("Amount") })
                        FilterChip(selected = trackingMode == TrackingMode.SESSION, onClick = {
                            kind = HabitKind.COUNT; trackingMode = TrackingMode.SESSION
                            targetText = "30"; unitChoice = "min"; quickAddsText = "15"
                        }, label = { Text("Session") })
                        FilterChip(selected = trackingMode == TrackingMode.MEASUREMENT, onClick = {
                            kind = HabitKind.AMOUNT; trackingMode = TrackingMode.MEASUREMENT
                            targetText = "0"; unitChoice = "kg"; quickAddsText = "1"
                            goalEnabled = false
                        }, label = { Text("Measurement") })
                    }
                }
                EditorSection("Goals and schedule") {
                    val freestyleSession = trackingMode == TrackingMode.SESSION && !goalEnabled
                    if (trackingMode == TrackingMode.SESSION) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Freestyle time tracking", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Track actual time spent with no daily duration target.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = freestyleSession,
                                onCheckedChange = { freestyle ->
                                    goalEnabled = !freestyle
                                    if (freestyle) countsTowardDailyGoal = false
                                }
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Daily target", style = MaterialTheme.typography.titleSmall)
                                Text("Optional. Turn it off to log without a target.", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = goalEnabled, onCheckedChange = { goalEnabled = it })
                        }
                    }
                    if (!freestyleSession) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Include in today's goal", style = MaterialTheme.typography.titleSmall)
                                Text("Separate from long-term habit progress.", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = countsTowardDailyGoal,
                                onCheckedChange = { countsTowardDailyGoal = it },
                                enabled = goalEnabled)
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.52f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AccessTime, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Start and stop whenever you like. Daymark saves the elapsed minutes and dated sessions without judging them against a goal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (kind != HabitKind.CHECK && !freestyleSession) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = targetText,
                                onValueChange = {
                                    targetText = if (kind == HabitKind.AMOUNT)
                                        it.filter { ch -> ch.isDigit() || ch == '.' }.take(9)
                                    else it.filter(Char::isDigit).take(7)
                                },
                                modifier = Modifier.weight(1f), singleLine = true,
                                label = { Text(if (trackingMode == TrackingMode.SESSION) "Daily duration goal" else "Daily goal") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (kind == HabitKind.AMOUNT) KeyboardType.Decimal else KeyboardType.Number
                                )
                            )
                            if (kind == HabitKind.AMOUNT) {
                                OutlinedTextField(
                                    value = unitChoice, onValueChange = { unitChoice = it.take(16) },
                                    modifier = Modifier.width(94.dp), singleLine = true, label = { Text("Unit") }
                                )
                            } else Text(unitChoice, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Active days", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, label ->
                            FilterChip(selected = (index + 1) in scheduleDays,
                                onClick = {
                                    val day = index + 1
                                    scheduleDays = if (day in scheduleDays) {
                                        if (scheduleDays.size > 1) scheduleDays - day else scheduleDays
                                    } else scheduleDays + day
                                }, label = { Text(label) })
                        }
                    }
                }
                EditorSection("Quick actions") {
                    if (kind == HabitKind.CHECK) {
                        Text("Check-in habits use a single completion action.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        OutlinedTextField(
                            value = quickAddsText,
                            onValueChange = {
                                quickAddsText = if (kind == HabitKind.AMOUNT)
                                    it.filter { ch -> ch.isDigit() || ch == '.' }.take(12)
                                else it.filter(Char::isDigit).take(12)
                            },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Quick-add amount") },
                            supportingText = { Text("One configurable amount for the Today card's single Add action.") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (kind == HabitKind.AMOUNT) KeyboardType.Decimal else KeyboardType.Number
                            )
                        )
                    }
                }
                EditorSection("Appearance") {
                    Text("Symbol", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = symbolSearch, onValueChange = { symbolSearch = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Search 90+ symbols") }
                    )
                    val visibleSymbols = if (showAllSymbols) HabitSymbolLibrary.search(symbolSearch)
                        else HabitSymbolLibrary.search(symbolSearch).take(12)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        visibleSymbols.chunked(5).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { symbol ->
                                    FilterChip(
                                        selected = iconKey == symbol.key,
                                        onClick = { iconKey = symbol.key },
                                        label = {
                                            Icon(
                                                habitIcon(symbol.key),
                                                contentDescription = symbol.label,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    TextButton(onClick = { showAllSymbols = !showAllSymbols }) {
                        Text(if (showAllSymbols) "Show fewer symbols" else "Browse all symbols")
                    }
                    Text("Colour", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        colors.forEachIndexed { index, pair ->
                            FilterChip(
                                selected = colorIndex == index, onClick = { colorIndex = index },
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
                    Text("Card style", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        WidgetLayout.entries.forEach { style ->
                            FilterChip(selected = widgetLayout == style, onClick = { widgetLayout = style },
                                label = { Text(style.name.lowercase().replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Text(
                        when (widgetLayout) {
                            WidgetLayout.EXPRESSIVE -> "Prominent identity, supporting details, progress and a clear action."
                            WidgetLayout.COMPACT -> "Condensed spacing with the essential value, progress and action."
                            WidgetLayout.MINIMAL -> "Quiet, low-chrome layout with a small progress cue and direct action."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Card size", style = MaterialTheme.typography.labelLarge)
                    val sizeOptions = buildList {
                        add(Triple("Standard", 1f, 1))
                        add(Triple("Wide", 1f, 2))
                        add(Triple("Tall", 2f, 1))
                        add(Triple("Large", 2f, 2))
                        if (kind == HabitKind.CHECK) add(Triple("Quick check-in", 0.5f, 2))
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sizeOptions.forEach { (label, heightUnits, widthUnits) ->
                            val selected = widgetRows == heightUnits && widgetColumns == widthUnits
                            val previewWidth = if (widthUnits == 2) 78.dp else 36.dp
                            val previewHeight = when (heightUnits) {
                                0.5f -> 11.dp
                                2f -> 36.dp
                                else -> 22.dp
                            }
                            val description = when (label) {
                                "Standard" -> "Balanced"
                                "Wide" -> "Full width"
                                "Tall" -> "Extra height"
                                "Large" -> "More room"
                                else -> "Slim strip"
                            }
                            Card(
                                onClick = {
                                    widgetRows = heightUnits
                                    widgetColumns = widthUnits
                                },
                                modifier = Modifier.width(110.dp),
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
                                    Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth().height(42.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.width(previewWidth).height(previewHeight)
                                        ) {}
                                    }
                                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    Text(description, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                    Text("Progress display", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ProgressStyle.entries.forEach { style ->
                            FilterChip(selected = progressStyle == style, onClick = { progressStyle = style },
                                label = { Text(style.name.lowercase().replace('_', ' ')) })
                        }
                    }
                }
                EditorSection("Advanced") {
                    if (trackingMode == TrackingMode.MEASUREMENT) {
                        Text("Measurement frequency", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MeasurementFrequency.entries.forEach { frequency ->
                                FilterChip(selected = measurementFrequency == frequency, onClick = { measurementFrequency = frequency },
                                    label = { Text(frequency.name.lowercase().replaceFirstChar { it.uppercase() }) })
                            }
                        }
                    } else {
                        Text("More options will appear here as this habit uses them.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val entered = targetText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1.0
                    val canonicalVolume = kind == HabitKind.AMOUNT && (unitChoice == "ml" || unitChoice == "L")
                    val baseUnit = if (canonicalVolume) "ml" else unitChoice.trim().ifBlank {
                        if (kind == HabitKind.COUNT) "times" else "units"
                    }
                    val baseTarget = if (canonicalVolume) AmountUnits.toMillilitres(entered, unitChoice)
                        else entered.roundToInt()
                    val enteredQuickAdd = quickAddsText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    val quickAdd = enteredQuickAdd?.let { value ->
                        if (unitChoice == "L" && kind == HabitKind.AMOUNT) AmountUnits.toMillilitres(value, "L")
                        else value.roundToInt()
                    }?.takeIf { it > 0 }
                    val palette = colors[colorIndex]
                    val defaults = when (kind) {
                        HabitKind.CHECK -> listOf(1)
                        HabitKind.COUNT -> listOf(1)
                        HabitKind.AMOUNT -> listOf(250)
                    }
                    val increments = listOf(quickAdd ?: defaults.first())
                    val saved = initialHabit?.copy(
                        title = title.trim(),
                        category = category.trim().ifBlank { "Personal" },
                        kind = kind,
                        target = if (kind == HabitKind.CHECK) 1 else baseTarget,
                        unit = baseUnit,
                        quickAdds = increments.ifEmpty { defaults },
                        iconKey = iconKey,
                        accentColor = palette.first,
                        tintColor = palette.second,
                        trackingMode = trackingMode,
                        goalEnabled = goalEnabled,
                        countsTowardDailyGoal = countsTowardDailyGoal,
                        scheduleDays = scheduleDays.toList().sorted(),
                        widgetLayout = widgetLayout,
                        widgetRows = if (kind == HabitKind.CHECK) widgetRows.coerceIn(0.5f, 2f) else widgetRows.coerceIn(1f, 2f),
                        widgetColumns = widgetColumns.coerceIn(1, 2),
                        progressStyle = progressStyle,
                        measurementFrequency = measurementFrequency
                    ) ?: HabitRecord(
                        title = title.trim(),
                        category = category.trim().ifBlank { "Personal" },
                        kind = kind,
                        target = if (kind == HabitKind.CHECK) 1 else baseTarget,
                        unit = baseUnit,
                        quickAdds = increments.ifEmpty { defaults },
                        iconKey = iconKey,
                        accentColor = palette.first,
                        tintColor = palette.second,
                        trackingMode = trackingMode,
                        goalEnabled = goalEnabled,
                        countsTowardDailyGoal = countsTowardDailyGoal,
                        scheduleDays = scheduleDays.toList().sorted(),
                        widgetLayout = widgetLayout,
                        widgetRows = if (kind == HabitKind.CHECK) widgetRows.coerceIn(0.5f, 2f) else widgetRows.coerceIn(1f, 2f),
                        widgetColumns = widgetColumns.coerceIn(1, 2),
                        progressStyle = progressStyle,
                        measurementFrequency = measurementFrequency
                    )
                    onSave(saved)
                },
                enabled = title.isNotBlank() && scheduleDays.isNotEmpty() && (!goalEnabled || kind == HabitKind.CHECK || (targetText.toDoubleOrNull() ?: 0.0) > 0.0)
            ) { Text(if (initialHabit == null) "Create habit" else "Save changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        modifier = Modifier.fillMaxWidth(0.94f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        shape = RoundedCornerShape(28.dp)
    )
}


@Composable
private fun EditorSection(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 13.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title"
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 13.dp, end = 13.dp, bottom = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) { content() }
            }
        }
    }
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
