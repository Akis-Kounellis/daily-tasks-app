import Foundation
import SwiftUI
import UIKit
import Observation

struct Toast: Identifiable {
    let id = UUID()
    let message: String
    let actionTitle: String?
    let action: (() -> Void)?
}

/// App state: the task list (saved as JSON in Application Support), navigation path and the undo toast.
@MainActor
@Observable
final class AppModel {
    enum LoadState { case ready, failed }

    private(set) var tasks: [TaskItem] = []
    /// `.failed` when the saved file exists but couldn't be read. Nothing is saved until it loads (UAT D-12).
    private(set) var loadState: LoadState = .ready
    /// The current calendar day. Updated at midnight and when the app becomes active (UAT D-07).
    private(set) var today = Day.today()
    var path: [UUID] = []
    private(set) var toast: Toast?
    /// Tasks just completed on Today that stay in place (struck through) before moving to Completed.
    private(set) var settling: Set<UUID> = []
    /// Set when a completion closes the last open task of today; the All done card celebrates once.
    var celebrateToken: UUID?

    @ObservationIgnored private var toastTask: Task<Void, Never>?
    @ObservationIgnored private let store: TaskStore
    @ObservationIgnored private var saveWarned = false
    @ObservationIgnored private var dayObservers: [Task<Void, Never>] = []
    /// The clock; tests pass their own to move to another day.
    @ObservationIgnored private let now: () -> Date

    init(fileURL: URL? = nil, now: @escaping () -> Date = Date.init) {
        self.now = now
        var customURL = fileURL
        #if DEBUG
        // UI tests use their own file (DT_STORE_PATH) instead of the app's saved tasks.
        if customURL == nil { customURL = DemoLaunch.storeURL }
        #endif
        if let customURL {
            try? FileManager.default.createDirectory(at: customURL.deletingLastPathComponent(), withIntermediateDirectories: true)
            store = TaskStore(fileURL: customURL)
        } else {
            let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
            try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
            store = TaskStore(fileURL: dir.appendingPathComponent("tasks.json"))
        }
        today = Day.start(now())
        let notice = apply(store.load())
        #if DEBUG
        if DemoLaunch.demo { tasks = DemoLaunch.sampleTasks(); loadState = .ready; isDemo = true }
        #endif
        if let notice, !isDemo {
            // After the first frame, say that some saved tasks couldn't be read.
            Task { @MainActor [weak self] in
                try? await Task.sleep(for: .milliseconds(600))
                self?.showToast(notice)
            }
        }
        observeDayChanges()
    }

    /// Debug demo mode keeps sample tasks in memory only.
    @ObservationIgnored private var isDemo = false

    // MARK: Storage

    /// Applies a load result and returns the message to show, if any.
    private func apply(_ result: TaskStore.LoadResult) -> String? {
        loadState = .ready
        switch result {
        case .noFile:
            tasks = []
        case .loaded(let loaded):
            tasks = loaded
        case .partial(let loaded, let skipped):
            tasks = loaded
            return skipped == 1
                ? "1 saved task couldn’t be read and was skipped"
                : "\(skipped) saved tasks couldn’t be read and were skipped"
        case .unreadable:
            tasks = []
            return "Saved tasks couldn’t be read, so the list started empty"
        case .failed:
            tasks = []
            loadState = .failed
        }
        return nil
    }

    /// Try Again on the load error state.
    func retryLoad() {
        let notice = apply(store.load())
        if loadState == .failed {
            announce("Still couldn’t load your tasks. Try again.")
            return
        }
        announce(tasks.count == 1 ? "1 task loaded" : "\(tasks.count) tasks loaded")
        if let notice { showToast(notice) }
    }

    private func save() {
        // Never write over a file that couldn't be read.
        guard !isDemo, loadState == .ready else { return }
        do {
            try store.save(tasks)
            saveWarned = false
        } catch {
            guard !saveWarned else { return }
            saveWarned = true
            // After the action's own message, so the warning is the one that stays on screen.
            Task { @MainActor [weak self] in self?.showToast("Couldn’t save changes") }
        }
    }

    // MARK: Day changes

    /// Midnight while the app is open, and time zone or clock changes.
    private func observeDayChanges() {
        for name in [Notification.Name.NSCalendarDayChanged, UIApplication.significantTimeChangeNotification] {
            dayObservers.append(Task { @MainActor [weak self] in
                for await _ in NotificationCenter.default.notifications(named: name) {
                    self?.refreshToday()
                }
            })
        }
    }

    func refreshToday() {
        let current = Day.start(now())
        if current != today { today = current }
    }

    // MARK: Queries

    func task(_ id: UUID) -> TaskItem? { tasks.first { $0.id == id } }

    // MARK: Changes

    @discardableResult
    func add(title: String, notes: String, due: Date?) -> TaskItem {
        let task = TaskItem(title: title, notes: notes, due: due.map(Day.start))
        tasks.insert(task, at: 0)
        save()
        showToast("Task created", actionTitle: "View") { [weak self] in
            self?.path = [task.id]
        }
        return task
    }

    func update(_ id: UUID, title: String, notes: String, due: Date?) {
        guard let i = tasks.firstIndex(where: { $0.id == id }) else { return }
        let before = tasks[i]
        tasks[i].title = title
        tasks[i].notes = notes
        tasks[i].due = due.map(Day.start)
        guard tasks[i] != before else { return }
        save()
        showToast("Changes saved")
    }

    private func setDone(_ id: UUID, _ done: Bool) {
        guard let i = tasks.firstIndex(where: { $0.id == id }) else { return }
        tasks[i].isDone = done
        tasks[i].completedAt = done ? Date() : nil
        save()
    }

    /// Completes or reopens a task with Undo. `onToday` keeps a completed row in place briefly.
    func toggle(_ id: UUID, onToday: Bool) {
        guard let task = task(id) else { return }
        let done = !task.isDone
        let today = Day.today()
        let open = done ? tasks.filter { $0.isInTodaySet(today: today) && !$0.isDone } : []
        let allDoneNow = open.count == 1 && open[0].id == id
        setDone(id, done)
        if done && onToday {
            withAnimation(.easeOut(duration: 0.2)) { _ = settling.insert(id) }
            Task { @MainActor [weak self] in
                try? await Task.sleep(for: .milliseconds(900))
                withAnimation(.easeInOut(duration: 0.3)) { _ = self?.settling.remove(id) }
                if allDoneNow { self?.celebrateToken = UUID() }
            }
        } else if allDoneNow {
            celebrateToken = UUID()
        }
        // From Task Details the button's new label and the Status row already show the change, so there is
        // no Undo toast (UAT finding C). Any pending list Undo is closed so it can't reverse this later change.
        guard onToday else {
            dismissToast()
            announce(done ? "Task completed" : "Task reopened")
            return
        }
        let message = allDoneNow ? "All done for today" : done ? "Task completed" : "Task reopened"
        showToast(message, actionTitle: "Undo") { [weak self] in
            // Undo only reverses the change it was offered for.
            guard let self, self.task(id)?.isDone == done else { return }
            self.celebrateToken = nil
            self.setDone(id, !done)
            self.announce(done ? "Task reopened" : "Task completed")
        }
    }

    func delete(_ id: UUID) {
        guard let index = tasks.firstIndex(where: { $0.id == id }) else { return }
        let removed = tasks.remove(at: index)
        save()
        showToast("Task deleted", actionTitle: "Undo") { [weak self] in
            guard let self else { return }
            self.tasks.insert(removed, at: min(index, self.tasks.count))
            self.save()
            self.announce("Task restored")
        }
    }

    // MARK: Toast

    /// Undo toasts stay 10 s and plain ones 4 s; with VoiceOver on, three times longer.
    func showToast(_ message: String, actionTitle: String? = nil, action: (() -> Void)? = nil) {
        toastTask?.cancel()
        withAnimation(.spring(duration: 0.35)) {
            toast = Toast(message: message, actionTitle: actionTitle, action: action)
        }
        announce(actionTitle == nil ? message : "\(message). \(actionTitle!) available.")
        var seconds: Double = actionTitle == nil ? 4 : 10
        if UIAccessibility.isVoiceOverRunning { seconds *= 3 }
        toastTask = Task { @MainActor [weak self] in
            try? await Task.sleep(for: .seconds(seconds))
            guard !Task.isCancelled else { return }
            withAnimation(.easeOut(duration: 0.25)) { self?.toast = nil }
        }
    }

    func performToastAction() {
        let action = toast?.action
        dismissToast()
        action?()
    }

    func dismissToast() {
        toastTask?.cancel()
        withAnimation(.easeOut(duration: 0.25)) { toast = nil }
    }

    func announce(_ message: String) {
        AccessibilityNotification.Announcement(message).post()
    }
}
