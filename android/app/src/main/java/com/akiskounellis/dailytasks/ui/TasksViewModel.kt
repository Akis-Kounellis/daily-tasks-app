package com.akiskounellis.dailytasks.ui

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.akiskounellis.dailytasks.data.SaveQueue
import com.akiskounellis.dailytasks.data.TaskItem
import com.akiskounellis.dailytasks.data.TaskLogic
import com.akiskounellis.dailytasks.data.TaskRepository
import com.akiskounellis.dailytasks.data.ThemePref
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/** Result of an action the UI can offer to undo in a snackbar. */
/** undo returns false when the change it was offered for has since been replaced, so it does nothing (UAT finding C). */
data class UndoableResult(val message: String, val undo: () -> Boolean, val undoneMessage: String)

/** ERROR: the saved file exists but couldn't be read. Nothing is saved until it loads (UAT D-12). */
enum class LoadState { LOADING, READY, ERROR }

class TasksViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TaskRepository(application)
    private val prefs = application.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    private val _loadState = MutableStateFlow(LoadState.LOADING)
    val loadState: StateFlow<LoadState> = _loadState.asStateFlow()

    /** One-off snackbar messages: saved tasks that couldn't be read, or a save that failed. */
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    /**
     * Saves run one at a time, always with the latest list, so rapid changes can't overlap or land out of order.
     * Not tied to viewModelScope, so the last change is still written when the screen closes.
     */
    private val saveWarned = AtomicBoolean(false)
    private val saves = SaveQueue<List<TaskItem>>(
        scope = CoroutineScope(SupervisorJob()),
        dispatcher = Dispatchers.IO,
        write = repository::save,
        onResult = { ok ->
            if (ok) saveWarned.set(false)
            else if (saveWarned.compareAndSet(false, true)) _messages.trySend("Couldn’t save changes")
        },
    )

    /** Just-completed tasks that stay in place (struck through) before moving to Completed. */
    private val _settling = MutableStateFlow<Set<String>>(emptySet())
    val settling: StateFlow<Set<String>> = _settling.asStateFlow()

    /** Bumped when a completion closes today's last open task, so the All done card celebrates. */
    private val _celebrate = MutableStateFlow(0)
    val celebrate: StateFlow<Int> = _celebrate.asStateFlow()

    private val _themePref = MutableStateFlow(
        runCatching { ThemePref.valueOf(prefs.getString(KEY_THEME, ThemePref.SYSTEM.name)!!) }.getOrDefault(ThemePref.SYSTEM)
    )
    val themePref: StateFlow<ThemePref> = _themePref.asStateFlow()

    private val _onboarded = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDED, false))
    val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

    /** Debug demo mode keeps sample tasks in memory only. */
    private var demo = false

    init {
        load()
    }

    private fun load() {
        _loadState.value = LoadState.LOADING
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.load() }
            if (demo) return@launch
            var notice: String? = null
            _tasks.value = when (result) {
                TaskRepository.LoadResult.NoFile, TaskRepository.LoadResult.Failed -> emptyList()
                is TaskRepository.LoadResult.Loaded -> result.tasks
                is TaskRepository.LoadResult.Partial -> {
                    notice = if (result.skipped == 1) "1 saved task couldn’t be read and was skipped"
                    else "${result.skipped} saved tasks couldn’t be read and were skipped"
                    result.tasks
                }
                TaskRepository.LoadResult.Unreadable -> {
                    notice = "Saved tasks couldn’t be read, so the list started empty"
                    emptyList()
                }
            }
            _loadState.value = if (result == TaskRepository.LoadResult.Failed) LoadState.ERROR else LoadState.READY
            notice?.let { _messages.trySend(it) }
        }
    }

    /** Try again on the load error state. */
    fun retry() {
        if (_loadState.value == LoadState.ERROR) load()
    }

    override fun onCleared() {
        saves.close()
    }

    fun task(id: String?): TaskItem? = _tasks.value.firstOrNull { it.id == id }

    fun startDemo(launch: DemoLaunch) {
        if (demo) return
        demo = true
        _onboarded.value = launch.screen != "welcome"
        launch.theme?.let { _themePref.value = it }
        // "loading" holds the real loading screen, normally gone in milliseconds, so it can be captured in the app.
        if (launch.screen == "loading") {
            _tasks.value = emptyList()
            _loadState.value = LoadState.LOADING
            return
        }
        _tasks.value = DemoLaunch.sampleTasks()
        _loadState.value = LoadState.READY
    }

    private fun commit(tasks: List<TaskItem>) {
        _tasks.value = tasks
        // Never write over a file that couldn't be read.
        if (demo || _loadState.value != LoadState.READY) return
        saves.submit(tasks)
    }

    fun setThemePref(pref: ThemePref) {
        _themePref.value = pref
        prefs.edit { putString(KEY_THEME, pref.name) }
    }

    fun completeOnboarding() {
        _onboarded.value = true
        prefs.edit { putBoolean(KEY_ONBOARDED, true) }
    }

    fun add(title: String, notes: String, due: LocalDate?): TaskItem {
        val task = TaskItem(title = title, notes = notes, due = due)
        commit(listOf(task) + _tasks.value)
        return task
    }

    /** Returns true when something actually changed. */
    fun update(id: String, title: String, notes: String, due: LocalDate?): Boolean {
        val before = task(id) ?: return false
        val after = before.copy(title = title, notes = notes, due = due)
        if (after == before) return false
        commit(_tasks.value.map { if (it.id == id) after else it })
        return true
    }

    private fun setDone(id: String, done: Boolean) {
        commit(_tasks.value.map {
            if (it.id == id) it.copy(done = done, completedAt = if (done) System.currentTimeMillis() else null) else it
        })
    }

    fun toggle(id: String, onToday: Boolean): UndoableResult? {
        val task = task(id) ?: return null
        val done = !task.done
        val today = LocalDate.now()
        val open = if (done) _tasks.value.filter { TaskLogic.inTodaySet(it, today) && !it.done } else emptyList()
        val allDoneNow = open.size == 1 && open[0].id == id
        setDone(id, done)
        if (done && onToday) {
            _settling.update { it + id }
            viewModelScope.launch {
                delay(900)
                _settling.update { it - id }
                if (allDoneNow) _celebrate.update { it + 1 }
            }
        } else if (allDoneNow) {
            _celebrate.update { it + 1 }
        }
        val message = when {
            allDoneNow -> "All done for today"
            done -> "Task completed"
            else -> "Task reopened"
        }
        return UndoableResult(message, {
            // Only reverse the change this Undo was offered for, never a later one.
            if (task(id)?.done == done) { setDone(id, !done); true } else false
        }, if (done) "Task reopened" else "Task completed")
    }

    fun delete(id: String): UndoableResult? {
        val index = _tasks.value.indexOfFirst { it.id == id }
        if (index < 0) return null
        val removed = _tasks.value[index]
        commit(_tasks.value.filterNot { it.id == id })
        return UndoableResult("Task deleted", {
            val list = _tasks.value.toMutableList()
            list.add(minOf(index, list.size), removed)
            commit(list)
            true
        }, "Task restored")
    }

    private companion object {
        const val KEY_THEME = "themePref"
        const val KEY_ONBOARDED = "onboarded"
    }
}
