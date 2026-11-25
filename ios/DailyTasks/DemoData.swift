#if DEBUG
import Foundation

/// Debug-only launch hooks for screenshots and UI checks. Not compiled into release builds.
///   -demo           load the prototype's sample tasks (in memory, not saved)
///   -openDetail     open the first open task
///   -openNew        open the New Task sheet
/// Standard UserDefaults launch arguments also work: -onboarded YES, -themePreference dark
/// Environment: DT_STORE_PATH=<file> saves to that file instead of Application Support (UI tests).
enum DemoLaunch {
    static let arguments = Set(ProcessInfo.processInfo.arguments)
    static var storeURL: URL? {
        ProcessInfo.processInfo.environment["DT_STORE_PATH"].map { URL(fileURLWithPath: $0) }
    }
    static var demo: Bool { arguments.contains("-demo") }
    static var openDetail: Bool { arguments.contains("-openDetail") }
    static var openNew: Bool { arguments.contains("-openNew") }

    static func sampleTasks() -> [TaskItem] {
        let today = Day.today()
        func day(_ n: Int) -> Date { Day.adding(n, to: today) }
        func at(_ n: Int) -> Date { day(n).addingTimeInterval(9 * 3600) }
        return [
            TaskItem(title: "Submit Q4 budget draft to Priya", notes: "Include the revised travel line items and the two vendor quotes from Tuesday.", due: day(0), createdAt: at(-3)),
            TaskItem(title: "Renew car registration", notes: "Online at the DMV portal. Have the insurance card and current mileage ready.", due: day(-2), createdAt: at(-9)),
            TaskItem(title: "Review pull request #482", notes: "Auth token refresh: check the edge cases for expired sessions.", due: day(0), createdAt: at(-1)),
            TaskItem(title: "Book dentist appointment", notes: "Dr. Alvarez’s office. Ask about Saturday morning slots.", due: day(1), createdAt: at(-4)),
            TaskItem(title: "Prepare slides for Monday stand-up", due: day(3), createdAt: at(-2)),
            TaskItem(title: "Call Mom about Thanksgiving plans", due: nil, createdAt: at(-6)),
            TaskItem(title: "Pick up dry cleaning", notes: "Ticket #2291: two shirts and the navy blazer.", due: day(0), isDone: true, completedAt: at(0), createdAt: at(-2)),
            TaskItem(title: "Order replacement water filter", due: day(-1), isDone: true, completedAt: at(-1), createdAt: at(-5)),
        ]
    }
}
#endif
