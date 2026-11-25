package com.akiskounellis.dailytasks.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.akiskounellis.dailytasks.data.ThemePref
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Shows an action's message with Undo (10 s, longer with accessibility services) and confirms the undo. */
fun CoroutineScope.showUndo(host: SnackbarHostState, result: UndoableResult?) {
    result ?: return
    launch {
        host.currentSnackbarData?.dismiss()
        val r = host.showSnackbar(result.message, actionLabel = "Undo", withDismissAction = true, duration = SnackbarDuration.Long)
        if (r == SnackbarResult.ActionPerformed) {
            result.undo()
            host.showSnackbar(result.undoneMessage, withDismissAction = true)
        }
    }
}

@Composable
fun DailyTasksApp(vm: TasksViewModel, dark: Boolean, demo: DemoLaunch? = null) {
    val onboarded by vm.onboarded.collectAsStateWithLifecycle()
    Surface(color = MaterialTheme.colorScheme.surface) {
        if (!onboarded) {
            WelcomeScreen(onStart = vm::completeOnboarding)
        } else {
            MainFlow(vm, dark, demo)
        }
    }
}

@Composable
private fun MainFlow(vm: TasksViewModel, dark: Boolean, demo: DemoLaunch?) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var openId by rememberSaveable { mutableStateOf(if (demo?.screen == "detail") "t1" else null) }
    var showNew by rememberSaveable { mutableStateOf(demo?.screen == "new") }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    val themePref by vm.themePref.collectAsStateWithLifecycle()

    // Saved tasks that couldn't be read, or a save that failed. Replaces any message on screen.
    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message, withDismissAction = true)
        }
    }

    BackHandler(enabled = openId != null) { openId = null }

    AnimatedContent(
        targetState = openId,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith fadeOut()
            } else {
                fadeIn() togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "screen",
    ) { id ->
        if (id == null) {
            TodayScreen(
                vm = vm,
                dark = dark,
                snackbar = snackbar,
                scope = scope,
                onOpen = { openId = it },
                onNew = { showNew = true },
                onTheme = { showTheme = true },
            )
        } else {
            DetailScreen(
                vm = vm,
                taskId = id,
                snackbar = snackbar,
                scope = scope,
                onBack = { openId = null },
                onEdit = { editId = id },
            )
        }
    }

    if (showNew) {
        NewTaskSheet(
            onDismiss = { showNew = false },
            onCreate = { title, notes, due ->
                val task = vm.add(title, notes, due)
                showNew = false
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val r = snackbar.showSnackbar("Task created", actionLabel = "View", withDismissAction = true, duration = SnackbarDuration.Long)
                    if (r == SnackbarResult.ActionPerformed) openId = task.id
                }
            },
        )
    }

    editId?.let { id ->
        vm.task(id)?.let { task ->
            EditTaskDialog(
                task = task,
                onDismiss = { editId = null },
                onSave = { title, notes, due ->
                    val changed = vm.update(id, title, notes, due)
                    editId = null
                    if (changed) scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        snackbar.showSnackbar("Changes saved", withDismissAction = true)
                    }
                },
            )
        }
    }

    if (showTheme) {
        ThemeDialog(current = themePref, onPick = vm::setThemePref, onDismiss = { showTheme = false })
    }
}

@Composable
private fun ThemeDialog(current: ThemePref, onPick: (ThemePref) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose theme") },
        text = {
            Column(Modifier.selectableGroup()) {
                listOf(
                    Triple(ThemePref.SYSTEM, "System default", "Follows your device"),
                    Triple(ThemePref.LIGHT, "Light", null),
                    Triple(ThemePref.DARK, "Dark", null),
                ).forEach { (pref, label, desc) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(selected = current == pref, role = Role.RadioButton, onClick = { onPick(pref) })
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        RadioButton(selected = current == pref, onClick = null)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            if (desc != null) {
                                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
