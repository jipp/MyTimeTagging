import AppIntents
import Shared
import Foundation

@available(iOS 16.0, *)
enum ActionType: String, AppEnum {
    case checkIn = "check-in"
    case checkOut = "check-out"
    case oncl = "oncl"
    case ill = "ill"
    case vacation = "vacation"
    case export = "export"

    static var typeDisplayRepresentation = TypeDisplayRepresentation(name: "action_type_display")
    static var caseDisplayRepresentations: [ActionType: DisplayRepresentation] = [
        .checkIn: DisplayRepresentation(title: "action_check_in"),
        .checkOut: DisplayRepresentation(title: "action_check_out"),
        .oncl: DisplayRepresentation(title: "action_oncl"),
        .ill: DisplayRepresentation(title: "action_ill"),
        .vacation: DisplayRepresentation(title: "action_vacation"),
        .export: DisplayRepresentation(title: "action_export")
    ]
}

@available(iOS 16.0, *)
struct StampTimeIntent: AppIntent {
    static var title: LocalizedStringResource = "intent_title"
    static var description = IntentDescription(LocalizedStringResource("intent_description"))

    @Parameter(title: LocalizedStringResource("param_action"))
    var action: ActionType

    @Parameter(title: LocalizedStringResource("param_from_date"), default: nil)
    var fromDate: String?

    @Parameter(title: LocalizedStringResource("param_to_date"), default: nil)
    var toDate: String?

    static var parameterSummary: some ParameterSummary {
        Summary("Stemple \(\.$action)")
    }

    func perform() async throws -> some IntentResult & ReturnsValue<String> {
        let dbHelper = DatabaseHelper(driverFactory: DriverFactory())
        let settings = Settings()
        let now = Platform_iosKt.currentTimeMillis()

        // Apply date overrides if provided
        if let from = fromDate, let millis = Platform_iosKt.parseDateToMillis(formatted: from) {
            settings.putLong(key: "start_date_millis", value: millis.int64Value)
        }
        if let to = toDate, let millis = Platform_iosKt.parseDateToMillis(formatted: to) {
            settings.putLong(key: "end_date_millis", value: millis.int64Value)
        }

        if action == .export {
            // Use provided dates, fall back to current month (1st to last day)
            var start: Int64
            var end: Int64
            if let from = fromDate, let millis = Platform_iosKt.parseDateToMillis(formatted: from) {
                start = millis.int64Value
            } else {
                start = Platform_iosKt.startOfMonthMillis()
            }
            if let to = toDate, let millis = Platform_iosKt.parseDateToMillis(formatted: to) {
                end = millis.int64Value
            } else {
                end = Platform_iosKt.endOfMonthMillis()
            }
            let entries = dbHelper.getEntriesInRangeBlocking(start: start, end: end)
            let json = buildJsonExport(entries: entries)
            let startDate = Platform_iosKt.formatDate(millis: start)
            let endDate = Platform_iosKt.formatDate(millis: end)
            let fileName = "timetagging_\(startDate)_\(endDate).json"
            let folderPath = settings.getString(key: "export_folder", defaultValue: "")
            if let path = Platform_iosKt.saveFileToExportFolder(fileName: fileName, content: json, folderPath: folderPath) {
                return .result(value: String(format: String(localized: "result_exported"), path))
            } else {
                return .result(value: String(localized: "result_export_failed"))
            }
        }

        // ONCL/ILL/VACATION: enforce once per day
        if action == .oncl || action == .ill || action == .vacation {
            let todayStart = Platform_iosKt.startOfTodayMillis()
            let todayEnd = todayStart + 24 * 60 * 60 * 1000 - 1
            let todayEntries = dbHelper.getEntriesInRangeBlocking(start: todayStart, end: todayEnd)
            let alreadyUsed = todayEntries.contains { $0.button_id == action.rawValue }
            if alreadyUsed {
                return .result(value: String(format: String(localized: "result_already_used_today"), action.rawValue.uppercased()))
            }
        }

        dbHelper.insertEntryBlocking(buttonId: action.rawValue, timestamp: now)
        
        let label: String
        switch action {
            case .checkIn: label = String(localized: "action_check_in")
            case .checkOut: label = String(localized: "action_check_out")
            case .oncl: label = String(localized: "action_oncl")
            case .ill: label = String(localized: "action_ill")
            case .vacation: label = String(localized: "action_vacation")
            case .export: label = String(localized: "action_export")
        }

        return .result(value: String(format: String(localized: "result_stamped"), label))
    }

    private func buildJsonExport(entries: [TimeEntry]) -> String {
        let sorted = entries.sorted { $0.timestamp < $1.timestamp }
        let items = sorted.map { entry in
            "{\"action\":\"\(entry.button_id)\",\"timestamp\":\"\(Platform_iosKt.formatTimestamp(millis: entry.timestamp))\"}"
        }.joined(separator: ",\n    ")
        return "[\n    \(items)\n]"
    }
}

@available(iOS 16.0, *)
struct MyTimeTaggingShortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: StampTimeIntent(),
            phrases: [
                "Stemple \(.applicationName)",
                "\(.applicationName) stempeln",
                "Zeit stempeln mit \(.applicationName)"
            ],
            shortTitle: LocalizedStringResource("shortcut_title"),
            systemImageName: "timer"
        )
    }
}
