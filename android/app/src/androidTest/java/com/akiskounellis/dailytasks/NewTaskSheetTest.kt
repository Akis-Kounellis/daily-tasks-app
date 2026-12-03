package com.akiskounellis.dailytasks

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.akiskounellis.dailytasks.TestSupport.context
import com.akiskounellis.dailytasks.TestSupport.tasksFile
import com.akiskounellis.dailytasks.ui.NEW_TASK_FORM_TAG
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The New task sheet with the keyboard: its top edge stays below the status bar (Issue A), and after a validation
 * error and the keyboard closing it settles at its normal height over a dimmed screen (Issue B). Every check and
 * capture waits for the settled layout, never a moment in a transition.
 */
@RunWith(AndroidJUnit4::class)
class NewTaskSheetTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null
    private val form = hasTestTag(NEW_TASK_FORM_TAG)
    private val title get() = compose.onAllNodes(hasSetTextAction())[0]

    @Before fun setUp() {
        TestSupport.reset()
        // Show the on-screen keyboard even when the emulator also reports a hardware keyboard.
        TestSupport.shell("settings put secure show_ime_with_hard_keyboard 1")
    }

    @After fun tearDown() {
        scenario?.close()
        tasksFile.deleteRecursively()
        TestSupport.setSystemDark(false)
        TestSupport.setFontScale("1.0")
    }

    /** Debug demo launch straight into the New task sheet, in the app's [theme] over a light or dark system. */
    private fun openSheet(theme: String = "light", systemDark: Boolean = theme == "dark") {
        scenario?.close()
        TestSupport.setSystemDark(systemDark)
        val intent = Intent(context, MainActivity::class.java)
            .putExtra("demo", true).putExtra("screen", "new").putExtra("theme", theme)
        scenario = ActivityScenario.launch(intent)
        compose.waitForText("New task")
    }

    private fun statusBarBottom() = TestSupport.statusBarBottom(scenario!!)

    private fun showKeyboard() {
        TestSupport.dismissSystemDialogs()
        title.performClick()
        compose.waitUntil(10_000) { TestSupport.imeShown() }
    }

    /**
     * Captures the settled screen and checks that the sheet's top edge is below the status bar, and that the status
     * bar's icons stand out against the dimmed screen behind them. The capture waits, within the usual bounded 5 s, for
     * the system to draw the icons the app asks for: right after a theme or font-scale change the system UI can still
     * show the previous appearance (OBS-04, run 47128767874: 2.35:1 at first, 4.18:1, the normal value, 3 s later).
     * The wait is recorded in status-bar-timing.txt, and the 3:1 check and its -after-3s diagnostic are unchanged.
     */
    private fun captureSettled(name: String): Pair<Bitmap, Int> {
        val bounds = compose.waitForSettledBounds(form)
        val status = statusBarBottom()
        assertTrue("$name: status bar height measured", status > 0)
        val shot = TestSupport.screenshotWithVisibleStatusBar(compose, name, status, settleMillis = 600)
        val top = TestSupport.sheetTop(shot, bounds.top.toInt() - 4)
        assertTrue("$name: sheet top ($top px) is below the status bar ($status px)", top >= status)
        return shot to top
    }

    @Test fun keyboardValidationAndDismissalSettleBelowTheStatusBar() {
        openSheet()
        captureSettled("android-24-new-task-settled")

        showKeyboard()
        captureSettled("android-25-new-task-keyboard")

        // The keyboard's Done key with no title: the error shows, focus stays on the title, the keyboard stays open.
        title.performImeAction()
        compose.waitForText("Enter a title for this task")
        title.assertIsFocused()
        assertTrue("keyboard stays open after the validation error", TestSupport.imeShown())
        captureSettled("android-26-validation-keyboard")

        // Back closes the keyboard first, not the sheet.
        TestSupport.shell("input keyevent KEYCODE_BACK")
        compose.waitUntil(10_000) { !TestSupport.imeShown() }
        val (shot, top) = captureSettled("android-27-validation-keyboard-hidden")
        compose.onNodeWithText("Enter a title for this task").assertExists()

        // Settled at its normal height: the sheet reaches the bottom of the screen, and the backdrop dims the
        // screen above it.
        val x = shot.width / 4
        val surface = shot.getPixel(x, top + 4)
        assertTrue("sheet reaches the bottom of the screen", TestSupport.similar(shot.getPixel(x, shot.height - 2), surface, 16))
        val above = shot.getPixel(x, maxOf(statusBarBottom(), top - 48))
        assertTrue(
            "backdrop dims the screen above the sheet",
            TestSupport.luminance(above) < TestSupport.luminance(surface) * 0.75,
        )

        // Editing continues as normal.
        title.performTextInput("Plan the quarterly review")
        title.performImeAction()
        compose.waitForNoText("New task")
        compose.waitForText("Plan the quarterly review")
    }

    /** The app's theme differing from the system's, both ways, and large text. */
    @Test fun otherThemesAndLargeTextAlsoStayBelowTheStatusBar() {
        openSheet(theme = "dark", systemDark = false)
        showKeyboard()
        captureSettled("android-28-new-task-keyboard-dark-app-light-system")

        openSheet(theme = "light", systemDark = true)
        showKeyboard()
        captureSettled("android-28b-new-task-keyboard-light-app-dark-system")

        TestSupport.setFontScale("2.0")
        openSheet()
        showKeyboard()
        captureSettled("android-29-new-task-keyboard-largefont")
    }
}
