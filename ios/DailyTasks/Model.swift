import Foundation
import SwiftUI

/// One task. `due` is stored as the start of a calendar day (or nil for "No date").
struct TaskItem: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var title: String
    var notes: String = ""
    var due: Date?
    var isDone: Bool = false
    var completedAt: Date?
    var createdAt: Date = Date()
}

enum ThemePreference: String, CaseIterable, Identifiable {
    case system, light, dark
    var id: String { rawValue }

    var label: String {
        switch self {
        case .system: return "System"
        case .light: return "Light"
        case .dark: return "Dark"
        }
    }

    var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

enum TaskFilter: String, CaseIterable, Identifiable {
    case all, active, completed
    var id: String { rawValue }
    var label: String {
        switch self {
        case .all: return "All"
        case .active: return "Active"
        case .completed: return "Completed"
        }
    }
}

enum SectionKind: String, CaseIterable, Identifiable {
    case overdue, today, upcoming, noDate, completed
    var id: String { rawValue }
    var title: String {
        switch self {
        case .overdue: return "Overdue"
        case .today: return "Today"
        case .upcoming: return "Upcoming"
        case .noDate: return "No Date"
        case .completed: return "Completed"
        }
    }
}

/// Brand colours from the asset catalog (Increase Contrast values where the system defaults fall under 4.5:1).
enum Palette {
    static let accent = Color("AccentColor")
    static let onAccent = Color("OnAccent")
    static let accentSoft = Color("AccentSoft")
    static let destructive = Color("Destructive")
    static let secondaryText = Color("SecondaryText")
}

/// Calendar helpers. All comparisons are by calendar day in the user's current calendar and time zone.
enum Day {
    static var calendar: Calendar { Calendar.current }

    static func start(_ date: Date) -> Date { calendar.startOfDay(for: date) }

    static func today() -> Date { start(Date()) }

    static func adding(_ days: Int, to date: Date) -> Date {
        calendar.date(byAdding: .day, value: days, to: start(date)) ?? date
    }

    /// Whole days from `today` to `date` (negative = in the past).
    static func diff(_ date: Date, from today: Date) -> Int {
        calendar.dateComponents([.day], from: start(today), to: start(date)).day ?? 0
    }

    /// "Sat, Nov 7", plus the year when it is not the current year.
    static func short(_ date: Date) -> String {
        let sameYear = calendar.isDate(date, equalTo: Date(), toGranularity: .year)
        if sameYear {
            return date.formatted(.dateTime.weekday(.abbreviated).month(.abbreviated).day())
        }
        return date.formatted(.dateTime.weekday(.abbreviated).month(.abbreviated).day().year())
    }

    /// "Saturday, November 7"
    static func long(_ date: Date) -> String {
        date.formatted(.dateTime.weekday(.wide).month(.wide).day())
    }

    static func relative(_ date: Date, today: Date) -> String {
        switch diff(date, from: today) {
        case 0: return "today"
        case 1: return "tomorrow"
        case -1: return "yesterday"
        default: return short(date)
        }
    }
}

extension TaskItem {
    func isOverdue(today: Date) -> Bool {
        guard !isDone, let due else { return false }
        return Day.diff(due, from: today) < 0
    }

    /// Belongs to "today's tasks" for the All done card: due today, or overdue and still open or completed today.
    func isInTodaySet(today: Date) -> Bool {
        guard let due else { return false }
        let n = Day.diff(due, from: today)
        if n == 0 { return true }
        guard n < 0 else { return false }
        if !isDone { return true }
        if let completedAt { return Day.diff(completedAt, from: today) == 0 }
        return false
    }

    func section(today: Date) -> SectionKind {
        if isDone { return .completed }
        guard let due else { return .noDate }
        let n = Day.diff(due, from: today)
        return n < 0 ? .overdue : n == 0 ? .today : .upcoming
    }
}
