package dev.neozil.daymark.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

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

    private fun item(
        id: String,
        category: ActivityCentreCategory,
        title: String,
        detail: String,
        timestamp: Long = 100L
    ) = ActivityCentreItem(
        id = id,
        category = category,
        title = title,
        detail = detail,
        timestamp = timestamp,
        state = "Saved"
    )
}
