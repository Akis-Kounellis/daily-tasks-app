package com.akiskounellis.dailytasks.data

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Pure date and grouping rules shared by the screens (covered by unit tests). */
object TaskLogic {
    fun dayOf(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun diff(date: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)

    /** Time until just after the next local midnight (00:00:01), when the screens move to the new day (UAT D-07). */
    fun millisUntilNextDay(now: ZonedDateTime): Long {
        val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusSeconds(1)
        return Duration.between(now, next).toMillis().coerceAtLeast(1)
    }

    /** "Sat, Nov 7", with the year when it is not the current year. */
    fun short(date: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String {
        val pattern = if (date.year == today.year) "EEE, MMM d" else "EEE, MMM d, yyyy"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun long(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale))

    fun isOverdue(task: TaskItem, today: LocalDate): Boolean =
        !task.done && task.due != null && diff(task.due, today) < 0

    /** Section for an open task (or a just-completed task that is still settling in place). */
    fun activeSection(task: TaskItem, today: LocalDate): SectionKind {
        val due = task.due ?: return SectionKind.NO_DATE
        val n = diff(due, today)
        return when {
            n < 0 -> SectionKind.OVERDUE
            n == 0L -> SectionKind.TODAY
            else -> SectionKind.UPCOMING
        }
    }

    /** "Today's tasks" for the All done card: due today, or overdue and still open or completed today. */
    fun inTodaySet(task: TaskItem, today: LocalDate): Boolean {
        val due = task.due ?: return false
        val n = diff(due, today)
        if (n == 0L) return true
        if (n > 0) return false
        if (!task.done) return true
        return task.completedAt?.let { dayOf(it) == today } ?: false
    }

    fun sortActive(tasks: List<TaskItem>): List<TaskItem> =
        tasks.sortedWith(compareBy<TaskItem>({ it.due == null }, { it.due }, { it.createdAt }))

    data class Group(val kind: SectionKind, val items: List<TaskItem>)

    fun groups(tasks: List<TaskItem>, filter: TaskFilter, settling: Set<String>, today: LocalDate): List<Group> {
        val result = mutableListOf<Group>()
        if (filter != TaskFilter.COMPLETED) {
            val active = sortActive(tasks.filter { !it.done || it.id in settling })
            for (kind in listOf(SectionKind.OVERDUE, SectionKind.TODAY, SectionKind.UPCOMING, SectionKind.NO_DATE)) {
                val items = active.filter { activeSection(it, today) == kind }
                if (items.isNotEmpty()) result += Group(kind, items)
            }
        }
        if (filter != TaskFilter.ACTIVE) {
            val done = tasks.filter { it.done && it.id !in settling }.sortedByDescending { it.completedAt ?: 0L }
            if (done.isNotEmpty()) result += Group(SectionKind.COMPLETED, done)
        }
        return result
    }

    fun allDone(tasks: List<TaskItem>, today: LocalDate): Boolean {
        val set = tasks.filter { inTodaySet(it, today) }
        return set.isNotEmpty() && set.all { it.done }
    }

    fun laterOpen(tasks: List<TaskItem>, today: LocalDate): Int =
        tasks.count { !it.done && (it.due == null || diff(it.due, today) > 0) }

    /** Row subtitle: completion, due status or the first line of the notes. */
    data class Meta(val text: String, val icon: MetaIcon?, val overdue: Boolean)
    enum class MetaIcon { CHECK, CALENDAR }

    fun meta(task: TaskItem, today: LocalDate): Meta? {
        if (task.done) {
            val day = task.completedAt?.let { dayOf(it) } ?: today
            val n = diff(day, today)
            val text = when (n) {
                0L -> "Completed today"
                -1L -> "Completed yesterday"
                else -> "Completed ${short(day, today)}"
            }
            return Meta(text, MetaIcon.CHECK, false)
        }
        val due = task.due
        if (due != null) {
            val n = diff(due, today)
            if (n < 0) return Meta(if (n == -1L) "Due yesterday" else "Due ${-n} days ago", MetaIcon.CALENDAR, true)
            if (n > 0) return Meta(if (n == 1L) "Tomorrow" else short(due, today), MetaIcon.CALENDAR, false)
        }
        return if (task.notes.isNotBlank()) Meta(task.notes, null, false) else null
    }
}
