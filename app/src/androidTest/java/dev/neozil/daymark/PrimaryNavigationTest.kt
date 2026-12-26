package dev.neozil.daymark

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrimaryNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun assertSelectedPage(label: String) {
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("selected-page-$label")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("selected-page-$label").fetchSemanticsNode()
    }

    @Test
    fun floatingDockCapsuleSitsInsideTransparentFullWidthClearArea() {
        composeRule.waitForIdle()
        val clearArea = composeRule.onNodeWithTag("floating-navigation-clear-area")
            .fetchSemanticsNode().boundsInRoot
        val capsule = composeRule.onNodeWithTag("floating-navigation-pill")
            .fetchSemanticsNode().boundsInRoot
        val selection = composeRule.onNodeWithTag("floating-navigation-selection")
            .fetchSemanticsNode().boundsInRoot

        // The wrapper occupies the full dock lane, while only the inset capsule
        // has a painted surface. Selection remains clipped inside that capsule.
        assertTrue("The transparent clear area must be wider than the capsule", clearArea.width > capsule.width)
        assertTrue("The capsule must float inside the clear area", capsule.left > clearArea.left)
        assertTrue("The capsule must float inside the clear area", capsule.right < clearArea.right)
        assertTrue("The selection pill must remain inside the capsule", selection.left >= capsule.left)
        assertTrue("The selection pill must remain inside the capsule", selection.right <= capsule.right)
        assertTrue("The selection pill must remain inside the capsule", selection.top >= capsule.top)
        assertTrue("The selection pill must remain inside the capsule", selection.bottom <= capsule.bottom)
    }

    @Test
    fun dockSelectionMovesAcrossAllFourPrimaryDestinations() {
        assertSelectedPage("today")

        composeRule.onNodeWithTag("destination-habits").performClick()
        assertSelectedPage("habits")

        composeRule.onNodeWithTag("destination-history").performClick()
        assertSelectedPage("history")

        composeRule.onNodeWithTag("destination-insights").performClick()
        assertSelectedPage("insights")

        composeRule.onNodeWithTag("destination-today").performClick()
        assertSelectedPage("today")
    }

    @Test
    fun horizontalSwipesMoveOnePageAndDoNotWrap() {
        assertSelectedPage("today")
        val pager = composeRule.onNodeWithTag("primary-destination-pager")

        pager.performTouchInput { swipeLeft() }
        assertSelectedPage("habits")

        pager.performTouchInput { swipeLeft() }
        assertSelectedPage("history")

        pager.performTouchInput { swipeLeft() }
        assertSelectedPage("insights")

        pager.performTouchInput { swipeLeft() }
        assertSelectedPage("insights")

        pager.performTouchInput { swipeRight() }
        assertSelectedPage("history")

        pager.performTouchInput { swipeRight() }
        assertSelectedPage("habits")

        pager.performTouchInput { swipeRight() }
        assertSelectedPage("today")

        pager.performTouchInput { swipeRight() }
        assertSelectedPage("today")
    }

    @Test
    fun verticalScrollGestureDoesNotChangePrimaryDestination() {
        assertSelectedPage("today")
        composeRule.onNodeWithTag("primary-destination-pager")
            .performTouchInput { swipeUp() }
        assertSelectedPage("today")
    }
}
