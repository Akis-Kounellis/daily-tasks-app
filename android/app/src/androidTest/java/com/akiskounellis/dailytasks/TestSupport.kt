package com.akiskounellis.dailytasks

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.app.UiAutomation
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlin.math.abs

/** Shared helpers for the instrumented tests. */
object TestSupport {
    val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    val tasksFile: File get() = File(context.filesDir, "tasks.json")

    /** A clean install state: no saved tasks, onboarding done (or not), light theme. */
    fun reset(onboarded: Boolean = true, theme: String = "LIGHT") {
        dismissSystemDialogs()
        tasksFile.deleteRecursively()
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
            .clear().putBoolean("onboarded", onboarded).putString("themePref", theme).commit()
    }

    fun shell(command: String): String {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { String(it.readBytes()) }
    }

    /**
     * Sets the system's dark theme. When it actually changes, waits for the change to reach this process and gives the
     * system UI time to restyle, so the app isn't launched (and captured) in the middle of the switch.
     */
    fun setSystemDark(dark: Boolean) {
        val want = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        fun current() = context.applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (current() == want && shell("cmd uimode night").contains(if (dark) "yes" else "no")) return
        shell("cmd uimode night " + if (dark) "yes" else "no")
        val deadline = System.currentTimeMillis() + 5_000
        while (current() != want && System.currentTimeMillis() < deadline) Thread.sleep(100)
        Thread.sleep(1_500)
    }

    /** Sets the system font scale. When it actually changes, waits while the system UI restarts for it. */
    fun setFontScale(scale: String) {
        if (shell("settings get system font_scale").trim().toFloatOrNull() == scale.toFloat()) return
        shell("settings put system font_scale $scale")
        Thread.sleep(4_000)
    }

    /**
     * Full-screen capture (status bar included) to the app's external files, pulled by android/ci/ui-tests.sh.
     * A capture that fails makes the test fail, so a missing screenshot can't go unnoticed.
     */
    fun screenshot(compose: ComposeTestRule, name: String, settleMillis: Long = 800): Bitmap {
        compose.waitForIdle()
        Thread.sleep(settleMillis)
        dismissSystemDialogs()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val bitmap = automation.takeScreenshot() ?: run { Thread.sleep(500); automation.takeScreenshot() }
            ?: throw AssertionError("Screenshot $name could not be taken")
        save(name, bitmap)
        return bitmap
    }

    /**
     * Captures [name] once [text] is really on screen. The capture comes from the system's compositor, so the text being
     * in the app's UI tree (and Compose being idle) doesn't prove the app's frame is showing yet: in run 47121831494 the
     * empty state was captured as a frame with nothing of the app in it. After the usual settle time this captures until
     * the pixels inside the text's bounds are not one flat colour and are unchanged from the previous capture, every
     * 250 ms for up to 5 s, and fails if that never happens. What it found is written to capture-readiness.txt, which
     * android/ci/ui-tests.sh prints to the job log.
     */
    fun screenshotOnceOnScreen(compose: ComposeTestRule, scenario: ActivityScenario<*>, name: String, text: String) {
        compose.waitForIdle()
        Thread.sleep(800)
        dismissSystemDialogs()
        val bounds = compose.onAllNodesWithText(text).fetchSemanticsNodes().first().boundsInWindow
        val origin = IntArray(2)
        scenario.onActivity { activity -> activity.window.decorView.getLocationOnScreen(origin) }
        val area = android.graphics.Rect(
            origin[0] + bounds.left.toInt(), origin[1] + bounds.top.toInt(),
            origin[0] + bounds.right.toInt(), origin[1] + bounds.bottom.toInt(),
        )
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val start = System.currentTimeMillis()
        var captures = 0
        var firstShowedText: Boolean? = null
        var previous: IntArray? = null
        var shot: Bitmap? = null
        var ready = false
        while (true) {
            val current = automation.takeScreenshot()
            captures++
            if (current != null) {
                val pixels = pixelsIn(current, area)
                val detail = hasDetail(pixels)
                if (firstShowedText == null) firstShowedText = detail
                ready = detail && previous?.contentEquals(pixels) == true
                previous = pixels
                shot = current
            }
            if (ready || System.currentTimeMillis() - start >= 5_000) break
            Thread.sleep(250)
        }
        val waited = System.currentTimeMillis() - start
        val first = when (firstShowedText) { true -> "showed the text"; false -> "did NOT show the text"; null -> "failed" }
        File(context.getExternalFilesDir(null), "capture-readiness.txt").appendText(
            "$name: first capture after the usual 800 ms $first; " +
                (if (ready) "on screen and steady after a further $waited ms" else "not steadily on screen within $waited ms") +
                " ($captures captures)\n",
        )
        if (!ready) throw AssertionError("$name: \"$text\" is in the UI tree but wasn't steadily on screen within 5 s")
        save(name, shot!!)
    }

    /** Every second pixel of [area] in [shot] (empty when the area is off screen). */
    private fun pixelsIn(shot: Bitmap, area: android.graphics.Rect): IntArray {
        val r = android.graphics.Rect(area)
        if (!r.intersect(0, 0, shot.width, shot.height)) return IntArray(0)
        val out = ArrayList<Int>()
        for (y in r.top until r.bottom step 2) for (x in r.left until r.right step 2) out.add(shot.getPixel(x, y))
        return out.toIntArray()
    }

    /** True when [pixels] aren't one flat colour: something with at least 3:1 contrast, such as text, is drawn there. */
    private fun hasDetail(pixels: IntArray): Boolean =
        pixels.isNotEmpty() && pixels.any { contrast(it, pixels[0]) >= 3.0 }

    fun save(name: String, bitmap: Bitmap) {
        val dir = File(context.getExternalFilesDir(null), "ui-screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Test automation that can see every window on screen (system dialogs and the keyboard included). */
    private fun allWindowsAutomation(): UiAutomation {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val info = automation.serviceInfo
        if ((info.flags and AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS) == 0) {
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            automation.serviceInfo = info
        }
        return automation
    }

    /** True while the on-screen keyboard's window is showing. */
    fun imeShown(): Boolean = allWindowsAutomation().windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }

    /**
     * Closes a system "isn't responding" dialog about another app (on a freshly started CI emulator it can be the
     * launcher) by choosing Wait, so it can't cover the app, dim the captures or keep the keyboard away. Each one is
     * noted in system-dialogs.txt beside the captures. Dialogs about this app are left alone.
     */
    fun dismissSystemDialogs() {
        val automation = allWindowsAutomation()
        repeat(3) {
            val dialog = automation.windows.mapNotNull { it.root }.firstOrNull { root ->
                root.packageName?.toString() != context.packageName &&
                    root.findAccessibilityNodeInfosByText("responding").isNotEmpty() &&
                    root.findAccessibilityNodeInfosByText("Wait").isNotEmpty()
            } ?: return
            val title = dialog.findAccessibilityNodeInfosByText("responding").firstOrNull()?.text
            if (title?.contains(context.applicationInfo.loadLabel(context.packageManager)) == true) return
            var wait: AccessibilityNodeInfo? = dialog.findAccessibilityNodeInfosByText("Wait").first()
            while (wait != null && !wait.isClickable) wait = wait.parent
            val clicked = wait?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
            File(context.getExternalFilesDir(null), "ui-screens").apply { mkdirs() }.resolve("system-dialogs.txt")
                .appendText("\"$title\": ${if (clicked) "chose Wait" else "could not choose Wait"}\n")
            Thread.sleep(1_000)
        }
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

    /** Contrast ratio of two colours, as in WCAG (1 to 21). */
    fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = luminance(a).let { la -> luminance(b).let { lb -> maxOf(la, lb) to minOf(la, lb) } }
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Height in pixels of the status bar of the scenario's activity window. */
    fun statusBarBottom(scenario: ActivityScenario<*>): Int {
        var bottom = 0
        scenario.onActivity { activity ->
            val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
            bottom = insets?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
        }
        return bottom
    }

    /**
     * How well the status bar's clock and icons stand out in a full-screen [shot]: the highest contrast between the
     * bar's background (sampled at its top centre, where nothing is drawn) and any pixel in the bar. Light icons on a
     * light background, or dark on dark, stay close to 1.
     */
    fun statusBarIconContrast(shot: Bitmap, statusBottom: Int): Double {
        val background = shot.getPixel(shot.width / 2, 2)
        var best = 1.0
        for (y in 0 until statusBottom step 2) for (x in 0 until shot.width step 2) {
            best = maxOf(best, contrast(shot.getPixel(x, y), background))
        }
        return best
    }

    /**
     * Fails unless the status bar's icons stand out (3:1, the WCAG minimum for graphics). On a failure it captures the
     * screen again 3 s later ("-after-3s"), so the report shows whether the fault lasts or was a moment in a change.
     */
    fun assertStatusBarIconsVisible(name: String, shot: Bitmap, statusBottom: Int) {
        val ratio = statusBarIconContrast(shot, statusBottom)
        if (statusBottom > 0 && ratio >= 3.0) return
        Thread.sleep(3_000)
        val later = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val laterRatio = later?.let { save("$name-after-3s", it); statusBarIconContrast(it, statusBottom) }
        throw AssertionError(
            "$name: status bar icons contrast %.2f:1, %s 3 s later (status bar %d px)"
                .format(ratio, laterRatio?.let { "%.2f:1".format(it) } ?: "no capture", statusBottom),
        )
    }

    /**
     * Captures [name] once the status bar's icons stand out, checking every quarter second for up to 5 s after the
     * first capture, and fails if they don't. How long that took is added to status-bar-timing.txt beside the
     * captures, so a delay is recorded rather than hidden.
     */
    fun screenshotWithVisibleStatusBar(compose: ComposeTestRule, name: String, statusBottom: Int, settleMillis: Long = 800): Bitmap {
        var shot = screenshot(compose, name, settleMillis)
        val start = System.currentTimeMillis()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        while (statusBottom > 0 && statusBarIconContrast(shot, statusBottom) < 3.0 && System.currentTimeMillis() - start < 5_000) {
            Thread.sleep(250)
            shot = automation.takeScreenshot() ?: shot
        }
        val waited = System.currentTimeMillis() - start
        val ratio = statusBarIconContrast(shot, statusBottom)
        File(context.getExternalFilesDir(null), "ui-screens/status-bar-timing.txt").appendText(
            "$name: " + when {
                statusBottom > 0 && ratio < 3.0 -> "icons still below 3:1 after $waited ms"
                waited < 250 -> "icons visible in the first capture"
                else -> "icons visible after a further $waited ms"
            } + " (%.2f:1)\n".format(ratio),
        )
        assertStatusBarIconsVisible(name, shot, statusBottom)
        save(name, shot)
        return shot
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
