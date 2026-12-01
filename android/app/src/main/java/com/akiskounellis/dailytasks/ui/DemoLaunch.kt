package com.akiskounellis.dailytasks.ui

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.Context
import com.akiskounellis.dailytasks.data.TaskItem
import com.akiskounellis.dailytasks.data.ThemePref
import java.time.LocalDate
import java.time.ZoneId

/**
 * Debug-only launch hooks for screenshots and UI checks (ignored in release builds, which are not debuggable).
 *   adb shell am start -n com.akiskounellis.dailytasks/.MainActivity --ez demo true --es screen today|detail|new|welcome|loading --es theme light|dark
 * "loading" keeps the Today screen in its loading state (no sample tasks), for screenshots of the real screen.
 */
data class DemoLaunch(val screen: String, val theme: ThemePref?) {
    companion object {
        fun from(context: Context, intent: Intent?): DemoLaunch? {
            val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            if (!debuggable || intent?.getBooleanExtra("demo", false) != true) return null
            val theme = when (intent.getStringExtra("theme")) {
                "dark" -> ThemePref.DARK
                "light" -> ThemePref.LIGHT
                else -> null
            }
            return DemoLaunch(intent.getStringExtra("screen") ?: "today", theme)
        }

        fun sampleTasks(): List<TaskItem> {
            val today = LocalDate.now()
            fun at(n: Long) = today.plusDays(n).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            return listOf(
                TaskItem(id = "t1", title = "Submit Q4 budget draft to Priya", notes = "Include the revised travel line items and the two vendor quotes from Tuesday.", due = today, createdAt = at(-3)),
                TaskItem(id = "t2", title = "Renew car registration", notes = "Online at the DMV portal. Have the insurance card and current mileage ready.", due = today.minusDays(2), createdAt = at(-9)),
                TaskItem(id = "t3", title = "Review pull request #482", notes = "Auth token refresh: check the edge cases for expired sessions.", due = today, createdAt = at(-1)),
                TaskItem(id = "t4", title = "Book dentist appointment", notes = "Dr. Alvarez’s office. Ask about Saturday morning slots.", due = today.plusDays(1), createdAt = at(-4)),
                TaskItem(id = "t5", title = "Prepare slides for Monday stand-up", due = today.plusDays(3), createdAt = at(-2)),
                TaskItem(id = "t6", title = "Call Mom about Thanksgiving plans", due = null, createdAt = at(-6)),
                TaskItem(id = "t7", title = "Pick up dry cleaning", notes = "Ticket #2291: two shirts and the navy blazer.", due = today, done = true, completedAt = at(0), createdAt = at(-2)),
                TaskItem(id = "t8", title = "Order replacement water filter", due = today.minusDays(1), done = true, completedAt = at(-1), createdAt = at(-5)),
            )
        }
    }
}
