import AppIntents
import Shared
import Foundation

@available(iOS 16.0, *)
enum ActionType: String, AppEnum {
    case checkIn = "check-in"
    case checkOut = "check-out"
    case oncl = "oncl"
    case export = "export"

    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Aktion"
    static var caseDisplayRepresentations: [ActionType: DisplayRepresentation] = [
        .checkIn: "Check-In",
        .checkOut: "Check-Out",
        .oncl: "Bereitschaft (oncl)",
        .export: "Export"
    ]
}

@available(iOS 16.0, *)
struct StampTimeIntent: AppIntent {
    static var title: LocalizedStringResource = "Zeit stempeln"
    static var description = IntentDescription("Erstellt sofort einen Zeitstempel in MyTimeTagging.")

    @Parameter(title: "Aktion")
    var action: ActionType

    @Parameter(title: "Von (yyyy-MM-dd)", default: nil)
    var fromDate: String?

    @Parameter(title: "Bis (yyyy-MM-dd)", default: nil)
    var toDate: String?

    static var parameterSummary: some ParameterSummary {
        Summary("Stemple \(\.$action)")
    }

    func perform() async throws -> some IntentResult & ReturnsValue<String> {
        let dbHelper = DatabaseHelper(driverFactory: DriverFactory())
        let settings = Settings()
        let now = Platform_iosKt.currentTimeMillis()

        // Apply date overrides if provided
        if let from = fromDate, let millis = Platform_iosKt.parseDateToMillis(formatted: from) as? Int64 {
            settings.putLong(key: "start_date_millis", value: millis)
        }
        if let to = toDate, let millis = Platform_iosKt.parseDateToMillis(formatted: to) as? Int64 {
            settings.putLong(key: "end_date_millis", value: millis)
        }

        if action == .export {
            let start = settings.getLong(key: "start_date_millis", defaultValue: Platform_iosKt.startOfTodayMillis())
            let end = settings.getLong(key: "end_date_millis", defaultValue: now + 86400000)
            let entries = dbHelper.getEntriesInRangeBlocking(start: start, end: end)
            let json = buildJsonExport(entries: entries)
            let startDate = Platform_iosKt.formatDate(millis: start)
            let endDate = Platform_iosKt.formatDate(millis: end)
            let fileName = "timetagging_\(startDate)_\(endDate).json"
            if let path = Platform_iosKt.saveFileToExportFolder(fileName: fileName, content: json) {
                return .result(value: "Exportiert: \(path)")
            } else {
                return .result(value: "Export fehlgeschlagen")
            }
        }

        if action == .oncl {
            let start = settings.getLong(key: "start_date_millis", defaultValue: Platform_iosKt.startOfTodayMillis())
            let end = settings.getLong(key: "end_date_millis", defaultValue: now + 86400000)
            if dbHelper.hasOnclInRangeBlocking(start: start, end: end) {
                return .result(value: "Bereitschaft bereits erfasst")
            }
        }
        
        dbHelper.insertEntryBlocking(buttonId: action.rawValue, timestamp: now)
        
        let label: String
        switch action {
            case .checkIn: label = "Check-In"
            case .checkOut: label = "Check-Out"
            case .oncl: label = "Bereitschaft (oncl)"
            case .export: label = "Export"
        }

        return .result(value: "Erfolgreich gestempelt: \(label)")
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
            shortTitle: "Zeit stempeln",
            systemImageName: "timer"
        )
    }
}
