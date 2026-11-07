package com.akiskounellis.dailytasks.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Stores tasks as JSON in the app's private files directory. Nothing leaves the device. */
class TaskRepository(context: Context) {
    private val file = File(context.filesDir, "tasks.json")

    fun load(): List<TaskItem> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            List(array.length()) { i -> fromJson(array.getJSONObject(i)) }
        } catch (e: Exception) {
            // Keep the unreadable file so nothing is lost, then start fresh.
            file.renameTo(File(file.parentFile, "tasks-unreadable-${System.currentTimeMillis()}.json"))
            emptyList()
        }
    }

    fun save(tasks: List<TaskItem>) {
        val array = JSONArray()
        tasks.forEach { array.put(toJson(it)) }
        val tmp = File(file.parentFile, "tasks.json.tmp")
        tmp.writeText(array.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(array.toString())
            tmp.delete()
        }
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

    private fun fromJson(o: JSONObject) = TaskItem(
        id = o.getString("id"),
        title = o.getString("title"),
        notes = o.optString("notes", ""),
        due = if (o.isNull("due")) null else LocalDate.parse(o.getString("due")),
        done = o.optBoolean("done", false),
        completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
    )
}
