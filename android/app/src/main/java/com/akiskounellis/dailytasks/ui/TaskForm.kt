package com.akiskounellis.dailytasks.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.core.view.WindowCompat
import android.view.ViewTreeObserver
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.window.DialogProperties
import com.akiskounellis.dailytasks.data.TaskItem
import com.akiskounellis.dailytasks.data.TaskLogic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private const val TITLE_LIMIT = 80
private const val NOTES_LIMIT = 500

/** Test tag of the New task sheet's form, used by the UI tests to check where the sheet settles. */
const val NEW_TASK_FORM_TAG = "newTaskForm"

enum class DueMode { TODAY, TOMORROW, CUSTOM, NONE }

/** Editable form state shared by New task and Edit task. */
class TaskFormState(val original: TaskItem?) {
    private val today: LocalDate = LocalDate.now()
    var title by mutableStateOf(original?.title ?: "")
    var notes by mutableStateOf(original?.notes ?: "")
    var mode by mutableStateOf(
        when (val due = original?.due) {
            null -> if (original == null) DueMode.TODAY else DueMode.NONE
            else -> when (TaskLogic.diff(due, today)) {
                0L -> DueMode.TODAY
                1L -> DueMode.TOMORROW
                else -> DueMode.CUSTOM
            }
        }
    )
    var customDate by mutableStateOf(original?.due)
    var submitted by mutableStateOf(false)

    val titleInvalid get() = submitted && title.isBlank()

    val due: LocalDate?
        get() = when (mode) {
            DueMode.TODAY -> LocalDate.now()
            DueMode.TOMORROW -> LocalDate.now().plusDays(1)
            DueMode.CUSTOM -> customDate
            DueMode.NONE -> null
        }

    /** Past days can't be picked, except an existing overdue date when editing. */
    val earliest: LocalDate
        get() = original?.due?.takeIf { it.isBefore(today) } ?: today

    val dirty: Boolean
        get() = if (original == null) title.isNotBlank() || notes.isNotBlank()
        else title != original.title || notes != original.notes || due != original.due
}

private fun LocalDate.toUtcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.utcToDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskFields(state: TaskFormState, titleFocus: FocusRequester, onDone: () -> Unit) {
    var pickerOpen by remember { mutableStateOf(false) }
    val today = LocalDate.now()

    OutlinedTextField(
        value = state.title,
        onValueChange = { state.title = it.take(TITLE_LIMIT) },
        label = { Text("Title") },
        singleLine = true,
        isError = state.titleInvalid,
        trailingIcon = if (state.titleInvalid) {
            { Icon(Icons.Filled.Error, null) }
        } else null,
        // Message on the left, character count on the right, as in the approved prototype.
        supportingText = {
            Row(Modifier.fillMaxWidth()) {
                Text(if (state.titleInvalid) "Enter a title for this task" else "Required", Modifier.weight(1f))
                Text("${state.title.length}/$TITLE_LIMIT")
            }
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
    )
    OutlinedTextField(
        value = state.notes,
        onValueChange = { state.notes = it.take(NOTES_LIMIT) },
        label = { Text("Notes") },
        minLines = 3,
        supportingText = {
            Row(Modifier.fillMaxWidth()) {
                Text("Optional", Modifier.weight(1f))
                Text("${state.notes.length}/$NOTES_LIMIT")
            }
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Due date", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DueChip(state.mode == DueMode.TODAY, "Today", false) { state.mode = DueMode.TODAY }
            DueChip(state.mode == DueMode.TOMORROW, "Tomorrow", false) { state.mode = DueMode.TOMORROW }
            val custom = state.customDate
            DueChip(
                state.mode == DueMode.CUSTOM,
                if (state.mode == DueMode.CUSTOM && custom != null) TaskLogic.short(custom, today) else "Pick a date",
                true,
            ) { pickerOpen = true }
            DueChip(state.mode == DueMode.NONE, "No date", false) { state.mode = DueMode.NONE }
        }
    }

    if (pickerOpen) {
        val earliest = state.earliest
        val initial = (state.customDate ?: state.due ?: today).let { if (it.isBefore(earliest)) earliest else it }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initial.toUtcMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !utcTimeMillis.utcToDate().isBefore(earliest)
                override fun isSelectableYear(year: Int) = year >= earliest.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val picked = ms.utcToDate()
                        state.customDate = picked
                        state.mode = when (TaskLogic.diff(picked, LocalDate.now())) {
                            0L -> DueMode.TODAY
                            1L -> DueMode.TOMORROW
                            else -> DueMode.CUSTOM
                        }
                    }
                    pickerOpen = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickerOpen = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = pickerState, title = { Text("Select due date", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) })
        }
    }
}

@Composable
private fun DueChip(selected: Boolean, label: String, calendarIcon: Boolean, onClick: () -> Unit) {
    val leading: (@Composable () -> Unit)? = if (selected) {
        { Icon(Icons.Filled.Check, null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
    } else if (calendarIcon) {
        { Icon(Icons.Filled.Today, null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
    } else {
        null
    }
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = leading,
    )
}

@Composable
private fun DiscardDialog(isNew: Boolean, onKeep: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(if (isNew) "Discard new task?" else "Discard changes?") },
        text = { Text(if (isNew) "The details you entered won’t be saved." else "Your edits to this task won’t be saved.") },
        confirmButton = { TextButton(onClick = onDiscard) { Text("Discard") } },
        dismissButton = { TextButton(onClick = onKeep) { Text("Keep editing") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewTaskSheet(onDismiss: () -> Unit, onCreate: (String, String, LocalDate?) -> Unit) {
    val state = remember { TaskFormState(null) }
    val titleFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var confirmDiscard by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && state.dirty && !closing) {
                confirmDiscard = true
                false
            } else true
        },
    )

    fun close() {
        closing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    fun submit() {
        state.submitted = true
        if (state.title.isBlank()) {
            runCatching { titleFocus.requestFocus() }
            return
        }
        closing = true
        onCreate(state.title.trim(), state.notes.trim(), state.due)
    }

    // Focus the title once the sheet is open (a request before that is lost), as the prototype does.
    LaunchedEffect(Unit) {
        snapshotFlow { sheetState.currentValue }.first { it == SheetValue.Expanded }
        runCatching { titleFocus.requestFocus() }
    }

    ModalBottomSheet(
        onDismissRequest = { if (state.dirty && !closing) confirmDiscard = true else onDismiss() },
        sheetState = sheetState,
        // Full-strength on-surface-variant: 8.4:1 light, 10.0:1 dark. The 40% default is 2.0:1 and 2.7:1,
        // below the 3:1 non-text minimum (same fix as the web prototype).
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onSurfaceVariant) },
    ) {
        // The sheet has its own window, whose system bar icons followed the system's theme rather than the app's:
        // a dark app on a light system got dark icons on the dark scrim, where they could hardly be seen. Match them
        // to the app's theme, as in the Edit task dialog, and keep them so whenever the window draws.
        val view = LocalView.current
        val lightBars = MaterialTheme.colorScheme.surface.luminance() > 0.5f
        DisposableEffect(view, lightBars) {
            var parent = view.parent
            while (parent != null && parent !is DialogWindowProvider) parent = parent.parent
            val window = (parent as? DialogWindowProvider)?.window ?: return@DisposableEffect onDispose { }
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            val keep = ViewTreeObserver.OnPreDrawListener {
                if (bars.isAppearanceLightStatusBars != lightBars) bars.isAppearanceLightStatusBars = lightBars
                if (bars.isAppearanceLightNavigationBars != lightBars) bars.isAppearanceLightNavigationBars = lightBars
                true
            }
            window.decorView.viewTreeObserver.addOnPreDrawListener(keep)
            onDispose { runCatching { window.decorView.viewTreeObserver.removeOnPreDrawListener(keep) } }
        }

        // The sheet grows with its content, keyboard padding included, up to the full window, so with the keyboard
        // open its top edge reached under the status bar and the time and system icons were drawn over it.
        // The form's height is capped so the sheet always stops below the status bar (and any display cutout);
        // the form scrolls inside the sheet instead.
        val safeTop = with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = (maxHeight - safeTop).coerceAtLeast(0.dp))
                    .testTag(NEW_TASK_FORM_TAG)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("New task", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                TaskFields(state, titleFocus, onDone = ::submit)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    TextButton(onClick = { if (state.dirty) confirmDiscard = true else close() }) { Text("Cancel") }
                    Button(onClick = ::submit) { Text("Create") }
                }
            }
        }
    }

    if (confirmDiscard) {
        DiscardDialog(isNew = true, onKeep = { confirmDiscard = false }, onDiscard = { confirmDiscard = false; close() })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTaskDialog(task: TaskItem, onDismiss: () -> Unit, onSave: (String, String, LocalDate?) -> Unit) {
    val state = remember(task.id) { TaskFormState(task) }
    val titleFocus = remember { FocusRequester() }
    var confirmDiscard by remember { mutableStateOf(false) }

    fun requestClose() { if (state.dirty) confirmDiscard = true else onDismiss() }
    fun save() {
        state.submitted = true
        if (state.title.isBlank()) {
            runCatching { titleFocus.requestFocus() }
            return
        }
        onSave(state.title.trim(), state.notes.trim(), state.due)
    }

    Dialog(
        onDismissRequest = ::requestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // The full-screen dialog has its own window: give its system bars dark icons in light mode and light
        // icons in dark mode (the window default is light icons, which vanish on the light surface).
        // Applied once the dialog has drawn (and again shortly after), because showing the window resets it.
        val view = LocalView.current
        val lightBars = MaterialTheme.colorScheme.surface.luminance() > 0.5f
        LaunchedEffect(lightBars) {
            var parent = view.parent
            while (parent != null && parent !is DialogWindowProvider) parent = parent.parent
            val window = (parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            fun apply() = WindowCompat.getInsetsController(window, window.decorView).run {
                isAppearanceLightStatusBars = lightBars
                isAppearanceLightNavigationBars = lightBars
            }
            withFrameNanos { }
            apply()
            delay(300)
            apply()
        }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Edit task", modifier = Modifier.semantics { heading() }) },
                    navigationIcon = {
                        IconButton(onClick = ::requestClose) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                    },
                    actions = { TextButton(onClick = ::save) { Text("Save") } },
                )
            },
        ) { padding ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
                val side = sideGutter(maxWidth)
                Column(
                    Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = side)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TaskFields(state, titleFocus, onDone = ::save)
                }
            }
        }
    }

    if (confirmDiscard) {
        DiscardDialog(isNew = false, onKeep = { confirmDiscard = false }, onDiscard = { confirmDiscard = false; onDismiss() })
    }
}
