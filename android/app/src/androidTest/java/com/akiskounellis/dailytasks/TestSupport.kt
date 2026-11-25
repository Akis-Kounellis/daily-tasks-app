package com.akiskounellis.dailytasks

import android.content.Context
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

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
     * Animations run on the test clock, so it is advanced to let transitions and snackbars finish appearing
     * (a real-time wait alone can capture them half-way), then a short real wait lets the frame draw.
     */
    fun screenshot(compose: ComposeTestRule, name: String, settleMillis: Long = 800) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(settleMillis)
        compose.waitForIdle()
        Thread.sleep(300)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        save(name, bitmap)
    }

    fun save(name: String, bitmap: Bitmap) {
        val dir = File(context.getExternalFilesDir(null), "ui-screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
