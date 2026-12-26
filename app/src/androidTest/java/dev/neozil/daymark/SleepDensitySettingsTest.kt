package dev.neozil.daymark

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

@RunWith(AndroidJUnit4::class)
class SleepDensitySettingsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun densitySelectionAppliesAndPersistsImmediatelyInBothDirections() {
        val preferences = composeRule.activity.getSharedPreferences("daymark_preferences", 0)

        composeRule.onNodeWithTag("sleep-settings-button").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sleep-density-current")
            .assertTextEquals(
                "Applied immediately: " +
                    if (preferences.getBoolean("sleep_card_compact", true)) "Compact" else "Comfortable"
            )

        composeRule.onNodeWithTag("sleep-density-comfortable").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep-density-current")
            .assertTextEquals("Applied immediately: Comfortable")
        assertFalse(preferences.getBoolean("sleep_card_compact", true))

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your sleep routine").assertExists()

        composeRule.onNodeWithTag("sleep-settings-button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep-density-compact").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep-density-current")
            .assertTextEquals("Applied immediately: Compact")
        assertTrue(preferences.getBoolean("sleep_card_compact", false))

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your sleep routine").assertDoesNotExist()
    }
}
