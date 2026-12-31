package org.example.subscriptioncalendar

import androidx.compose.ui.semantics.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Port of `Demo/UITests/CalendarDemoTests.swift` to Compose UI tests.
 *
 * [MainActivity] launches the sample calendar: nine fictional plans due in
 * January 2027, together worth $110.47, seen from the demo's fixed reference
 * day of December 29, 2026. Nodes are found by their `subscriptions.*` test
 * tags (exposed as resource ids by the activity), and the money and month
 * titles are read from content descriptions, just as the iOS suite read its
 * accessibility labels. The create rule synchronizes with the app between
 * steps, so the waits below only cover sheet and page-turn transitions.
 *
 * The iOS `testLargeTextEditor` is intentionally not ported: it launches the
 * app with a runtime font-scale override
 * (`-UIPreferredContentSizeCategoryName`), which no Compose test rule can
 * apply per test. Like the iOS launch arguments pinning en_US, the assertions
 * below assume a US-English device.
 *
 * Runtime verification is external: these tests are compiled and executed by
 * the android-port harness, not in this repository.
 */
class CalendarDemoTests {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // ---------------------------------------------------------------------
    // Helpers (ports of the Swift button()/launch() helpers)
    // ---------------------------------------------------------------------

    /** Matches nodes whose content description list contains [value]. */
    private fun descriptionContains(value: String): SemanticsMatcher =
        SemanticsMatcher("ContentDescription contains '$value'") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)
                ?.any { it.contains(value) } == true
        }

    /** The money shown by a node, e.g. [moneyDescription]("$31.49") on a day header. */
    private fun moneyDescription(tag: String): SemanticsMatcher = descriptionContains(tag)

    /** The month shown by the title button, e.g. [monthTitle]("January 2027"). */
    private fun monthTitle(period: String): SemanticsMatcher = descriptionContains(period)

    /** Waits until at least one node with [tag] exists. */
    private fun waitUntilTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Waits until no node with [tag] exists any more. */
    private fun waitUntilTagGone(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()
        }
    }

    /** Waits until the month title button shows [period], e.g. after a page turn. */
    private fun waitForMonth(period: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("subscriptions.month")
                .filter(monthTitle(period))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    /**
     * Launch assertions shared by every test, the port of the Swift `launch()`
     * helper: the sample calendar opens January 2027 with $110.47 due.
     */
    private fun launchSampleCalendar() {
        waitUntilTag("subscriptions.month")
        composeTestRule.onNodeWithTag("subscriptions.month").assert(monthTitle("January 2027"))
        composeTestRule.onNodeWithTag("subscriptions.total").assert(moneyDescription("$110.47"))
    }

    // ---------------------------------------------------------------------
    // Tests
    // ---------------------------------------------------------------------

    @Test
    fun testCalendarAndEditor() {
        launchSampleCalendar()

        // January 12 is shared by three plans, together worth $31.49.
        composeTestRule.onNodeWithTag("subscriptions.day.12").performClick()
        waitUntilTag("subscriptions.dayTotal")
        composeTestRule.onNodeWithTag("subscriptions.dayTotal").assert(moneyDescription("$31.49"))
        assertEquals(
            3,
            composeTestRule.onAllNodesWithTag("subscriptions.schedule").fetchSemanticsNodes().size,
        )

        // Open the "Studio tools" editor from the day sheet.
        composeTestRule.onAllNodesWithTag("subscriptions.schedule")
            .filter(descriptionContains("Studio tools"))[0]
            .performClick()
        waitUntilTag("subscriptions.name")
        composeTestRule.onNodeWithTag("subscriptions.name").assert(hasText("Studio tools", substring = true))
        composeTestRule.onNodeWithTag("subscriptions.price").assert(hasText("14.00", substring = true))

        // Cancel closes the editor; the total opens the month summary, whose
        // "full" amount counts every scheduled renewal.
        composeTestRule.onNodeWithText("Cancel").performClick()
        waitUntilTagGone("subscriptions.name")

        composeTestRule.onNodeWithTag("subscriptions.total").performClick()
        waitUntilTag("summary.full")
        composeTestRule.onNodeWithTag("summary.full").assert(moneyDescription("$110.47"))
        composeTestRule.onNodeWithContentDescription("Done").performClick()
        waitUntilTagGone("summary.full")
    }

    @Test
    fun testPageTurnAndReturnToToday() {
        launchSampleCalendar()

        // Drag forward over a day cell, the counterpart of the iOS drag
        // from day 17 to day 11.
        composeTestRule.onNodeWithTag("subscriptions.day.17").performTouchInput { swipeLeft() }
        waitForMonth("February 2027")

        // The arrow taps cover the same turn machinery deterministically.
        composeTestRule.onNodeWithTag("subscriptions.previous").performClick()
        waitForMonth("January 2027")

        composeTestRule.onNodeWithTag("subscriptions.next").performClick()
        waitForMonth("February 2027")

        composeTestRule.onNodeWithTag("subscriptions.previous").performClick()
        waitForMonth("January 2027")

        // Tapping the month title returns to today's month (December 29, 2026).
        composeTestRule.onNodeWithTag("subscriptions.month").performClick()
        waitForMonth("December 2026")
    }

    @Test
    fun testAddAndRemove() {
        launchSampleCalendar()

        // An empty day opens the editor directly; Save stays disabled until
        // both the name and the price are valid.
        composeTestRule.onNodeWithTag("subscriptions.day.15").performClick()
        waitUntilTag("subscriptions.name")
        composeTestRule.onNodeWithTag("subscriptions.save").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("subscriptions.name").performTextInput("Art club")
        composeTestRule.onNodeWithTag("subscriptions.price").performTextInput("10")
        composeTestRule.onNodeWithTag("subscriptions.save").performClick()
        waitUntilTagGone("subscriptions.name")

        // The editor is gone; the month total now includes $10.00 more.
        composeTestRule.onNodeWithTag("subscriptions.total").assert(moneyDescription("$120.47"))

        // Reopen the plan from its day sheet and remove it again.
        composeTestRule.onNodeWithTag("subscriptions.day.15").performClick()
        composeTestRule.onAllNodesWithTag("subscriptions.schedule")[0].performClick()
        waitUntilTag("subscriptions.name")
        composeTestRule.onNodeWithTag("subscriptions.name").assert(hasText("Art club", substring = true))

        // The editor scrolls as a plain Column (not a lazy list), so no
        // PerformScrollAction exists: swipe the sheet contents up to reveal
        // the remove button, the counterpart of the iOS `app.swipeUp()`.
        // The drag starts at the bottom of the window, over the sheet, and
        // an upward swipe can only scroll or expand it, never dismiss it.
        composeTestRule.onRoot().performTouchInput { swipeUp() }
        composeTestRule.onRoot().performTouchInput { swipeUp() }
        composeTestRule.onNodeWithTag("subscriptions.remove").assertExists()
        composeTestRule.onNodeWithTag("subscriptions.remove").performClick()

        // Confirm in the alert and watch the total settle back.
        composeTestRule.onNodeWithText("Remove").performClick()
        waitUntilTagGone("subscriptions.name")
        composeTestRule.onNodeWithTag("subscriptions.total").assert(moneyDescription("$110.47"))
    }
}
