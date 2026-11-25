import SwiftUI

struct TaskDetailView: View {
    @Environment(AppModel.self) private var model
    let taskID: UUID

    @State private var showingEdit = false
    @State private var confirmingDelete = false

    var body: some View {
        if let task = model.task(taskID) {
            content(task)
        } else {
            ContentUnavailableView("Task Not Found", systemImage: "questionmark.circle",
                                   description: Text("This task may have been deleted."))
        }
    }

    private func content(_ task: TaskItem) -> some View {
        let today = model.today
        let overdue = task.isOverdue(today: today)
        return List {
            Section {
                VStack(alignment: .leading, spacing: 8) {
                    if overdue {
                        Label("Overdue", systemImage: "exclamationmark.circle.fill")
                            .font(.footnote.weight(.semibold))
                            .foregroundStyle(Palette.destructive)
                    }
                    Text(task.title)
                        .font(.title.bold())
                        .accessibilityAddTraits(.isHeader)
                    Text(task.notes.isEmpty ? "No notes" : task.notes)
                        .foregroundStyle(Palette.secondaryText)
                }
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets(top: 4, leading: 4, bottom: 8, trailing: 4))
            }
            Section {
                LabeledContent {
                    Text(dueText(task, today: today))
                        .foregroundStyle(overdue ? Palette.destructive : Palette.secondaryText)
                } label: {
                    Label("Due Date", systemImage: "calendar")
                }
                LabeledContent {
                    Text(task.isDone ? "Completed \(Day.relative(task.completedAt ?? today, today: today))" : "To do")
                        .foregroundStyle(Palette.secondaryText)
                } label: {
                    Label("Status", systemImage: task.isDone ? "checkmark.circle.fill" : "circle")
                }
                LabeledContent {
                    Text(Day.short(task.createdAt))
                        .foregroundStyle(Palette.secondaryText)
                } label: {
                    Label("Created", systemImage: "clock")
                }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("Task Details")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .topBarTrailing) {
                Button {
                    showingEdit = true
                } label: {
                    Label("Edit Task", systemImage: "pencil")
                }
                Button(role: .destructive) {
                    confirmingDelete = true
                } label: {
                    Label("Delete Task", systemImage: "trash")
                }
                .tint(Palette.destructive)
            }
        }
        .safeAreaInset(edge: .bottom) {
            Button {
                model.toggle(task.id, onToday: false)
            } label: {
                Label(task.isDone ? "Reopen Task" : "Mark as Complete",
                      systemImage: task.isDone ? "arrow.uturn.backward" : "checkmark")
            }
            .buttonStyle(ProminentButtonStyle(soft: task.isDone))
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .padding(.bottom, 8)
            .background(.bar)
        }
        .sheet(isPresented: $showingEdit) {
            TaskFormView(mode: .edit(task))
        }
        .alert("Delete Task?", isPresented: $confirmingDelete) {
            Button("Delete", role: .destructive) {
                if !model.path.isEmpty { model.path.removeLast() }
                model.delete(task.id)
            }
            Button("Cancel", role: .cancel) {}
        } message: {
            // Not "permanently": Undo follows (UAT D-01).
            Text("“\(task.title)” will be deleted.")
        }
    }

    private func dueText(_ task: TaskItem, today: Date) -> String {
        guard let due = task.due else { return "None" }
        switch Day.diff(due, from: today) {
        case 0: return "Today, \(Day.short(due))"
        case 1: return "Tomorrow, \(Day.short(due))"
        default: return Day.short(due)
        }
    }
}
