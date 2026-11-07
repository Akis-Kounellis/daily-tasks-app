package com.akiskounellis.dailytasks.data

import java.time.LocalDate
import java.util.UUID

/** One task. `due` is a calendar day, or null for "No date". Times are epoch milliseconds. */
data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val due: LocalDate? = null,
    val done: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class ThemePref { SYSTEM, LIGHT, DARK }

enum class TaskFilter(val label: String) { ALL("All"), ACTIVE("Active"), COMPLETED("Completed") }

enum class SectionKind(val title: String) {
    OVERDUE("Overdue"), TODAY("Today"), UPCOMING("Upcoming"), NO_DATE("No date"), COMPLETED("Completed")
}
