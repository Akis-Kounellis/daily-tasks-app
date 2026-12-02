import XCTest

/// End-to-end flows on the simulator, each against its own empty task file (DT_STORE_PATH, debug builds only).
final class TaskFlowUITests: XCTestCase {
    private var app: XCUIApplication!
    private var storeDir: URL!
    private var storeFile: URL { storeDir.appendingPathComponent("tasks.json") }

    override func setUpWithError() throws {
        continueAfterFailure = false
        storeDir = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try FileManager.default.createDirectory(at: storeDir, withIntermediateDirectories: true)
        app = XCUIApplication()
        app.launchArguments += ["-onboarded", "YES", "-themePreference", "light"]
        app.launchEnvironment["DT_STORE_PATH"] = storeFile.path
    }

    override func tearDownWithError() throws {
        try? FileManager.default.removeItem(at: storeDir)
    }

    // MARK: Helpers

    private func createTask(_ title: String) {
        app.buttons["New Task"].firstMatch.tap()
        let field = app.textFields["Title"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        field.tap()
        field.typeText(title)
        app.buttons["Add"].tap()
        XCTAssertTrue(app.staticTexts[title].waitForExistence(timeout: 5), "new task is listed")
    }

    private func row(_ title: String) -> XCUIElement {
        app.cells.containing(.staticText, identifier: title).firstMatch
    }

    private func undo() {
        let undo = app.buttons["Undo"]
        XCTAssertTrue(undo.waitForExistence(timeout: 5), "Undo is offered")
        undo.tap()
    }

    private func waitForGone(_ element: XCUIElement, timeout: TimeInterval = 5) -> Bool {
        let gone = expectation(for: NSPredicate(format: "exists == false"), evaluatedWith: element)
        return XCTWaiter.wait(for: [gone], timeout: timeout) == .completed
    }

    private func savedTitles() throws -> [String] {
        let data = try Data(contentsOf: storeFile)
        let list = try JSONSerialization.jsonObject(with: data) as? [[String: Any]] ?? []
        return list.compactMap { $0["title"] as? String }
    }

    // MARK: Flows

    func testCreateAndEditTask() {
        app.launch()
        createTask("Book dentist")

        app.staticTexts["Book dentist"].tap()
        XCTAssertTrue(app.navigationBars["Task Details"].waitForExistence(timeout: 5))
        app.buttons["Edit Task"].tap()
        let field = app.textFields["Title"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        // Put the cursor at the end of "Book dentist", clear it, type the new title.
        field.coordinate(withNormalizedOffset: CGVector(dx: 0.97, dy: 0.5)).tap()
        field.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: 20) + "Book dentist for Friday")
        app.buttons["Save"].tap()
        XCTAssertTrue(app.staticTexts["Book dentist for Friday"].waitForExistence(timeout: 5), "details show the new title")
        XCTAssertTrue(app.staticTexts["Changes saved"].waitForExistence(timeout: 5))
    }

    func testCompleteAndUndo() {
        app.launch()
        createTask("Submit budget")
        app.buttons["Complete task: Submit budget"].tap()
        XCTAssertTrue(app.buttons["Reopen task: Submit budget"].waitForExistence(timeout: 5), "task is completed")
        undo()
        XCTAssertTrue(app.buttons["Complete task: Submit budget"].waitForExistence(timeout: 5), "Undo reopens it")
    }

    // UAT finding C: Task Details confirms the change in place, with no Undo toast, and a pending list Undo
    // is closed so it can't reverse the later change.
    func testCompleteFromDetailsOffersNoUndo() {
        app.launch()
        createTask("Water plants")
        app.buttons["Complete task: Water plants"].tap()
        XCTAssertTrue(app.buttons["Undo"].waitForExistence(timeout: 5), "the list still offers Undo")
        app.staticTexts["Water plants"].tap()
        XCTAssertTrue(app.navigationBars["Task Details"].waitForExistence(timeout: 5))
        app.buttons["Reopen Task"].tap()
        XCTAssertTrue(app.buttons["Mark as Complete"].waitForExistence(timeout: 5), "button shows the new state")
        XCTAssertTrue(waitForGone(app.buttons["Undo"]), "the earlier list Undo is closed")
        app.buttons["Mark as Complete"].tap()
        XCTAssertTrue(app.buttons["Reopen Task"].waitForExistence(timeout: 5))
        XCTAssertFalse(app.buttons["Undo"].waitForExistence(timeout: 2), "no Undo from Task Details")
        app.navigationBars["Task Details"].buttons.firstMatch.tap()
        XCTAssertTrue(app.buttons["Reopen task: Water plants"].waitForExistence(timeout: 5), "Today shows it completed")
    }

    func testDeleteFromDetailsAsksFirstThenOffersUndo() {
        app.launch()
        createTask("Renew registration")
        app.staticTexts["Renew registration"].tap()
        app.buttons["Delete Task"].tap()
        let alert = app.alerts["Delete Task?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 5))
        XCTAssertTrue(alert.staticTexts["“Renew registration” will be deleted."].exists, "D-01 wording")
        alert.buttons["Delete"].tap()
        XCTAssertTrue(app.navigationBars["Today"].waitForExistence(timeout: 5), "back on Today")
        XCTAssertTrue(waitForGone(row("Renew registration")))
        undo()
        XCTAssertTrue(app.staticTexts["Renew registration"].waitForExistence(timeout: 5), "Undo restores it")
    }

    func testSwipeToDeleteAndUndo() {
        app.launch()
        createTask("Pick up dry cleaning")

        // A short swipe reveals Delete.
        row("Pick up dry cleaning").swipeLeft()
        let delete = app.buttons["Delete"]
        XCTAssertTrue(delete.waitForExistence(timeout: 5), "swipe reveals Delete")
        delete.tap()
        XCTAssertTrue(waitForGone(row("Pick up dry cleaning")))
        XCTAssertTrue(app.staticTexts["Task deleted"].exists)
        undo()
        XCTAssertTrue(app.staticTexts["Pick up dry cleaning"].waitForExistence(timeout: 5), "Undo restores it")

        // A full swipe deletes straight away.
        let cell = row("Pick up dry cleaning")
        let start = cell.coordinate(withNormalizedOffset: CGVector(dx: 0.95, dy: 0.5))
        let end = cell.coordinate(withNormalizedOffset: CGVector(dx: 0.02, dy: 0.5))
        start.press(forDuration: 0.05, thenDragTo: end, withVelocity: .fast, thenHoldForDuration: 0)
        XCTAssertTrue(waitForGone(row("Pick up dry cleaning")), "full swipe deletes")
        undo()
        XCTAssertTrue(app.staticTexts["Pick up dry cleaning"].waitForExistence(timeout: 5))
    }

    func testUnreadableFileShowsErrorAndTryAgainRecovers() throws {
        // A folder where the file should be: the app can't read it (UAT D-12).
        try FileManager.default.createDirectory(at: storeFile, withIntermediateDirectories: true)
        app.launch()
        XCTAssertTrue(app.staticTexts["Couldn’t Load Your Tasks"].waitForExistence(timeout: 5))
        XCTAssertFalse(app.buttons["New Task"].exists, "no add button while saved tasks can't be read")

        // Make the file readable again, then Try Again.
        try FileManager.default.removeItem(at: storeFile)
        let json = #"[{"id":"6F9619FF-8B86-D011-B42D-00C04FC964FF","title":"Call Mom","notes":"","isDone":false,"createdAt":"2026-11-20T09:00:00Z"}]"#
        try Data(json.utf8).write(to: storeFile)
        app.buttons["Try Again"].tap()
        XCTAssertTrue(app.staticTexts["Call Mom"].waitForExistence(timeout: 5), "tasks load after Try Again")
        XCTAssertTrue(app.buttons["New Task"].exists)
    }

    func testTasksAndChangesPersistAcrossLaunches() throws {
        app.launch()
        createTask("Order water filter")
        createTask("Prepare slides")
        app.buttons["Complete task: Prepare slides"].tap()
        XCTAssertEqual(Set(try savedTitles()), ["Order water filter", "Prepare slides"])

        app.terminate()
        app.launch()
        XCTAssertTrue(app.staticTexts["Order water filter"].waitForExistence(timeout: 5))
        XCTAssertTrue(app.buttons["Reopen task: Prepare slides"].exists, "completion was saved")
    }
}
