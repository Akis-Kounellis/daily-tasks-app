package com.akiskounellis.dailytasks.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.akiskounellis.dailytasks.data.TaskLogic
import kotlinx.coroutines.CoroutineScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    vm: TasksViewModel,
    taskId: String,
    snackbar: SnackbarHostState,
    scope: CoroutineScope,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val task = tasks.firstOrNull { it.id == taskId }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val headingFocus = remember { FocusRequester() }
    val today = rememberToday()

    LaunchedEffect(taskId) { runCatching { headingFocus.requestFocus() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (task != null) {
                        IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit task") }
                        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Delete task") }
                    }
                },
            )
        },
        bottomBar = {
            if (task != null) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Box(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // UAT finding C: the change is confirmed in place by this button's label and the Status row
                        // (a polite live region), with no Undo snackbar. A pending list Undo is closed so it can't
                        // reverse this later change. One Button whose colours switch keeps TalkBack and keyboard
                        // focus on it, where two different buttons would drop focus when the state changes.
                        val toggle: () -> Unit = {
                            snackbar.currentSnackbarData?.dismiss()
                            vm.toggle(task.id, onToday = false)
                        }
                        Button(
                            onClick = toggle,
                            colors = if (task.done) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors(),
                            elevation = if (task.done) ButtonDefaults.filledTonalButtonElevation() else ButtonDefaults.buttonElevation(),
                            modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Icon(if (task.done) Icons.AutoMirrored.Filled.Undo else Icons.Filled.Check, null, modifier = Modifier.size(ButtonDefaults.IconSize))
                            Text(if (task.done) "Reopen task" else "Mark as complete", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (task == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("This task is no longer available.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
        val n = task.due?.let { TaskLogic.diff(it, today) }
        val overdue = TaskLogic.isOverdue(task, today)
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
        val side = sideGutter(maxWidth)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = side)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (overdue) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Error, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text("Overdue", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                    }
                }
                Text(
                    task.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.focusRequester(headingFocus).focusable().semantics { heading() },
                )
                Text(
                    task.notes.ifBlank { "No notes" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider()
            val due = task.due
            val dueText = when {
                due == null -> "No due date"
                else -> (if (overdue) "Overdue • " else "") + (when (n) { 0L -> "Today • "; 1L -> "Tomorrow • "; else -> "" }) + TaskLogic.short(due, today)
            }
            ListItem(
                headlineContent = { Text("Due date") },
                supportingContent = { Text(dueText) },
                leadingContent = { Icon(Icons.Filled.Today, null) },
            )
            ListItem(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                headlineContent = { Text("Status") },
                supportingContent = {
                    Text(
                        if (task.done) {
                            val day = task.completedAt?.let { TaskLogic.dayOf(it) } ?: today
                            when (TaskLogic.diff(day, today)) {
                                0L -> "Completed today"
                                -1L -> "Completed yesterday"
                                else -> "Completed ${TaskLogic.short(day, today)}"
                            }
                        } else "To do"
                    )
                },
                leadingContent = { Icon(if (task.done) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank, null) },
            )
            ListItem(
                headlineContent = { Text("Created") },
                supportingContent = { Text(TaskLogic.short(TaskLogic.dayOf(task.createdAt), today)) },
                leadingContent = { Icon(Icons.Filled.Schedule, null) },
            )
        }
        }
        }
    }

    if (confirmDelete && task != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Filled.Delete, null) },
            title = { Text("Delete task?") },
            // Not "permanently": Undo follows (UAT D-01).
            text = { Text("“${task.title}” will be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onBack()
                    scope.showUndo(snackbar, vm.delete(task.id))
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
