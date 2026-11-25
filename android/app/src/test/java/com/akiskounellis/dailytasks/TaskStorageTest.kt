package com.akiskounellis.dailytasks

import com.akiskounellis.dailytasks.data.TaskCodec
import com.akiskounellis.dailytasks.data.TaskItem
import com.akiskounellis.dailytasks.data.TaskRepository
import com.akiskounellis.dailytasks.data.TaskRepository.LoadResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

/** Saved-data handling (UAT D-08): damaged tasks are skipped and counted, the rest are kept, the original is backed up. */
class TaskStorageTest {
    private lateinit var dir: File
    private val file get() = File(dir, "tasks.json")
    private val backup get() = File(dir, "tasks-unreadable-1800000000000.json")
    private val repository get() = TaskRepository(file) { 1_800_000_000_000L }

    private val valid = """{"id":"t1","title":"Book dentist","notes":"","due":"2026-11-26","done":false,"completedAt":null,"createdAt":1790000000000}"""

    @Before fun setUp() {
        dir = Files.createTempDirectory("tasks").toFile()
    }

    @After fun tearDown() {
        dir.deleteRecursively()
    }

    @Test fun missingFileIsAFirstLaunch() {
        assertEquals(LoadResult.NoFile, repository.load())
    }

    @Test fun saveAndLoadRoundTrip() {
        val task = TaskItem(id = "t2", title = "Renew car registration", notes = "Form B", due = LocalDate.of(2026, 11, 26), createdAt = 1L)
        repository.save(listOf(task))
        assertEquals(LoadResult.Loaded(listOf(task)), repository.load())
    }

    @Test fun damagedTasksAreSkippedAndTheRestKept() {
        // No title, a number for an id, a bad date, and an entry that isn't a task at all.
        file.writeText("""[$valid,{"id":"t3"},{"id":7,"title":"x"},{"id":"t4","title":"y","due":"soon"},42]""")
        val result = repository.load() as LoadResult.Partial
        assertEquals(listOf("Book dentist"), result.tasks.map { it.title })
        assertEquals(4, result.skipped)
        // The original is backed up and the file now holds only the readable task.
        assertTrue(backup.exists())
        assertEquals(LoadResult.Loaded(result.tasks), repository.load())
    }

    @Test fun aFileThatIsNotATaskListIsBackedUp() {
        file.writeText("{ not json")
        assertEquals(LoadResult.Unreadable, repository.load())
        assertFalse(file.exists())
        assertTrue(backup.exists())
    }

    @Test fun aFileThatCantBeReadIsLeftAlone() {
        // A directory in place of the file can't be read as text.
        file.mkdirs()
        assertEquals(LoadResult.Failed, repository.load())
        assertTrue(file.isDirectory)
    }

    @Test fun codecRejectsTextThatIsNotAList() {
        assertNull(TaskCodec.decode("""{"id":"t1"}"""))
        assertEquals(TaskCodec.Decoded(emptyList(), 0), TaskCodec.decode("[]"))
    }
}
