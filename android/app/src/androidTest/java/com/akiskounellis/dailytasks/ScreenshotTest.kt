package com.akiskounellis.dailytasks

import android.content.Intent
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.akiskounellis.dailytasks.TestSupport.context
import com.akiskounellis.dailytasks.TestSupport.screenshot
import com.akiskounellis.dailytasks.TestSupport.tasksFile
import com.akiskounellis.dailytasks.ui.NEW_TASK_FORM_TAG
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A filter chip, not the section header with the same name. */
private fun chip(label: String) = hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)

/** Captures the screens and states compared against the approved web prototype (pulled by android/ci/ui-tests.sh). */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun setUp() = TestSupport.reset()

    @After fun tearDown() {
        scenario?.close()
        tasksFile.deleteRecursively()
        TestSupport.setSystemDark(false)
    }

    /** Debug demo launch with the prototype's sample tasks (in memory only). */
    private fun demo(screen: String = "today", theme: String = "light", systemDark: Boolean = theme == "dark") {
        scenario?.close()
        TestSupport.setSystemDark(systemDark)
        val intent = Intent(context, MainActivity::class.java)
            .putExtra("demo", true).putExtra("screen", screen).putExtra("theme", theme)
        scenario = ActivityScenario.launch(intent)
    }

    private fun plain() {
        scenario?.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    /**
     * Capture-only (case study): scrolls the Today list until no text is drawn over the system navigation bar, where
     * the gesture indicator would cross it. Every drag is slow and ends at rest, so nothing flings: the first collapses
     * the large top app bar, each later one moves the list only as far as the lowest offending text needs. The app,
     * its data and its layout are unchanged; this only chooses the scroll position of the capture.
     */
    private fun scrollTextClearOfNavigationBar(label: String) {
        var screenHeight = 0
        var navTop = 0
        scenario!!.onActivity { activity ->
            val decor = activity.window.decorView
            screenHeight = decor.height
            val nav = ViewCompat.getRootWindowInsets(decor)?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
            navTop = screenHeight - nav
        }
        assertTrue("navigation bar inset found for $label", navTop in 1 until screenHeight)
        val px = compose.density.density
        val bandTop = navTop - 8 * px
        val list = compose.onNode(hasScrollToNodeAction())
        fun drag(distance: Float) = list.performTouchInput {
            val total = viewConfiguration.touchSlop + distance
            down(Offset(centerX, height * 0.7f)) // this node's own height
            var moved = 0f
            while (moved < total) {
                val step = minOf(12f, total - moved)
                moveBy(Offset(0f, -step), 16)
                moved += step
            }
            advanceEventTime(1000)
            up()
        }
        // LargeTopAppBar collapses by 88 dp (152 dp expanded, 64 dp collapsed); a part-collapsed bar would snap back.
        drag(88 * px + 2)
        repeat(12) {
            compose.waitForIdle()
            Thread.sleep(300)
            val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .fetchSemanticsNodes().map { it.boundsInWindow }
            val over = texts.filter { it.top < screenHeight && it.bottom > bandTop }
            if (over.isEmpty()) {
                Log.i("CaptureClearNav", "$label: no text below ${bandTop.toInt()} (navigation bar from $navTop, screen $screenHeight)")
                return
            }
            drag(over.maxOf { it.bottom } - bandTop + 2)
        }
        throw AssertionError("$label: text still reaches the navigation bar after 12 drags")
    }

    @Test fun welcome() {
        demo(screen = "welcome")
        compose.waitForText("Get started")
        screenshot(compose, "android-01-welcome", 1500)
        demo(screen = "welcome", theme = "dark")
        compose.waitForText("Get started")
        screenshot(compose, "android-02-welcome-dark", 1500)
    }

    @Test fun today() {
        demo()
        compose.waitForText("Renew car registration")
        screenshot(compose, "android-10-today")
        compose.onNode(chip("Completed")).performClick()
        screenshot(compose, "android-11-today-completed-filter")
        demo(theme = "dark")
        compose.waitForText("Renew car registration")
        screenshot(compose, "android-12-today-dark")
        // Case study: the same All list scrolled so no text sits under the gesture indicator, light then dark.
        demo()
        compose.waitForText("Renew car registration")
        scrollTextClearOfNavigationBar("android-16-today-clear-nav")
        screenshot(compose, "android-16-today-clear-nav")
        demo(theme = "dark")
        compose.waitForText("Renew car registration")
        scrollTextClearOfNavigationBar("android-17-today-dark-clear-nav")
        screenshot(compose, "android-17-today-dark-clear-nav")
    }

    @Test fun taskForm() {
        demo(screen = "new")
        compose.waitForText("New task")
        compose.waitForSettledBounds(hasTestTag(NEW_TASK_FORM_TAG))
        screenshot(compose, "android-20-new-task")
        compose.onNodeWithText("Create").performClick()
        compose.waitForText("Enter a title for this task")
        // The error moves focus to the title, which can bring up the keyboard: capture once the sheet has settled,
        // not while it is moving (the earlier capture caught the sheet raised before the keyboard had drawn).
        compose.waitForSettledBounds(hasTestTag(NEW_TASK_FORM_TAG), stableMillis = 1200)
        screenshot(compose, "android-21-new-task-validation")
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Plan the quarterly review")
        compose.onNodeWithText("Pick a date").performClick()
        compose.waitForText("Select due date")
        screenshot(compose, "android-22-date-picker")
        demo(screen = "new", theme = "dark")
        compose.waitForText("New task")
        screenshot(compose, "android-23-new-task-dark")
    }

    @Test fun detailsEditAndDelete() {
        demo(screen = "detail")
        compose.waitForDescription("Edit task")
        screenshot(compose, "android-30-details")
        compose.onNodeWithContentDescription("Edit task").performClick()
        compose.waitForText("Save")
        screenshot(compose, "android-31-edit")
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithContentDescription("Delete task").performClick()
        compose.waitForText("Delete task?")
        screenshot(compose, "android-32-delete-confirmation")
        compose.onNodeWithText("Delete").performClick()
        // Back on Today with the snackbar showing (it stays 10 s): wait for both before capturing.
        compose.waitForText("Task deleted")
        compose.waitForText("Review pull request #482")
        compose.onNodeWithText("Undo").assertIsDisplayed()
        screenshot(compose, "android-33-deleted-undo", 1200)
        // Case study: the same moment scrolled so no text sits under the gesture indicator (the snackbar stays 10 s).
        scrollTextClearOfNavigationBar("android-37-deleted-undo-clear-nav")
        compose.onNodeWithText("Undo").assertIsDisplayed()
        screenshot(compose, "android-37-deleted-undo-clear-nav", 400)
        demo(screen = "detail", theme = "dark")
        compose.waitForDescription("Edit task")
        screenshot(compose, "android-34-details-dark")
    }

    @Test fun allDoneAndEmptyStates() {
        demo()
        for (title in listOf("Submit Q4 budget draft to Priya", "Renew car registration", "Review pull request #482")) {
            compose.onNodeWithContentDescription("Complete task: $title").performClick()
            Thread.sleep(1300)
        }
        compose.waitForText("All done for today")
        screenshot(compose, "android-50-all-done", 1500)

        TestSupport.setSystemDark(false)
        plain()
        compose.waitForText("No tasks yet")
        // Captured only once the text is steadily on screen (run 47121831494 captured a frame without the app).
        TestSupport.screenshotOnceOnScreen(compose, scenario!!, "android-51-empty", "No tasks yet")

        // One completed task, Active filter: "All caught up" with no button and no All done card (D-03).
        scenario?.close()
        tasksFile.writeText("""[{"id":"t1","title":"Pick up dry cleaning","notes":"","due":null,"done":true,"completedAt":1790000000000,"createdAt":1790000000000}]""")
        plain()
        compose.waitForText("Pick up dry cleaning")
        compose.onNode(chip("Active")).performClick()
        compose.waitForText("All caught up")
        screenshot(compose, "android-52-all-caught-up")
    }

    /** Status bar icons must contrast with the app in both themes, also when the app's theme differs from the system's. */
    @Test fun systemBars() {
        // Captured once the icons stand out (within 5 s), with any wait recorded in status-bar-timing.txt.
        fun capture(name: String) =
            TestSupport.screenshotWithVisibleStatusBar(compose, name, TestSupport.statusBarBottom(scenario!!))
        demo(screen = "detail")
        compose.waitForDescription("Edit task")
        compose.onNodeWithContentDescription("Edit task").performClick()
        compose.waitForText("Save")
        capture("android-35-edit-light")
        demo(screen = "detail", theme = "dark")
        compose.waitForDescription("Edit task")
        compose.onNodeWithContentDescription("Edit task").performClick()
        compose.waitForText("Save")
        capture("android-36-edit-dark")
        demo(theme = "dark", systemDark = false)
        compose.waitForText("Renew car registration")
        capture("android-13-today-dark-app-light-system")
        demo(theme = "light", systemDark = true)
        compose.waitForText("Renew car registration")
        capture("android-14-today-light-app-dark-system")
    }

    /** At the largest font, the end of the list scrolls clear of the floating Add task button. */
    @Test fun largeFontEndOfList() {
        TestSupport.setFontScale("2.0")
        try {
            demo()
            compose.waitForText("Renew car registration")
            repeat(8) { compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp() } }
            compose.waitForIdle()
            // The last row (checkbox, title and chevron) ends above the button, so nothing in it is covered.
            compose.onNodeWithContentDescription("Reopen task: Order replacement water filter").assertIsDisplayed()
            val row = compose.onNodeWithText("Order replacement water filter").fetchSemanticsNode().boundsInRoot
            val fab = compose.onNodeWithContentDescription("Add task").fetchSemanticsNode().boundsInRoot
            assertTrue("last row ends above the Add task button: $row vs $fab", row.bottom <= fab.top)
            screenshot(compose, "android-15-today-largefont-end")
        } finally {
            TestSupport.setFontScale("1.0")
        }
    }

    @Test fun loadError() {
        tasksFile.mkdirs()
        plain()
        compose.waitForText("Couldn’t load your tasks")
        screenshot(compose, "android-60-load-error")
    }

    /**
     * The real loading screen, with its status bar, app bar and filter row, held by the debug "loading" demo.
     * (It used to be captured as the loading component on its own, which showed it at the top of a blank screen.)
     * The indicator never stops, so the test clock is advanced by hand, past the 1 s delay before Tally appears.
     */
    @Test fun loadingInApp() {
        compose.mainClock.autoAdvance = false
        fun capture(name: String) {
            compose.waitForText("Loading tasks…")
            compose.mainClock.advanceTimeBy(1_500)
            screenshot(compose, name)
        }
        demo(screen = "loading")
        capture("android-61-loading")
        // Announced through a polite live region; no Add task button until the tasks have loaded.
        compose.onNode(hasText("Loading tasks…") and SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assertExists()
        assertTrue("no Add task button while loading", compose.hasNoDescription("Add task"))
        demo(screen = "loading", theme = "dark")
        capture("android-62-loading-dark")
        TestSupport.setFontScale("2.0")
        try {
            demo(screen = "loading")
            capture("android-63-loading-largefont")
        } finally {
            TestSupport.setFontScale("1.0")
        }
    }
}
