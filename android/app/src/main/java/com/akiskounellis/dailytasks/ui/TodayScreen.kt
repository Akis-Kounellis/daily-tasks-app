package com.akiskounellis.dailytasks.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.akiskounellis.dailytasks.data.SectionKind
import com.akiskounellis.dailytasks.data.TaskFilter
import com.akiskounellis.dailytasks.data.TaskItem
import com.akiskounellis.dailytasks.data.TaskLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime

/** Readable width on tablets and foldables; matches the bottom sheet's maximum width. */
val MaxContentWidth = 640.dp

/** Side padding that centres content of at most [MaxContentWidth] in [width]. */
fun sideGutter(width: Dp): Dp = ((width - MaxContentWidth) / 2).coerceAtLeast(0.dp)

/**
 * The current day, updated just after midnight while the screen is shown and whenever it resumes (UAT D-07).
 */
@Composable
fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                today = LocalDate.now()
                delay(TaskLogic.millisUntilNextDay(ZonedDateTime.now()))
            }
        }
    }
    return today
}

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
    val loadState by vm.loadState.collectAsStateWithLifecycle()
    val ready = loadState == LoadState.READY
    val settling by vm.settling.collectAsStateWithLifecycle()
    val celebrate by vm.celebrate.collectAsStateWithLifecycle()
    // Spoken through the filter row's live region: filter changes, and tasks loaded after Try again.
    var liveStatus by remember { mutableStateOf("") }
    var retrying by remember { mutableStateOf(false) }

    var filter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    var collapsed by rememberSaveable { mutableStateOf(listOf<String>()) }
    val today = rememberToday()

    val groups = TaskLogic.groups(tasks, filter, settling, today)
    val doneCount = tasks.count { it.done }
    val empty: EmptyContent? = when {
        loadState == LoadState.ERROR -> EmptyContent(
            mood = TallyMood.ERROR, icon = null, title = "Couldn’t load your tasks", body = "Your saved tasks weren’t changed. Try again.",
            actionLabel = "Try again",
            onAction = { retrying = true; vm.retry() },
        )
        !ready || groups.isNotEmpty() -> null
        tasks.isEmpty() -> EmptyContent(
            mood = TallyMood.EMPTY, icon = null, title = "No tasks yet", body = "Add your first task to plan your day.",
            actionLabel = "Add task", actionIcon = Icons.Filled.Add, onAction = onNew,
        )
        // No button in the filter states: the Add task button stays on screen (UAT D-03).
        filter == TaskFilter.ACTIVE -> EmptyContent(icon = Icons.Filled.Check, title = "All caught up", body = "Every task is done. Enjoy the rest of your day.")
        else -> EmptyContent(icon = Icons.Filled.CheckBox, title = "Nothing completed yet", body = "Tasks you check off will appear here.")
    }
    // After Try again: say how many tasks loaded, as the web prototype does. A repeat failure is announced by the
    // error state's own live region when it reappears.
    LaunchedEffect(loadState) {
        if (!retrying || loadState == LoadState.LOADING) return@LaunchedEffect
        if (loadState == LoadState.READY) liveStatus = if (tasks.size == 1) "1 task loaded" else "${tasks.size} tasks loaded"
        retrying = false
    }
    // Hidden while an empty state shows, so the screen never has two messages (UAT D-03).
    val showAllDone = ready && empty == null && filter != TaskFilter.COMPLETED && settling.isEmpty() && TaskLogic.allDone(tasks, today)
    val laterOpen = TaskLogic.laterOpen(tasks, today)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // UAT finding B: the bar keeps the surface colour when scrolled; a 1 dp divider separates it from the list.
    val scrolled by remember { derivedStateOf { scrollBehavior.state.collapsedFraction > 0f || scrollBehavior.state.overlappedFraction > 0f } }
    val titleInset = sideGutter(LocalConfiguration.current.screenWidthDp.dp)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
          Column {
            LargeTopAppBar(
                // On wide screens the title lines up with the centred content.
                title = { Text("Today", modifier = Modifier.padding(start = titleInset).semantics { heading() }) },
                actions = {
                    IconButton(onClick = onTheme) {
                        Icon(
                            if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Theme: ${if (dark) "dark" else "light"}. Change theme",
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surface),
            )
            // Always laid out so the list doesn't shift by 1 dp when it appears.
            HorizontalDivider(color = if (scrolled) MaterialTheme.colorScheme.outlineVariant else Color.Transparent)
          }
        },
        floatingActionButton = {
            // Only once tasks have loaded, so a new task can't replace saved ones that couldn't be read.
            if (ready) {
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
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val side = sideGutter(maxWidth)
            LazyColumn(
                contentPadding = PaddingValues(
                    start = side, end = side,
                    top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp,
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "header") {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            TaskLogic.long(today),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Shown whenever tasks have loaded, "0 of 0 done" included, as in the approved designs.
                        if (ready) {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val label = "$doneCount of ${tasks.size} done"
                                LinearProgressIndicator(
                                    progress = { if (tasks.isEmpty()) 0f else doneCount.toFloat() / tasks.size },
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
                                if (liveStatus.isNotEmpty()) {
                                    stateDescription = liveStatus
                                    liveRegion = LiveRegionMode.Polite
                                }
                            },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TaskFilter.entries.forEach { f ->
                                FilterChip(
                                    selected = filter == f,
                                    enabled = ready,
                                    onClick = {
                                        if (filter != f) {
                                            filter = f
                                            val n = when (f) {
                                                TaskFilter.ALL -> tasks.size
                                                TaskFilter.ACTIVE -> tasks.count { !it.done }
                                                TaskFilter.COMPLETED -> tasks.count { it.done }
                                            }
                                            val noun = if (n == 1) "task" else "tasks"
                                            liveStatus = if (f == TaskFilter.ALL) "Showing all $n $noun" else "Showing $n ${f.label.lowercase()} $noun"
                                        }
                                    },
                                    label = { Text(f.label) },
                                    leadingIcon = if (filter == f) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                                    } else null,
                                    // 32 dp chip; Material keeps the touch target at 48 dp.
                                )
                            }
                        }
                    }
                }

                if (loadState == LoadState.LOADING) {
                    item(key = "loading") { LoadingState() }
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

                if (empty != null) {
                    item(key = "empty") { EmptyState(empty) }
                }
            }
        }
    }
}

/** "Loading tasks…" with an indicator; Tally fades in only if loading takes longer than a second. */
@Composable
internal fun LoadingState() {
    val tally = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(1000)
        tally.animateTo(1f, tween(200))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 72.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(120.dp).alpha(tally.value), contentAlignment = Alignment.Center) {
            Tally(mood = TallyMood.LOADING, size = 104.dp)
        }
        // The text below is the spoken status; the indicator itself is decorative.
        CircularProgressIndicator(modifier = Modifier.clearAndSetSemantics { })
        Text("Loading tasks…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

/** An empty or error state: Tally ([mood]) or an [icon], a title, a body and an optional action. */
private class EmptyContent(
    val mood: TallyMood? = null,
    val icon: ImageVector?,
    val title: String,
    val body: String,
    val actionLabel: String? = null,
    val actionIcon: ImageVector? = null,
    val onAction: () -> Unit = {},
)

@Composable
private fun EmptyState(content: EmptyContent) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The error state is announced when it appears, including again after a failed retry.
        Column(
            Modifier.semantics(mergeDescendants = true) {
                if (content.mood == TallyMood.ERROR) liveRegion = LiveRegionMode.Polite
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (content.mood != null) {
                Tally(mood = content.mood, size = 120.dp, celebrate = 1)
            } else if (content.icon != null) {
                Box(
                    Modifier.size(80.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(content.icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(40.dp))
                }
            }
            Text(content.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Text(content.body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (content.actionLabel != null) {
            Spacer(Modifier.height(4.dp))
            val icon = content.actionIcon
            Button(
                onClick = content.onAction,
                contentPadding = if (icon != null) ButtonDefaults.ButtonWithIconContentPadding else ButtonDefaults.ContentPadding,
            ) {
                if (icon != null) {
                    Icon(icon, null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                }
                Text(content.actionLabel)
            }
        }
    }
}
