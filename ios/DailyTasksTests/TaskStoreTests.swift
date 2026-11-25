import XCTest
@testable import DailyTasks

/// Saved-data handling (UAT D-08): damaged tasks are skipped and counted, the rest are kept, the original is backed up.
final class TaskStoreTests: XCTestCase {
    private var dir: URL!
    private var file: URL { dir.appendingPathComponent("tasks.json") }
    private var store: TaskStore { TaskStore(fileURL: file, now: { Date(timeIntervalSince1970: 1_800_000_000) }) }
    private var backup: URL { dir.appendingPathComponent("tasks-unreadable-1800000000.json") }

    override func setUpWithError() throws {
        dir = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    }

    override func tearDownWithError() throws {
        try? FileManager.default.removeItem(at: dir)
    }

    private func write(_ json: String) throws {
        try Data(json.utf8).write(to: file)
    }

    private let valid = """
    {"id":"6F9619FF-8B86-D011-B42D-00C04FC964FF","title":"Book dentist","notes":"","isDone":false,"createdAt":"2026-11-20T09:00:00Z"}
    """

    func testMissingFileIsAFirstLaunch() {
        XCTAssertEqual(store.load(), .noFile)
    }

    func testSaveAndLoadRoundTrip() throws {
        let task = TaskItem(title: "Renew car registration", notes: "Form B", due: Day.today(),
                            createdAt: Date(timeIntervalSince1970: 1_790_000_000))
        try store.save([task])
        XCTAssertEqual(store.load(), .loaded([task]))
    }

    func testDamagedTasksAreSkippedAndTheRestKept() throws {
        // A task without a title, and an entry that isn't a task at all.
        try write("[\(valid),{\"id\":\"1C2B3A4D-0000-0000-0000-000000000001\",\"notes\":\"x\"},42]")
        guard case let .partial(tasks, skipped) = store.load() else { return XCTFail("Expected a partial load") }
        XCTAssertEqual(tasks.map(\.title), ["Book dentist"])
        XCTAssertEqual(skipped, 2)
        // The original is backed up and the file now holds only the readable task.
        XCTAssertTrue(FileManager.default.fileExists(atPath: backup.path))
        XCTAssertEqual(store.load(), .loaded(tasks))
    }

    func testAFileThatIsNotATaskListIsBackedUp() throws {
        try write("{ not json")
        XCTAssertEqual(store.load(), .unreadable)
        XCTAssertFalse(FileManager.default.fileExists(atPath: file.path))
        XCTAssertTrue(FileManager.default.fileExists(atPath: backup.path))
    }

    func testAFileThatCantBeReadIsLeftAlone() throws {
        // A directory in place of the file can't be read as data.
        try FileManager.default.createDirectory(at: file, withIntermediateDirectories: true)
        XCTAssertEqual(store.load(), .failed)
        XCTAssertTrue(FileManager.default.fileExists(atPath: file.path))
    }
}
