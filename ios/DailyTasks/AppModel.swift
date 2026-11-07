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
    private(set) var tasks: [TaskItem] = []
    var path: [UUID] = []
    private(set) var toast: Toast?
    /// Tasks just completed on Today that stay in place (struck through) before moving to Completed.
    private(set) var settling: Set<UUID> = []
    /// Set when a completion closes the last open task of today; the All done card celebrates once.
    var celebrateToken: UUID?

    @ObservationIgnored private var toastTask: Task<Void, Never>?
    @ObservationIgnored private let fileURL: URL

    init(fileURL: URL? = nil) {
        if let fileURL {
            self.fileURL = fileURL
        } else {
            let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
            try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
            self.fileURL = dir.appendingPathComponent("tasks.json")
        }
        load()
        #if DEBUG
        if DemoLaunch.demo { tasks = DemoLaunch.sampleTasks(); isDemo = true }
        if DemoLaunch.openDetail, let first = tasks.first(where: { !$0.isDone }) { path = [first.id] }
        #endif
    }

    /// Debug demo mode keeps sample tasks in memory only.
    @ObservationIgnored private var isDemo = false

    // MARK: Storage

    private func load() {
        guard let data = try? Data(contentsOf: fileURL) else { return }
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        if let decoded = try? decoder.decode([TaskItem].self, from: data) {
            tasks = decoded
        } else {
            // Keep the unreadable file so nothing is lost, then start fresh.
            let backup = fileURL.deletingLastPathComponent()
                .appendingPathComponent("tasks-unreadable-\(Int(Date().timeIntervalSince1970)).json")
            try? FileManager.default.moveItem(at: fileURL, to: backup)
        }
    }

    private func save() {
        guard !isDemo else { return }
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        guard let data = try? encoder.encode(tasks) else { return }
        try? data.write(to: fileURL, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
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
        let message = allDoneNow ? "All done for today" : done ? "Task completed" : "Task reopened"
        showToast(message, actionTitle: "Undo") { [weak self] in
            self?.celebrateToken = nil
            self?.setDone(id, !done)
            self?.announce(done ? "Task reopened" : "Task completed")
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
