package com.akiskounellis.dailytasks

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.view.accessibility.AccessibilityWindowInfo
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlin.math.abs

/** Shared helpers for the instrumented tests. */
object TestSupport {
    val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    val tasksFile: File get() = File(context.filesDir, "tasks.json")

    /** A clean install state: no saved tasks, onboarding done (or not), light theme. */
    fun reset(onboarded: Boolean = true, theme: String = "LIGHT") {
        tasksFile.deleteRecursively()
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
            .clear().putBoolean("onboarded", onboarded).putString("themePref", theme).commit()
    }

    fun shell(command: String) {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
    }

    /**
     * Full-screen capture (status bar included) to the app's external files, pulled by android/ci/ui-tests.sh.
     * A capture that fails makes the test fail, so a missing screenshot can't go unnoticed.
     */
    fun screenshot(compose: ComposeTestRule, name: String, settleMillis: Long = 800): Bitmap {
        compose.waitForIdle()
        Thread.sleep(settleMillis)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val bitmap = automation.takeScreenshot() ?: run { Thread.sleep(500); automation.takeScreenshot() }
            ?: throw AssertionError("Screenshot $name could not be taken")
        save(name, bitmap)
        return bitmap
    }

    fun save(name: String, bitmap: Bitmap) {
        val dir = File(context.getExternalFilesDir(null), "ui-screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** True while the on-screen keyboard's window is showing. */
    fun imeShown(): Boolean {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val info = automation.serviceInfo
        if ((info.flags and AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS) == 0) {
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            automation.serviceInfo = info
        }
        return automation.windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
    }

    /** Whether two colours match within [tolerance] per channel. */
    fun similar(a: Int, b: Int, tolerance: Int = 10) =
        abs(Color.red(a) - Color.red(b)) <= tolerance &&
            abs(Color.green(a) - Color.green(b)) <= tolerance &&
            abs(Color.blue(a) - Color.blue(b)) <= tolerance

    /** Relative luminance (0 to 1) of a colour, as in WCAG. */
    fun luminance(color: Int): Double {
        fun channel(c: Int) = (c / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
        return 0.2126 * channel(Color.red(color)) + 0.7152 * channel(Color.green(color)) + 0.0722 * channel(Color.blue(color))
    }

    /**
     * The top edge of a sheet in a full-screen [shot]: from a point [insideY] on the sheet's surface, at a quarter of
     * the width (clear of the drag handle and the rounded corners), scans up while the colour stays the sheet's.
     */
    fun sheetTop(shot: Bitmap, insideY: Int): Int {
        val x = shot.width / 4
        val surface = shot.getPixel(x, insideY)
        var y = insideY
        // The sheet's surface is one flat colour, so a tight tolerance finds its edge even against a dark backdrop.
        while (y > 0 && similar(shot.getPixel(x, y - 1), surface, tolerance = 5)) y--
        return y
    }
}

fun ComposeTestRule.waitForText(text: String, timeoutMillis: Long = 8_000) =
    waitUntil(timeoutMillis) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.waitForNoText(text: String, timeoutMillis: Long = 8_000) =
    waitUntil(timeoutMillis) { onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

fun ComposeTestRule.waitForDescription(description: String, timeoutMillis: Long = 8_000) =
    waitUntil(timeoutMillis) { onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.hasNoDescription(description: String) =
    onAllNodesWithContentDescription(description).fetchSemanticsNodes().isEmpty()

/**
 * Waits until the node's position in its window has stopped changing for [stableMillis], so a capture or a check
 * sees the settled layout rather than a moment in a transition (sheet animation, keyboard showing or hiding).
 * Returns the settled bounds.
 */
fun ComposeTestRule.waitForSettledBounds(matcher: SemanticsMatcher, stableMillis: Long = 800, timeoutMillis: Long = 10_000): Rect {
    var last: Rect? = null
    var since = System.currentTimeMillis()
    waitUntil(timeoutMillis) {
        val bounds = onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.boundsInWindow
        val now = System.currentTimeMillis()
        if (bounds != last) {
            last = bounds
            since = now
        }
        bounds != null && now - since >= stableMillis
    }
    return last!!
}
