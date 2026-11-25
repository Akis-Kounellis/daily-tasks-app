import Foundation

/// Reads and writes the task list as JSON in one file. File logic only, so it can be unit tested.
struct TaskStore {
    enum LoadResult: Equatable {
        /// No saved file yet (first launch).
        case noFile
        /// Every saved task was read.
        case loaded([TaskItem])
        /// Some saved tasks were damaged and skipped. The readable ones are kept and the original file is
        /// backed up first (UAT D-08).
        case partial([TaskItem], skipped: Int)
        /// The file isn't a task list at all. It is moved to a backup and the list starts empty.
        case unreadable
        /// The file exists but couldn't be read. Nothing was changed, so loading can be tried again.
        case failed
    }

    let fileURL: URL
    var now: () -> Date = Date.init

    func load() -> LoadResult {
        let fm = FileManager.default
        guard fm.fileExists(atPath: fileURL.path) else { return .noFile }
        guard let data = try? Data(contentsOf: fileURL) else { return .failed }
        guard let decoded = Self.decode(data) else {
            try? fm.moveItem(at: fileURL, to: backupURL())
            return .unreadable
        }
        if decoded.skipped == 0 { return .loaded(decoded.tasks) }
        // Keep the original as a backup, then keep only the readable tasks.
        try? fm.copyItem(at: fileURL, to: backupURL())
        try? save(decoded.tasks)
        return .partial(decoded.tasks, skipped: decoded.skipped)
    }

    func save(_ tasks: [TaskItem]) throws {
        let data = try Self.makeEncoder().encode(tasks)
        try data.write(to: fileURL, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
    }

    /// Decodes each task on its own, so one damaged entry doesn't cost the others.
    /// Returns nil when the data isn't a list at all.
    static func decode(_ data: Data) -> (tasks: [TaskItem], skipped: Int)? {
        guard let entries = try? makeDecoder().decode([LossyTask].self, from: data) else { return nil }
        let tasks = entries.compactMap(\.task)
        return (tasks, entries.count - tasks.count)
    }

    private func backupURL() -> URL {
        fileURL.deletingLastPathComponent()
            .appendingPathComponent("tasks-unreadable-\(Int(now().timeIntervalSince1970)).json")
    }

    private static func makeDecoder() -> JSONDecoder {
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        return decoder
    }

    private static func makeEncoder() -> JSONEncoder {
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        return encoder
    }

    /// One entry of the saved list: a task, or nil when that entry can't be read.
    private struct LossyTask: Decodable {
        let task: TaskItem?
        init(from decoder: Decoder) throws {
            task = try? TaskItem(from: decoder)
        }
    }
}
