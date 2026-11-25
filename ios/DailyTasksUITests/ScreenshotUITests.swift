import XCTest

/// Captures the screens and states compared against the approved web prototype. Screenshots are kept as test
/// attachments (exported by CI); the tests only check that each state is reached.
final class ScreenshotUITests: XCTestCase {
    private var storeDir: URL!
    private var storeFile: URL { storeDir.appendingPathComponent("tasks.json") }

    override func setUpWithError() throws {
        continueAfterFailure = false
        storeDir = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try FileManager.default.createDirectory(at: storeDir, withIntermediateDirectories: true)
    }

    override func tearDownWithError() throws {
        try? FileManager.default.removeItem(at: storeDir)
    }

    private func launch(demo: Bool = true, onboarded: Bool = true, theme: String = "light", largeText: Bool = false) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments += ["-onboarded", onboarded ? "YES" : "NO", "-themePreference", theme]
        if demo { app.launchArguments.append("-demo") }
        if largeText { app.launchArguments += ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityL"] }
        app.launchEnvironment["DT_STORE_PATH"] = storeFile.path
        app.launch()
        return app
    }

    private func snap(_ name: String, settle: TimeInterval = 1.2) {
        Thread.sleep(forTimeInterval: settle)
        let shot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        shot.name = name
        shot.lifetime = .keepAlways
        add(shot)
    }

    private func wait(_ element: XCUIElement, _ what: String) {
        XCTAssertTrue(element.waitForExistence(timeout: 8), what)
    }

    func testWelcome() {
        let app = launch(demo: false, onboarded: false)
        wait(app.buttons["Get Started"], "welcome")
        snap("ios-01-welcome", settle: 2)
        app.terminate()
        let dark = launch(demo: false, onboarded: false, theme: "dark")
        wait(dark.buttons["Get Started"], "welcome dark")
        snap("ios-02-welcome-dark", settle: 2)
        dark.terminate()
        let large = launch(demo: false, onboarded: false, largeText: true)
        wait(large.buttons["Get Started"], "welcome large text")
        snap("ios-03-welcome-largetext", settle: 2)
    }

    func testToday() {
        let app = launch()
        wait(app.staticTexts["Renew car registration"], "today")
        snap("ios-10-today")
        app.segmentedControls.buttons["Completed"].tap()
        snap("ios-11-today-completed-filter")
        app.terminate()
        let dark = launch(theme: "dark")
        wait(dark.staticTexts["Renew car registration"], "today dark")
        snap("ios-12-today-dark")
        dark.terminate()
        let large = launch(largeText: true)
        wait(large.staticTexts["Renew car registration"], "today large text")
        snap("ios-13-today-largetext")
    }

    /// At the largest accessibility text size, the end of the list scrolls clear of the floating New Task button.
    func testLargestTextEndOfList() {
        let app = XCUIApplication()
        app.launchArguments += ["-onboarded", "YES", "-themePreference", "light", "-demo",
                                "-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL"]
        app.launchEnvironment["DT_STORE_PATH"] = storeFile.path
        app.launch()
        wait(app.staticTexts["Renew car registration"], "today at the largest text size")
        for _ in 0..<12 { app.swipeUp() }
        let lastRow = app.cells.containing(.staticText, identifier: "Order replacement water filter").firstMatch
        wait(lastRow, "last task")
        let button = app.buttons["New Task"].firstMatch
        XCTAssertTrue(lastRow.isHittable, "last task can be tapped")
        XCTAssertLessThanOrEqual(lastRow.frame.maxY, button.frame.minY + 0.5,
                                 "last row ends above the New Task button: \(lastRow.frame) vs \(button.frame)")
        snap("ios-14-today-xxxl-end")
    }

    func testTaskForm() {
        let app = launch()
        app.buttons["New Task"].firstMatch.tap()
        let field = app.textFields["Title"]
        wait(field, "new task sheet")
        snap("ios-20-new-task")
        app.buttons["Add"].tap()
        wait(app.staticTexts["Enter a title for this task"], "validation")
        snap("ios-21-new-task-validation")
        field.tap()
        field.typeText(String(repeating: "Plan the quarterly review ", count: 3))
        wait(app.staticTexts["78 of 80 characters"], "counter from 60 (D-09)")
        snap("ios-22-new-task-counter")
        app.terminate()

        let picker = launch()
        picker.buttons["New Task"].firstMatch.tap()
        wait(picker.buttons["Pick a Date"], "due date options")
        picker.buttons["Pick a Date"].tap()
        wait(picker.datePickers.firstMatch, "calendar")
        snap("ios-23-new-task-date-picker")
        picker.terminate()

        let dark = launch(theme: "dark")
        dark.buttons["New Task"].firstMatch.tap()
        wait(dark.textFields["Title"], "new task sheet dark")
        snap("ios-24-new-task-dark")
    }

    func testDetailsEditAndDelete() {
        let app = launch()
        app.staticTexts["Renew car registration"].tap()
        wait(app.navigationBars["Task Details"], "details")
        snap("ios-30-details")
        app.buttons["Edit Task"].tap()
        wait(app.textFields["Title"], "edit sheet")
        snap("ios-31-edit")
        app.buttons["Cancel"].tap()
        app.buttons["Delete Task"].tap()
        wait(app.alerts["Delete Task?"], "delete confirmation")
        snap("ios-32-delete-confirmation", settle: 0.8)
        app.alerts["Delete Task?"].buttons["Delete"].tap()
        wait(app.buttons["Undo"], "undo toast")
        snap("ios-33-deleted-undo-toast", settle: 0.6)
        app.terminate()

        let dark = launch(theme: "dark")
        dark.staticTexts["Renew car registration"].tap()
        wait(dark.navigationBars["Task Details"], "details dark")
        snap("ios-34-details-dark")
    }

    func testSwipeToDelete() {
        let app = launch()
        let row = app.cells.containing(.staticText, identifier: "Book dentist appointment").firstMatch
        wait(row, "row")
        row.swipeLeft()
        wait(app.buttons["Delete"], "swipe reveals Delete")
        snap("ios-40-swipe-revealed", settle: 0.8)
        app.buttons["Delete"].tap()
        wait(app.buttons["Undo"], "undo toast after swipe")
        snap("ios-41-swipe-deleted-undo", settle: 0.6)
    }

    func testAllDoneAndEmptyStates() throws {
        let app = launch()
        for title in ["Submit Q4 budget draft to Priya", "Renew car registration", "Review pull request #482"] {
            app.buttons["Complete task: \(title)"].tap()
            Thread.sleep(forTimeInterval: 1.3)
        }
        wait(app.staticTexts["All done for today"], "all done card")
        snap("ios-50-all-done", settle: 2)
        app.terminate()

        // Fresh install with no tasks.
        let empty = launch(demo: false)
        wait(empty.staticTexts["No Tasks Yet"], "empty state")
        snap("ios-51-empty")
        empty.terminate()

        // One completed task, Active filter: "All Caught Up" with no button and no All done card (D-03).
        let json = #"[{"id":"6F9619FF-8B86-D011-B42D-00C04FC964FF","title":"Pick up dry cleaning","notes":"","isDone":true,"completedAt":"2026-11-20T10:00:00Z","createdAt":"2026-11-20T09:00:00Z"}]"#
        try Data(json.utf8).write(to: storeFile)
        let caught = launch(demo: false)
        caught.segmentedControls.buttons["Active"].tap()
        wait(caught.staticTexts["All Caught Up"], "all caught up")
        snap("ios-52-all-caught-up")
    }

    func testErrorState() throws {
        try FileManager.default.createDirectory(at: storeFile, withIntermediateDirectories: true)
        let app = launch(demo: false)
        wait(app.staticTexts["Couldn’t Load Your Tasks"], "error state")
        snap("ios-60-load-error")
        app.terminate()
        let dark = launch(demo: false, theme: "dark")
        wait(dark.staticTexts["Couldn’t Load Your Tasks"], "error state dark")
        snap("ios-61-load-error-dark")
    }
}
