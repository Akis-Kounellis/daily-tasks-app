import SwiftUI

/// New Task and Edit Task sheet.
struct TaskFormView: View {
    enum Mode {
        case new
        case edit(TaskItem)
    }

    enum DueChoice: CaseIterable, Identifiable {
        case today, tomorrow, custom, none
        var id: Self { self }
    }

    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss

    let mode: Mode
    @State private var title: String
    @State private var notes: String
    @State private var choice: DueChoice
    @State private var customDate: Date
    @State private var submitted = false
    @State private var confirmingDiscard = false
    @FocusState private var titleFocused: Bool

    private static let titleLimit = 80
    private static let counterFrom = 60
    private static let notesLimit = 500

    init(mode: Mode) {
        self.mode = mode
        let today = Day.today()
        switch mode {
        case .new:
            _title = State(initialValue: "")
            _notes = State(initialValue: "")
            _choice = State(initialValue: .today)
            _customDate = State(initialValue: today)
        case .edit(let task):
            _title = State(initialValue: task.title)
            _notes = State(initialValue: task.notes)
            _customDate = State(initialValue: task.due ?? today)
            if let due = task.due {
                let n = Day.diff(due, from: today)
                _choice = State(initialValue: n == 0 ? .today : n == 1 ? .tomorrow : .custom)
            } else {
                _choice = State(initialValue: .none)
            }
        }
    }

    private var isNew: Bool { if case .new = mode { return true } else { return false } }
    private var original: TaskItem? { if case .edit(let t) = mode { return t } else { return nil } }

    private var dueDate: Date? {
        switch choice {
        case .today: return Day.today()
        case .tomorrow: return Day.adding(1, to: Day.today())
        case .custom: return Day.start(customDate)
        case .none: return nil
        }
    }

    /// Past dates can't be picked, except a task's existing (overdue) date when editing.
    private var earliestDate: Date {
        let today = Day.today()
        if let due = original?.due, due < today { return due }
        return today
    }

    private var titleInvalid: Bool { submitted && title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }

    private var isDirty: Bool {
        if let original {
            return title != original.title || notes != original.notes || dueDate != original.due
        }
        return !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
            || !notes.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("Title", text: $title)
                        .focused($titleFocused)
                        .submitLabel(.done)
                        .onSubmit(save)
                        .onChange(of: title) { _, v in
                            if v.count > Self.titleLimit { title = String(v.prefix(Self.titleLimit)) }
                        }
                        .accessibilityHint("Required")
                } header: {
                    Text("Title")
                } footer: {
                    if titleInvalid {
                        Label("Enter a title for this task", systemImage: "exclamationmark.circle.fill")
                            .foregroundStyle(Palette.destructive)
                    } else {
                        // The count appears from 60 characters, so the 80 limit isn't silent (UAT D-09).
                        HStack {
                            Text("Required")
                            Spacer()
                            if title.count >= Self.counterFrom {
                                Text("\(title.count)/\(Self.titleLimit)")
                                    .monospacedDigit()
                                    .accessibilityLabel("\(title.count) of \(Self.titleLimit) characters")
                            }
                        }
                        .foregroundStyle(Palette.secondaryText)
                    }
                }

                Section {
                    TextField("Notes", text: $notes, axis: .vertical)
                        .lineLimit(3...8)
                        .onChange(of: notes) { _, v in
                            if v.count > Self.notesLimit { notes = String(v.prefix(Self.notesLimit)) }
                        }
                } header: {
                    Text("Notes")
                } footer: {
                    Text("Optional")
                        .foregroundStyle(Palette.secondaryText)
                }

                Section("Due Date") {
                    ForEach(DueChoice.allCases) { option in
                        Button {
                            withAnimation { choice = option }
                        } label: {
                            HStack {
                                Text(label(option))
                                    .foregroundStyle(Color.primary)
                                Spacer()
                                Text(value(option))
                                    .foregroundStyle(Palette.secondaryText)
                                Image(systemName: "checkmark")
                                    .font(.body.weight(.semibold))
                                    .foregroundStyle(Palette.accent)
                                    .opacity(choice == option ? 1 : 0)
                                    .accessibilityHidden(true)
                            }
                            .contentShape(Rectangle())
                        }
                        .accessibilityAddTraits(choice == option ? .isSelected : [])
                    }
                    if choice == .custom {
                        DatePicker("Due date", selection: $customDate, in: earliestDate..., displayedComponents: .date)
                            .datePickerStyle(.graphical)
                            .tint(Palette.accent)
                    }
                }
            }
            .navigationTitle(isNew ? "New Task" : "Edit Task")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                // iOS 26 sheets use the system close and confirm glyphs; earlier versions use text buttons.
                ToolbarItem(placement: .cancellationAction) {
                    if #available(iOS 26.0, *) {
                        Button(role: .close, action: cancel)
                            .accessibilityLabel("Cancel")
                    } else {
                        Button("Cancel", action: cancel)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    if #available(iOS 26.0, *) {
                        Button(role: .confirm, action: save)
                            .accessibilityLabel(isNew ? "Add" : "Save")
                    } else {
                        Button(isNew ? "Add" : "Save", action: save)
                            .fontWeight(.semibold)
                    }
                }
            }
            .confirmationDialog(isNew ? "Discard New Task?" : "Discard Changes?",
                                isPresented: $confirmingDiscard, titleVisibility: .visible) {
                Button("Discard", role: .destructive) { dismiss() }
                Button("Keep Editing", role: .cancel) {}
            } message: {
                Text(isNew ? "The details you entered won’t be saved." : "Your edits to this task won’t be saved.")
            }
            .interactiveDismissDisabled(isDirty)
            .onAppear {
                if isNew { titleFocused = true }
            }
        }
    }

    private func label(_ option: DueChoice) -> String {
        switch option {
        case .today: return "Today"
        case .tomorrow: return "Tomorrow"
        case .custom: return "Pick a Date"
        case .none: return "No Date"
        }
    }

    private func value(_ option: DueChoice) -> String {
        switch option {
        case .today: return Day.short(Day.today())
        case .tomorrow: return Day.short(Day.adding(1, to: Day.today()))
        case .custom: return choice == .custom ? Day.short(customDate) : ""
        case .none: return ""
        }
    }

    private func cancel() {
        if isDirty { confirmingDiscard = true } else { dismiss() }
    }

    private func save() {
        submitted = true
        let cleanTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanTitle.isEmpty else {
            titleFocused = true
            model.announce("Enter a title for this task")
            return
        }
        let cleanNotes = notes.trimmingCharacters(in: .whitespacesAndNewlines)
        if let original {
            model.update(original.id, title: cleanTitle, notes: cleanNotes, due: dueDate)
        } else {
            model.add(title: cleanTitle, notes: cleanNotes, due: dueDate)
        }
        dismiss()
    }
}
