package com.akiskounellis.dailytasks

import com.akiskounellis.dailytasks.data.SectionKind
import com.akiskounellis.dailytasks.data.TaskFilter
import com.akiskounellis.dailytasks.data.TaskItem
import com.akiskounellis.dailytasks.data.TaskLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class TaskLogicTest {
    private val today = LocalDate.of(2026, 11, 7)
    private fun millis(d: LocalDate) = d.atStartOfDay(ZoneId.systemDefault()).plusHours(12).toInstant().toEpochMilli()

    @Test fun sectionsByDueDate() {
        assertEquals(SectionKind.OVERDUE, TaskLogic.activeSection(TaskItem(title = "a", due = today.minusDays(2)), today))
        assertEquals(SectionKind.TODAY, TaskLogic.activeSection(TaskItem(title = "b", due = today), today))
        assertEquals(SectionKind.UPCOMING, TaskLogic.activeSection(TaskItem(title = "c", due = today.plusDays(1)), today))
        assertEquals(SectionKind.NO_DATE, TaskLogic.activeSection(TaskItem(title = "d"), today))
    }

    @Test fun groupsRespectFilterAndSettling() {
        val open = TaskItem(id = "1", title = "open", due = today)
        val done = TaskItem(id = "2", title = "done", due = today, done = true, completedAt = millis(today))
        val all = TaskLogic.groups(listOf(open, done), TaskFilter.ALL, emptySet(), today)
        assertEquals(listOf(SectionKind.TODAY, SectionKind.COMPLETED), all.map { it.kind })
        val active = TaskLogic.groups(listOf(open, done), TaskFilter.ACTIVE, emptySet(), today)
        assertEquals(listOf(SectionKind.TODAY), active.map { it.kind })
        // A just-completed task stays in its active section while settling.
        val settling = TaskLogic.groups(listOf(open, done), TaskFilter.ALL, setOf("2"), today)
        assertEquals(2, settling.first { it.kind == SectionKind.TODAY }.items.size)
        assertTrue(settling.none { it.kind == SectionKind.COMPLETED })
    }

    @Test fun allDoneNeedsEveryTaskInTodaysSet() {
        val a = TaskItem(id = "a", title = "a", due = today, done = true, completedAt = millis(today))
        val b = TaskItem(id = "b", title = "b", due = today.minusDays(1))
        assertFalse(TaskLogic.allDone(listOf(a, b), today))
        val bDone = b.copy(done = true, completedAt = millis(today))
        assertTrue(TaskLogic.allDone(listOf(a, bDone), today))
        assertFalse(TaskLogic.allDone(listOf(TaskItem(title = "later", due = today.plusDays(2))), today))
    }

    @Test fun sortPutsDatedFirst() {
        val noDate = TaskItem(id = "n", title = "n", createdAt = 1)
        val later = TaskItem(id = "l", title = "l", due = today.plusDays(3), createdAt = 2)
        val soon = TaskItem(id = "s", title = "s", due = today.plusDays(1), createdAt = 3)
        assertEquals(listOf("s", "l", "n"), TaskLogic.sortActive(listOf(noDate, later, soon)).map { it.id })
    }

    @Test fun nextDayStartsJustAfterMidnight() {
        val athens = ZoneId.of("Europe/Athens")
        val evening = ZonedDateTime.of(2026, 11, 25, 23, 59, 0, 0, athens)
        assertEquals(61_000L, TaskLogic.millisUntilNextDay(evening))
        // The night clocks go back (25 Oct 2026 in Athens) is 25 hours long.
        val beforeChange = ZonedDateTime.of(2026, 10, 24, 23, 0, 0, 0, athens)
        assertEquals(3_601_000L, TaskLogic.millisUntilNextDay(beforeChange))
        val dayBefore = ZonedDateTime.of(2026, 10, 25, 0, 0, 1, 0, athens)
        assertEquals(25 * 3_600_000L, TaskLogic.millisUntilNextDay(dayBefore))
    }

    @Test fun metaTexts() {
        assertEquals("Due 2 days ago", TaskLogic.meta(TaskItem(title = "x", due = today.minusDays(2)), today)?.text)
        assertEquals("Due yesterday", TaskLogic.meta(TaskItem(title = "x", due = today.minusDays(1)), today)?.text)
        assertEquals("Tomorrow", TaskLogic.meta(TaskItem(title = "x", due = today.plusDays(1)), today)?.text)
        assertEquals("Completed today", TaskLogic.meta(TaskItem(title = "x", done = true, completedAt = millis(today)), today)?.text)
        assertEquals("Wed, Nov 11", TaskLogic.short(LocalDate.of(2026, 11, 11), today, Locale.US))
        assertEquals("Mon, Jan 4, 2027", TaskLogic.short(LocalDate.of(2027, 1, 4), today, Locale.US))
    }
}
