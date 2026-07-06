import AppIntents
import Shared
import Foundation

@available(iOS 16.0, *)
enum ActionType: String, AppEnum {
    case checkIn = "check-in"
    case checkOut = "check-out"
    case oncl = "ONCL"
    case ill = "ILL"
    case vac = "VAC"
    case export = "export"

    static var typeDisplayRepresentation = TypeDisplayRepresentation(name: "action_type_display")
    static var caseDisplayRepresentations: [ActionType: DisplayRepresentation] = [
        .checkIn: DisplayRepresentation(title: "action_check_in"),
        .checkOut: DisplayRepresentation(title: "action_check_out"),
        .oncl: DisplayRepresentation(title: "action_oncl"),
        .ill: DisplayRepresentation(title: "action_ill"),
        .vac: DisplayRepresentation(title: "action_vacation"),
        .export: DisplayRepresentation(title: "action_export")
    ]
}

@available(iOS 16.0, *)
struct StampTimeIntent: AppIntent {
    static var title: LocalizedStringResource = "intent_title"
    static var description = IntentDescription(LocalizedStringResource("intent_description"))

    @Parameter(title: LocalizedStringResource("param_action"))
    var action: ActionType

    static var parameterSummary: some ParameterSummary {
        Summary("Stemple \(\.$action)")
    }

    func perform() async throws -> some IntentResult & ReturnsValue<String> {
        let dbHelper = DatabaseHelper(driverFactory: DriverFactory())
        let settings = Settings()
        let now = Platform_iosKt.currentTimeMillis()

        if action == .export {
            // Fall back to current month (1st to last day)
            let start = Platform_iosKt.startOfMonthMillis()
            let end = Platform_iosKt.endOfMonthMillis()
            let entries = dbHelper.getEntriesInRangeBlocking(start: start, end: end)
            let formatStr = settings.getString(key: "export_format", defaultValue: "JSON")
            let format: ExportFormat = formatStr == "CSV" ? .csv : .json
            let content = ExportUtilsKt.buildExport(entries: entries, format: format)
            let startDate = Platform_iosKt.formatDateYYYYMMDD(millis: start)
            let endDate = Platform_iosKt.formatDateYYYYMMDD(millis: end)
            let ext = ExportUtilsKt.exportFileExtension(format: format)
            let fileName = "mytimetagging_\(startDate)_\(endDate).\(ext)"
            let folderPath = settings.getString(key: "export_folder", defaultValue: "")
            if let path = Platform_iosKt.saveFileToExportFolder(fileName: fileName, content: content, folderPath: folderPath) {
                return .result(value: String(format: String(localized: "result_exported"), path))
            } else {
                return .result(value: String(localized: "result_export_failed"))
            }
        }

        // ONCL/ILL/VACATION: enforce once per day
        if action == .oncl || action == .ill || action == .vac {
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
            case .vac: label = String(localized: "action_vacation")
            case .export: label = String(localized: "action_export")
        }

        return .result(value: String(format: String(localized: "result_stamped"), label))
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
