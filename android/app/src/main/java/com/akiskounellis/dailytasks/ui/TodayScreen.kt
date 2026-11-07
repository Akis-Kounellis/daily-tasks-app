package com.akiskounellis.dailytasks.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.akiskounellis.dailytasks.data.SectionKind
import com.akiskounellis.dailytasks.data.TaskFilter
import com.akiskounellis.dailytasks.data.TaskItem
import com.akiskounellis.dailytasks.data.TaskLogic
import kotlinx.coroutines.CoroutineScope
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    vm: TasksViewModel,
    dark: Boolean,
    snackbar: SnackbarHostState,
    scope: CoroutineScope,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    onTheme: () -> Unit,
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val settling by vm.settling.collectAsStateWithLifecycle()
    val celebrate by vm.celebrate.collectAsStateWithLifecycle()
    var filterStatus by remember { mutableStateOf("") }

    var filter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    var collapsed by rememberSaveable { mutableStateOf(listOf<String>()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose { }
    }

    val groups = TaskLogic.groups(tasks, filter, settling, today)
    val doneCount = tasks.count { it.done }
    val showAllDone = loaded && filter != TaskFilter.COMPLETED && settling.isEmpty() && TaskLogic.allDone(tasks, today)
    val laterOpen = TaskLogic.laterOpen(tasks, today)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Today", modifier = Modifier.semantics { heading() }) },
                actions = {
                    IconButton(onClick = onTheme) {
                        Icon(
                            if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Theme: ${if (dark) "dark" else "light"}. Change theme",
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (loaded) {
                FloatingActionButton(
                    onClick = onNew,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add task")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (!loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = "Loading tasks" })
            }
        } else LazyColumn(
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        TaskLogic.long(today),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (tasks.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val label = "$doneCount of ${tasks.size} done"
                            LinearProgressIndicator(
                                progress = { doneCount.toFloat() / tasks.size },
                                modifier = Modifier.weight(1f).semantics { contentDescription = "Progress, $label" },
                                drawStopIndicator = {},
                            )
                            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clearAndSetSemantics { })
                        }
                    }
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).semantics {
                            contentDescription = "Filter tasks"
                            if (filterStatus.isNotEmpty()) {
                                stateDescription = filterStatus
                                liveRegion = LiveRegionMode.Polite
                            }
                        },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TaskFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = {
                                    if (filter != f) {
                                        filter = f
                                        val n = when (f) {
                                            TaskFilter.ALL -> tasks.size
                                            TaskFilter.ACTIVE -> tasks.count { !it.done }
                                            TaskFilter.COMPLETED -> tasks.count { it.done }
                                        }
                                        val noun = if (n == 1) "task" else "tasks"
                                        filterStatus = if (f == TaskFilter.ALL) "Showing all $n $noun" else "Showing $n ${f.label.lowercase()} $noun"
                                    }
                                },
                                label = { Text(f.label) },
                                leadingIcon = if (filter == f) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                                } else null,
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            if (showAllDone) {
                item(key = "allDone") { AllDoneCard(laterOpen, celebrate) }
            }

            groups.forEach { group ->
                val expanded = group.kind.name !in collapsed
                item(key = "h-${group.kind.name}") {
                    SectionHeader(group.kind, group.items.size, expanded) {
                        collapsed = if (expanded) collapsed + group.kind.name else collapsed - group.kind.name
                    }
                }
                if (expanded) {
                    items(group.items, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            today = today,
                            onToggle = { scope.showUndo(snackbar, vm.toggle(task.id, onToday = true)) },
                            onOpen = { onOpen(task.id) },
                        )
                    }
                }
            }

            if (groups.isEmpty() && !showAllDone) {
                item(key = "empty") {
                    when {
                        tasks.isEmpty() -> EmptyState(tally = true, title = "No tasks yet", body = "Add your first task to plan your day.", onAdd = onNew)
                        filter == TaskFilter.ACTIVE -> EmptyState(tally = false, title = "All caught up", body = "Every task is done. Enjoy the rest of your day.", onAdd = onNew)
                        else -> EmptyState(tally = false, title = "Nothing completed yet", body = "Tasks you check off will appear here.", onAdd = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(kind: SectionKind, count: Int, expanded: Boolean, onToggle: () -> Unit) {
    val rotation by animateFloatAsState(if (expanded) 0f else -90f, label = "chevron")
    val color = if (kind == SectionKind.OVERDUE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = if (expanded) "Collapse" else "Expand", onClick = onToggle)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp)
            .semantics(mergeDescendants = true) {
                heading()
                contentDescription = "${kind.title}, $count ${if (count == 1) "task" else "tasks"}"
                stateDescription = if (expanded) "Expanded" else "Collapsed"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = color, modifier = Modifier.rotate(rotation))
        Text(kind.title, style = MaterialTheme.typography.titleMedium, color = color)
        Box(
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text("$count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TaskRow(task: TaskItem, today: LocalDate, onToggle: () -> Unit, onOpen: () -> Unit) {
    val meta = TaskLogic.meta(task, today)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val checkLabel = (if (task.done) "Reopen task: " else "Complete task: ") + task.title
        Checkbox(
            checked = task.done,
            onCheckedChange = { onToggle() },
            modifier = Modifier.semantics { contentDescription = checkLabel },
        )
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = "Open details", onClick = onOpen)
                .padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                )
                if (meta != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        val tint = if (meta.overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        when (meta.icon) {
                            TaskLogic.MetaIcon.CHECK -> Icon(Icons.Filled.Check, null, tint = tint, modifier = Modifier.size(16.dp))
                            TaskLogic.MetaIcon.CALENDAR -> Icon(Icons.Filled.Today, null, tint = tint, modifier = Modifier.size(16.dp))
                            null -> Unit
                        }
                        if (meta.icon != null) Spacer(Modifier.width(6.dp))
                        Text(
                            meta.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tint,
                            maxLines = if (meta.icon == null) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AllDoneCard(laterOpen: Int, celebrate: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 12.dp).semantics(mergeDescendants = true) { },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Tally(mood = TallyMood.DONE, size = 80.dp, celebrate = celebrate)
            Column {
                Text("All done for today", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(
                    if (laterOpen > 0) "Nice work. $laterOpen ${if (laterOpen == 1) "task is" else "tasks are"} still coming up."
                    else "Nice work. Enjoy the rest of your day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(tally: Boolean, title: String, body: String, onAdd: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tally) {
            Tally(mood = TallyMood.EMPTY, size = 120.dp, celebrate = 1)
        } else {
            Box(
                Modifier.size(80.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.CheckBox, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(40.dp))
            }
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (onAdd != null) {
            Spacer(Modifier.height(4.dp))
            Button(onClick = onAdd, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Add task")
            }
        }
    }
}
