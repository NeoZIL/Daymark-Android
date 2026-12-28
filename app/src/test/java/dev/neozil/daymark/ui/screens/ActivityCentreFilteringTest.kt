package dev.neozil.daymark.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import dev.neozil.daymark.data.room.ManagedRecordModule

class ActivityCentreFilteringTest {
    @Test
    fun categoryFilterOnlyReturnsMatchingModule() {
        val records = listOf(
            item("sleep", ActivityCentreCategory.SLEEP, "Night sleep", "7h 30m"),
            item("calories", ActivityCentreCategory.CALORIES, "Calories", "450 kcal"),
            item("habit", ActivityCentreCategory.HABITS, "Reading", "20 pages")
        )

        assertEquals(
            listOf("calories"),
            filterActivityCentreItems(records, ActivityCentreCategory.CALORIES, "").map { it.id }
        )
    }

    @Test
    fun dateRangeUsesExactRollingBoundaryAndExcludesFutureRows() {
        val now = 1_800_000_000_000L
        val oneDay = 24L * 60L * 60L * 1000L
        val records = listOf(
            item("inside", ActivityCentreCategory.HABITS, "Reading", "pages", now - oneDay),
            item("boundary", ActivityCentreCategory.SLEEP, "Sleep", "rest", now - 7L * oneDay),
            item("outside", ActivityCentreCategory.CALORIES, "Calories", "intake", now - 7L * oneDay - 1L),
            item("future", ActivityCentreCategory.BODY_WEIGHT, "Weight", "kg", now + 1L)
        )

        assertEquals(
            listOf("inside", "boundary"),
            filterActivityCentreItems(
                records, ActivityCentreCategory.ALL, "", rangeDays = 7, now = now
            ).map { it.id }
        )
        assertEquals(
            listOf("inside", "boundary", "outside"),
            filterActivityCentreItems(
                records, ActivityCentreCategory.ALL, "", rangeDays = null, now = now
            ).map { it.id }
        )
    }

    @Test
    fun includeExcludeFilterOnlyReturnsTheRequestedCalculationState() {
        val records = listOf(
            item("included", ActivityCentreCategory.HABITS, "Reading", "20 pages"),
            item("excluded", ActivityCentreCategory.HABITS, "Reading", "5 pages", included = false)
        )

        assertEquals(
            listOf("included"),
            filterActivityCentreItems(
                records, ActivityCentreCategory.ALL, "", includedOnly = true
            ).map { it.id }
        )
        assertEquals(
            listOf("excluded"),
            filterActivityCentreItems(
                records, ActivityCentreCategory.ALL, "", includedOnly = false
            ).map { it.id }
        )
    }

    @Test
    fun activityCategoriesOpenTheMatchingRecordManagerModule() {
        assertEquals(ManagedRecordModule.ALL, ActivityCentreCategory.ALL.managedModule)
        assertEquals(ManagedRecordModule.HABIT_PROGRESS, ActivityCentreCategory.HABITS.managedModule)
        assertEquals(ManagedRecordModule.SLEEP_REST, ActivityCentreCategory.SLEEP.managedModule)
        assertEquals(ManagedRecordModule.TIMED_ACTIVITY, ActivityCentreCategory.TIMED_ACTIVITY.managedModule)
        assertEquals(ManagedRecordModule.CALORIES, ActivityCentreCategory.CALORIES.managedModule)
        assertEquals(ManagedRecordModule.BODY_WEIGHT, ActivityCentreCategory.BODY_WEIGHT.managedModule)
    }

    @Test
    fun searchMatchesDetailsAndKeepsNewestFirstOrdering() {
        val records = listOf(
            item("older", ActivityCentreCategory.HABITS, "Reading", "20 pages", 100L),
            item("newer", ActivityCentreCategory.TIMED_ACTIVITY, "Study", "Mathematics", 300L),
            item("middle", ActivityCentreCategory.CALORIES, "Calories", "450 kcal", 200L)
        )

        assertEquals(
            listOf("newer"),
            filterActivityCentreItems(records, ActivityCentreCategory.ALL, "mathematics").map { it.id }
        )
        assertEquals(
            listOf("newer", "middle", "older"),
            filterActivityCentreItems(records, ActivityCentreCategory.ALL, "").map { it.id }
        )
    }

    @Test
    fun builderCombinesLiveRecordTypesAndMarksActiveSessions() {
        val now = 1_700_000_000_000L
        val startAt = now - 90L * 60L * 1000L
        val habit = dev.neozil.daymark.core.HabitRecord(
            id = "reading",
            title = "Reading",
            unit = "pages"
        )
        val built = buildActivityCentreItems(
            habits = listOf(habit),
            habitLogs = listOf(
                dev.neozil.daymark.core.HabitLog(
                    id = 10L,
                    habitId = habit.id,
                    date = "2023-11-14",
                    amount = 12,
                    loggedAt = now - 10_000L
                ),
                dev.neozil.daymark.core.HabitLog(
                    id = 11L,
                    habitId = habit.id,
                    date = "2023-11-14",
                    amount = 90,
                    loggedAt = now - 5_000L,
                    sourceSessionId = "session-30"
                )
            ),
            sleepSessions = listOf(
                dev.neozil.daymark.core.SleepSession(
                    id = 20L,
                    startAt = startAt,
                    endAt = null,
                    kind = dev.neozil.daymark.core.SleepKind.NIGHT_SLEEP
                )
            ),
            activitySessions = listOf(
                dev.neozil.daymark.data.ActivitySession(
                    id = "session-30",
                    habitId = habit.id,
                    type = "Reading",
                    startAt = startAt,
                    endAt = null
                )
            ),
            calorieEntries = listOf(
                dev.neozil.daymark.data.WellnessEntry(
                    id = 40L,
                    metric = dev.neozil.daymark.data.WellnessMetric.CALORIE_INTAKE,
                    date = "2023-11-14",
                    value = 450.0,
                    unit = "kcal",
                    note = "Lunch",
                    loggedAt = now - 20_000L
                )
            ),
            weightEntries = listOf(
                dev.neozil.daymark.data.WellnessEntry(
                    id = 50L,
                    metric = dev.neozil.daymark.data.WellnessMetric.BODY_WEIGHT,
                    date = "2023-11-14",
                    value = 68.5,
                    unit = "kg",
                    note = "",
                    loggedAt = now - 30_000L
                )
            ),
            now = now
        )

        assertEquals(5, built.size)
        assertEquals(
            listOf("habit-log:10", "calories:40", "weight:50", "sleep:20", "timed:session-30"),
            built.map { it.id }
        )
        assertEquals("Active", built.first { it.id == "sleep:20" }.state)
        assertEquals("Active", built.first { it.id == "timed:session-30" }.state)
        assertEquals("Reading", built.first { it.id == "habit-log:10" }.title)
        assertEquals("activity:session-30", built.first { it.id == "timed:session-30" }.recordKey)
        assertFalse(built.any { it.id == "habit-log:11" })
    }

    private fun item(
        id: String,
        category: ActivityCentreCategory,
        title: String,
        detail: String,
        timestamp: Long = 100L,
        included: Boolean = true
    ) = ActivityCentreItem(
        id = id,
        category = category,
        title = title,
        detail = detail,
        timestamp = timestamp,
        state = "Saved",
        included = included
    )
}
