package com.akiskounellis.dailytasks.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.time.LocalDate

/** Stores tasks as JSON in the app's private files directory. Nothing leaves the device. */
class TaskRepository(private val file: File, private val now: () -> Long = System::currentTimeMillis) {
    constructor(context: Context) : this(File(context.filesDir, "tasks.json"))

    sealed interface LoadResult {
        /** No saved file yet (first launch). */
        data object NoFile : LoadResult
        /** Every saved task was read. */
        data class Loaded(val tasks: List<TaskItem>) : LoadResult
        /** Some saved tasks were damaged and skipped; the rest are kept and the original is backed up (UAT D-08). */
        data class Partial(val tasks: List<TaskItem>, val skipped: Int) : LoadResult
        /** The file isn't a task list at all. It is moved to a backup and the list starts empty. */
        data object Unreadable : LoadResult
        /** The file exists but couldn't be read. Nothing was changed, so loading can be tried again. */
        data object Failed : LoadResult
    }

    fun load(): LoadResult {
        if (!file.exists()) return LoadResult.NoFile
        val text = try {
            file.readText()
        } catch (e: IOException) {
            return LoadResult.Failed
        }
        val decoded = TaskCodec.decode(text)
        if (decoded == null) {
            file.renameTo(backupFile())
            return LoadResult.Unreadable
        }
        if (decoded.skipped == 0) return LoadResult.Loaded(decoded.tasks)
        // Keep the original as a backup, then keep only the readable tasks.
        runCatching { file.copyTo(backupFile()) }
        runCatching { save(decoded.tasks) }
        return LoadResult.Partial(decoded.tasks, decoded.skipped)
    }

    /** Writes through a temporary file, so a failed write never leaves a half-written list. Callers serialise saves. */
    @Throws(IOException::class)
    fun save(tasks: List<TaskItem>) {
        val text = TaskCodec.encode(tasks)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }

    private fun backupFile() = File(file.parentFile, "tasks-unreadable-${now()}.json")
}

/** JSON form of the task list. Each task is read on its own, so one damaged entry doesn't cost the others. */
object TaskCodec {
    data class Decoded(val tasks: List<TaskItem>, val skipped: Int)

    /** Returns null when the text isn't a list at all. */
    fun decode(text: String): Decoded? {
        val array = try {
            JSONArray(text)
        } catch (e: JSONException) {
            return null
        }
        val tasks = ArrayList<TaskItem>(array.length())
        var skipped = 0
        for (i in 0 until array.length()) {
            val task = (array.opt(i) as? JSONObject)?.let { runCatching { fromJson(it) }.getOrNull() }
            if (task == null) skipped++ else tasks += task
        }
        return Decoded(tasks, skipped)
    }

    fun encode(tasks: List<TaskItem>): String {
        val array = JSONArray()
        tasks.forEach { array.put(toJson(it)) }
        return array.toString()
    }

    private fun toJson(t: TaskItem) = JSONObject().apply {
        put("id", t.id)
        put("title", t.title)
        put("notes", t.notes)
        put("due", t.due?.toString() ?: JSONObject.NULL)
        put("done", t.done)
        put("completedAt", t.completedAt ?: JSONObject.NULL)
        put("createdAt", t.createdAt)
    }

    /** A task needs a text id and title (as on the web); the other fields fall back to defaults. */
    private fun fromJson(o: JSONObject) = TaskItem(
        id = o.opt("id") as? String ?: throw JSONException("id"),
        title = o.opt("title") as? String ?: throw JSONException("title"),
        notes = o.optString("notes", ""),
        due = if (o.isNull("due")) null else LocalDate.parse(o.getString("due")),
        done = o.optBoolean("done", false),
        completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
    )
}
