package dev.neozil.daymark.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class WellnessStoreUndoTest {
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var store: WellnessStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseName = "wellness-undo-${UUID.randomUUID()}.db"
        context.deleteDatabase(databaseName)
        store = WellnessStore(context, databaseName)
    }

    @After
    fun tearDown() {
        store.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun exactIdDeleteRemovesOnlyTheRequestedWellnessEntry() {
        val date = LocalDate.of(2026, 12, 27)
        val olderId = store.addCalories(date, 300.0, "Breakfast")
        val undoTargetId = store.addCalories(date, 450.0, "Lunch")
        val newerId = store.addCalories(date, 600.0, "Dinner")

        assertTrue(store.deleteEntry(undoTargetId))
        assertFalse(store.deleteEntry(undoTargetId))

        val remaining = store.getEntries(WellnessMetric.CALORIE_INTAKE).associateBy { it.id }
        assertEquals(setOf(olderId, newerId), remaining.keys)
        assertEquals(300.0, remaining.getValue(olderId).value, 0.0)
        assertEquals(600.0, remaining.getValue(newerId).value, 0.0)
    }
}
