import XCTest
@testable import DailyTasks

@MainActor
final class AppModelTests: XCTestCase {
    private var dir: URL!
    private var file: URL { dir.appendingPathComponent("tasks.json") }

    override func setUpWithError() throws {
        dir = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    }

    override func tearDownWithError() throws {
        try? FileManager.default.removeItem(at: dir)
    }

    func testChangesAreSaved() {
        let model = AppModel(fileURL: file)
        model.add(title: "Submit Q4 budget", notes: "", due: Day.today())
        XCTAssertEqual(AppModel(fileURL: file).tasks.map(\.title), ["Submit Q4 budget"])
    }

    func testDeleteOffersUndoThatRestoresTheTask() {
        let model = AppModel(fileURL: file)
        let task = model.add(title: "Review pull request", notes: "", due: nil)
        model.delete(task.id)
        XCTAssertTrue(model.tasks.isEmpty)
        XCTAssertEqual(model.toast?.message, "Task deleted")
        XCTAssertEqual(model.toast?.actionTitle, "Undo")
        model.performToastAction()
        XCTAssertEqual(model.tasks.map(\.id), [task.id])
        XCTAssertEqual(AppModel(fileURL: file).tasks.map(\.id), [task.id])
    }

    func testUnreadableFileShowsTheErrorStateAndIsNeverOverwritten() throws {
        try FileManager.default.createDirectory(at: file, withIntermediateDirectories: true)
        let model = AppModel(fileURL: file)
        XCTAssertEqual(model.loadState, .failed)
        // Nothing is written over the saved data while it can't be read.
        model.add(title: "Should not be saved", notes: "", due: nil)
        var isDirectory: ObjCBool = false
        XCTAssertTrue(FileManager.default.fileExists(atPath: file.path, isDirectory: &isDirectory))
        XCTAssertTrue(isDirectory.boolValue)
    }

    func testTryAgainLoadsOnceTheFileIsReadable() throws {
        try FileManager.default.createDirectory(at: file, withIntermediateDirectories: true)
        let model = AppModel(fileURL: file)
        XCTAssertEqual(model.loadState, .failed)
        try FileManager.default.removeItem(at: file)
        try TaskStore(fileURL: file).save([TaskItem(title: "Call Mom")])
        model.retryLoad()
        XCTAssertEqual(model.loadState, .ready)
        XCTAssertEqual(model.tasks.map(\.title), ["Call Mom"])
    }

    func testTodayStartsAtTheCurrentDay() {
        let model = AppModel(fileURL: file)
        XCTAssertEqual(model.today, Day.today())
        model.refreshToday()
        XCTAssertEqual(model.today, Day.today())
    }

    /// UAT D-07: when the system reports a new day, Today and the groups move to it without relaunching.
    func testDayChangeNotificationMovesToTheNewDay() async throws {
        final class Clock { var date = Date(timeIntervalSince1970: 1_790_000_000) }
        let clock = Clock()
        let model = AppModel(fileURL: file, now: { clock.date })
        XCTAssertEqual(model.today, Day.start(clock.date))
        // A task due "tomorrow" becomes due today once the day changes.
        let tomorrow = Day.adding(1, to: model.today)
        model.add(title: "Book dentist", notes: "", due: tomorrow)
        XCTAssertFalse(model.tasks[0].isInTodaySet(today: model.today))

        try await Task.sleep(for: .milliseconds(200)) // let the observers start listening
        clock.date = clock.date.addingTimeInterval(86_400)
        NotificationCenter.default.post(name: .NSCalendarDayChanged, object: nil)
        for _ in 0..<50 where model.today != Day.start(clock.date) {
            try await Task.sleep(for: .milliseconds(20))
        }
        XCTAssertEqual(model.today, tomorrow)
        XCTAssertTrue(model.tasks[0].isInTodaySet(today: model.today))
    }
}
