import SwiftUI

struct TodayView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.scenePhase) private var scenePhase
    @AppStorage("themePreference") private var themePreference: ThemePreference = .system

    @State private var filter: TaskFilter = .all
    @State private var collapsed: Set<SectionKind> = []
    @State private var showingNewTask = false

    private var today: Date { model.today }
    private var loadFailed: Bool { model.loadState == .failed }

    var body: some View {
        @Bindable var model = model
        NavigationStack(path: $model.path) {
            List {
                header
                if showAllDone {
                    AllDoneCard(laterOpen: laterOpenCount)
                }
                ForEach(groups, id: \.kind) { group in
                    section(group)
                }
            }
            .listStyle(.insetGrouped)
            .overlay {
                if let empty = emptyState {
                    empty
                }
            }
            .navigationTitle("Today")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Menu {
                        Picker("Appearance", selection: $themePreference) {
                            ForEach(ThemePreference.allCases) { pref in
                                Text(pref.label).tag(pref)
                            }
                        }
                    } label: {
                        Label("Appearance", systemImage: "circle.lefthalf.filled")
                    }
                    .accessibilityValue(themePreference.label)
                }
            }
            .safeAreaInset(edge: .bottom) {
                // Hidden while saved tasks can't be read, so a new task can't replace them.
                if !loadFailed {
                    HStack {
                        Spacer()
                        Button {
                            showingNewTask = true
                        } label: {
                            Label("New Task", systemImage: "plus.circle.fill")
                        }
                        .buttonStyle(FloatingButtonStyle())
                        .shadow(color: .black.opacity(0.15), radius: 10, y: 4)
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 8)
                }
            }
            .navigationDestination(for: UUID.self) { id in
                TaskDetailView(taskID: id)
            }
            .sheet(isPresented: $showingNewTask) {
                TaskFormView(mode: .new)
            }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { model.refreshToday() }
        }
        #if DEBUG
        .task {
            try? await Task.sleep(for: .milliseconds(600))
            if DemoLaunch.openNew { showingNewTask = true }
            if DemoLaunch.openDetail, let first = model.tasks.first(where: { !$0.isDone }) { model.path = [first.id] }
        }
        #endif
    }

    // MARK: Header: date, progress, filter

    private var header: some View {
        // In a section header (not a row) so nothing is clipped and it lines up with the section titles.
        Section {
        } header: {
            VStack(alignment: .leading, spacing: 12) {
                Text(Day.long(today))
                    .font(.subheadline)
                    .foregroundStyle(Palette.secondaryText)
                // Shown whenever tasks have loaded, "0 of 0 done" included, as in the approved designs.
                if !loadFailed {
                    HStack(spacing: 12) {
                        ProgressView(value: Double(doneCount), total: Double(max(model.tasks.count, 1)))
                            .tint(Palette.accent)
                            .accessibilityLabel("Progress")
                            .accessibilityValue("\(doneCount) of \(model.tasks.count) done")
                        Text("\(doneCount) of \(model.tasks.count) done")
                            .font(.footnote.monospacedDigit())
                            .foregroundStyle(Palette.secondaryText)
                            .accessibilityHidden(true)
                    }
                }
                Picker("Filter tasks", selection: $filter) {
                    ForEach(TaskFilter.allCases) { f in
                        Text(f.label).tag(f)
                    }
                }
                .pickerStyle(.segmented)
                .disabled(loadFailed)
                .onChange(of: filter) { _, f in announceFilter(f) }
            }
            .textCase(nil)
            .foregroundStyle(Color.primary)
            .padding(.bottom, 4)
        }
    }

    // MARK: Sections

    private struct TaskGroup {
        let kind: SectionKind
        let items: [TaskItem]
    }

    private var groups: [TaskGroup] {
        var result: [TaskGroup] = []
        if filter != .completed {
            let active = model.tasks
                .filter { !$0.isDone || model.settling.contains($0.id) }
                .sorted(by: sortActive)
            for kind in [SectionKind.overdue, .today, .upcoming, .noDate] {
                let items = active.filter { activeSection($0) == kind }
                if !items.isEmpty { result.append(TaskGroup(kind: kind, items: items)) }
            }
        }
        if filter != .active {
            let done = model.tasks
                .filter { $0.isDone && !model.settling.contains($0.id) }
                .sorted { ($0.completedAt ?? .distantPast) > ($1.completedAt ?? .distantPast) }
            if !done.isEmpty { result.append(TaskGroup(kind: .completed, items: done)) }
        }
        return result
    }

    private func activeSection(_ task: TaskItem) -> SectionKind {
        guard let due = task.due else { return .noDate }
        let n = Day.diff(due, from: today)
        return n < 0 ? .overdue : n == 0 ? .today : .upcoming
    }

    private func sortActive(_ a: TaskItem, _ b: TaskItem) -> Bool {
        switch (a.due, b.due) {
        case let (x?, y?): return x == y ? a.createdAt < b.createdAt : x < y
        case (.some, nil): return true
        case (nil, .some): return false
        case (nil, nil): return a.createdAt < b.createdAt
        }
    }

    @ViewBuilder
    private func section(_ group: TaskGroup) -> some View {
        let expanded = !collapsed.contains(group.kind)
        Section {
            if expanded {
                ForEach(group.items) { task in
                    TaskRow(task: task, today: today, settling: model.settling.contains(task.id)) {
                        model.toggle(task.id, onToday: true)
                    }
                    // Swipe left for Delete; a full swipe deletes. No confirmation: the Undo toast follows,
                    // and Delete in the task details is the non-gesture alternative.
                    .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                        Button("Delete", role: .destructive) {
                            model.delete(task.id)
                        }
                    }
                }
            }
        } header: {
            Button {
                withAnimation(.easeInOut(duration: 0.25)) {
                    if expanded { collapsed.insert(group.kind) } else { collapsed.remove(group.kind) }
                }
            } label: {
                HStack(spacing: 8) {
                    Text(group.kind.title)
                        .font(.title3.bold())
                        .foregroundStyle(group.kind == .overdue ? Palette.destructive : Color.primary)
                    Spacer()
                    Text("\(group.items.count)")
                        .font(.subheadline.monospacedDigit())
                        .foregroundStyle(Palette.secondaryText)
                    Image(systemName: "chevron.down")
                        .font(.footnote.weight(.bold))
                        .foregroundStyle(Palette.accent)
                        .rotationEffect(.degrees(expanded ? 0 : -90))
                }
                .frame(minHeight: 44)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .textCase(nil)
            .accessibilityLabel("\(group.kind.title), \(group.items.count) \(group.items.count == 1 ? "task" : "tasks")")
            .accessibilityValue(expanded ? "Expanded" : "Collapsed")
            .accessibilityHint(expanded ? "Collapses the section" : "Expands the section")
            .accessibilityAddTraits(.isHeader)
        }
    }

    // MARK: All done and empty states

    private var doneCount: Int { model.tasks.filter(\.isDone).count }

    /// Hidden while an empty state shows, so the screen never has two messages (UAT D-03).
    private var showAllDone: Bool {
        guard emptyState == nil else { return false }
        let set = model.tasks.filter { $0.isInTodaySet(today: today) }
        return filter != .completed && !set.isEmpty && set.allSatisfy(\.isDone) && model.settling.isEmpty
    }

    private var laterOpenCount: Int {
        model.tasks.filter { task in
            guard !task.isDone else { return false }
            guard let due = task.due else { return true }
            return Day.diff(due, from: today) > 0
        }.count
    }

    private var emptyState: EmptyStateView? {
        if loadFailed {
            return EmptyStateView(mood: .error, title: "Couldn’t Load Your Tasks",
                                  message: "Your saved tasks weren’t changed. Try again.",
                                  actionTitle: "Try Again", actionIcon: "arrow.clockwise") { model.retryLoad() }
        }
        guard groups.isEmpty else { return nil }
        if model.tasks.isEmpty {
            return EmptyStateView(mood: .empty, title: "No Tasks Yet", message: "Add your first task to plan your day.",
                                  actionTitle: "New Task", actionIcon: "plus") { showingNewTask = true }
        }
        // No button in the filter states: the New Task button stays on screen (UAT D-03).
        if filter == .active {
            return EmptyStateView(title: "All Caught Up", message: "Every task is done. Enjoy the rest of your day.")
        }
        return EmptyStateView(title: "Nothing Completed Yet", message: "Tasks you check off will appear here.")
    }

    private func announceFilter(_ f: TaskFilter) {
        let n: Int
        switch f {
        case .all: n = model.tasks.count
        case .active: n = model.tasks.filter { !$0.isDone }.count
        case .completed: n = model.tasks.filter(\.isDone).count
        }
        let noun = n == 1 ? "task" : "tasks"
        model.announce(f == .all ? "Showing all \(n) \(noun)" : "Showing \(n) \(f.label.lowercased()) \(noun)")
    }
}

// MARK: - Row

struct TaskRow: View {
    let task: TaskItem
    let today: Date
    var settling = false
    let onToggle: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            CheckCircle(isOn: task.isDone, label: (task.isDone ? "Reopen task: " : "Complete task: ") + task.title, action: onToggle)
            NavigationLink(value: task.id) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(task.title)
                        .strikethrough(task.isDone)
                        .foregroundStyle(task.isDone ? Palette.secondaryText : Color.primary)
                    if let meta {
                        HStack(spacing: 5) {
                            if let icon = meta.icon {
                                Image(systemName: icon).imageScale(.small)
                            }
                            Text(meta.text)
                                .lineLimit(meta.icon == nil ? 1 : nil)
                        }
                        .font(.subheadline)
                        .foregroundStyle(meta.overdue ? Palette.destructive : Palette.secondaryText)
                    }
                }
                .padding(.vertical, 4)
            }
        }
    }

    private var meta: (text: String, icon: String?, overdue: Bool)? {
        if task.isDone {
            let when = Day.diff(task.completedAt ?? today, from: today)
            let text = when == 0 ? "Completed today" : when == -1 ? "Completed yesterday" : "Completed \(Day.short(task.completedAt ?? today))"
            return (text, "checkmark", false)
        }
        if let due = task.due {
            let n = Day.diff(due, from: today)
            if n < 0 { return (n == -1 ? "Due yesterday" : "Due \(-n) days ago", "calendar", true) }
            if n > 0 { return (n == 1 ? "Tomorrow" : Day.short(due), "calendar", false) }
        }
        return task.notes.isEmpty ? nil : (task.notes, nil, false)
    }
}

/// Reminders-style round checkbox. The check is drawn in the on-accent colour so it keeps contrast in dark mode.
struct CheckCircle: View {
    let isOn: Bool
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            ZStack {
                Circle()
                    .strokeBorder(isOn ? Palette.accent : Palette.secondaryText, lineWidth: 1.5)
                    .background(Circle().fill(isOn ? Palette.accent : Color.clear))
                if isOn {
                    Image(systemName: "checkmark")
                        .font(.system(size: 12, weight: .bold))
                        .foregroundStyle(Palette.onAccent)
                }
            }
            .frame(width: 24, height: 24)
            .frame(width: 44, height: 44)
            .contentShape(Rectangle())
            .animation(.easeOut(duration: 0.15), value: isOn)
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(label)
        .accessibilityAddTraits(isOn ? .isSelected : [])
        .sensoryFeedback(.success, trigger: isOn) { _, new in new }
    }
}

struct AllDoneCard: View {
    @Environment(AppModel.self) private var model
    let laterOpen: Int

    var body: some View {
        Section {
            HStack(spacing: 12) {
                TallyView(mood: .done, size: 80, celebrate: model.celebrateToken)
                VStack(alignment: .leading, spacing: 2) {
                    Text("All done for today")
                        .font(.headline)
                        .accessibilityAddTraits(.isHeader)
                    Text(laterOpen > 0
                         ? "Nice work. \(laterOpen) \(laterOpen == 1 ? "task is" : "tasks are") still coming up."
                         : "Nice work. Enjoy the rest of your day.")
                        .font(.subheadline)
                        .foregroundStyle(Palette.secondaryText)
                }
            }
            .padding(.vertical, 4)
            .accessibilityElement(children: .combine)
        }
    }
}

struct EmptyStateView: View {
    /// Tally's mood, or nil for the plain check icon.
    var mood: TallyMood? = nil
    let title: String
    let message: String
    var actionTitle: String? = nil
    var actionIcon = "plus"
    var action: () -> Void = {}

    var body: some View {
        ContentUnavailableView {
            VStack(spacing: 12) {
                if let mood {
                    TallyView(mood: mood, size: 120)
                } else {
                    Image(systemName: "checkmark.circle")
                        .font(.system(size: 52))
                        .foregroundStyle(Palette.secondaryText)
                        .accessibilityHidden(true)
                }
                Text(title)
                    .font(.title2.bold())
            }
        } description: {
            Text(message)
                .foregroundStyle(Palette.secondaryText)
        } actions: {
            if let actionTitle {
                Button {
                    action()
                } label: {
                    Label(actionTitle, systemImage: actionIcon)
                }
                .buttonStyle(ProminentButtonStyle(fullWidth: false))
            }
        }
        .padding(.top, 120)
    }
}
