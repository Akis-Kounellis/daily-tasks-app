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
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
        TestSupport.shell("cmd uimode night no")
        TestSupport.shell("settings put system font_scale 1.0")
    }

    /** Debug demo launch straight into the New task sheet, in the app's [theme] over a light or dark system. */
    private fun openSheet(theme: String = "light", systemDark: Boolean = theme == "dark") {
        TestSupport.shell("cmd uimode night " + if (systemDark) "yes" else "no")
        scenario?.close()
        val intent = Intent(context, MainActivity::class.java)
            .putExtra("demo", true).putExtra("screen", "new").putExtra("theme", theme)
        scenario = ActivityScenario.launch(intent)
        compose.waitForText("New task")
    }

    private fun statusBarBottom(): Int {
        var bottom = 0
        scenario!!.onActivity { activity ->
            val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
            bottom = insets?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
        }
        return bottom
    }

    private fun showKeyboard() {
        title.performClick()
        compose.waitUntil(10_000) { TestSupport.imeShown() }
    }

    /** Captures the settled screen and checks that the sheet's top edge is below the status bar. */
    private fun captureSettled(name: String): Pair<Bitmap, Int> {
        val bounds = compose.waitForSettledBounds(form)
        val shot = TestSupport.screenshot(compose, name, settleMillis = 600)
        val top = TestSupport.sheetTop(shot, bounds.top.toInt() - 4)
        val status = statusBarBottom()
        assertTrue("$name: status bar height measured", status > 0)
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

    @Test fun darkAppOnLightSystemAndLargeTextAlsoStayBelowTheStatusBar() {
        openSheet(theme = "dark", systemDark = false)
        showKeyboard()
        captureSettled("android-28-new-task-keyboard-dark-app-light-system")

        TestSupport.shell("settings put system font_scale 2.0")
        Thread.sleep(4000) // the system UI restarts for the new font scale
        openSheet()
        showKeyboard()
        captureSettled("android-29-new-task-keyboard-largefont")
    }
}
