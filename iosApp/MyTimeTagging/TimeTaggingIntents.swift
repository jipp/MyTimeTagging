import AppIntents
import Shared
import Foundation

@available(iOS 16.0, *)
enum ActionType: String, AppEnum {
    case clockIn = "clock-in"
    case clockOut = "clock-out"
    case oncl = "ONCL"
    case ill = "ILL"
    case vac = "VAC"
    case flx = "FLX"
    case travelStart = "TRAV-in"
    case travelEnd = "TRAV-out"
    case clockToggle = "clock-toggle"
    case travelToggle = "trav-toggle"
    case export = "export"

    static var typeDisplayRepresentation = TypeDisplayRepresentation(name: "action_type_display")
    static var caseDisplayRepresentations: [ActionType: DisplayRepresentation] = [
        .clockIn: DisplayRepresentation(title: "action_clock_in"),
        .clockOut: DisplayRepresentation(title: "action_clock_out"),
        .oncl: DisplayRepresentation(title: "action_oncl"),
        .ill: DisplayRepresentation(title: "action_ill"),
        .vac: DisplayRepresentation(title: "action_vacation"),
        .flx: DisplayRepresentation(title: "action_flx"),
        .travelStart: DisplayRepresentation(title: "action_travel_start"),
        .travelEnd: DisplayRepresentation(title: "action_travel_end"),
        .clockToggle: DisplayRepresentation(title: "action_clock_toggle"),
        .travelToggle: DisplayRepresentation(title: "action_travel_toggle"),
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
        Summary("Stamp \(\.$action)")
    }

    func perform() async throws -> some IntentResult & ReturnsValue<String> {
        DatabaseSingleton().doInit(driverFactory: DriverFactory(), settings: Settings())
        let deps = DatabaseSingleton().instance
        let dbHelper = deps.databaseHelper
        let settings = deps.settings
        let now = Platform_iosKt.currentTimeMillis()

        if action == .export {
            // Fall back to current month (1st to last day)
            let start = Platform_iosKt.startOfMonthMillis()
            let end = Platform_iosKt.endOfMonthMillis()
            let entries = dbHelper.getEntriesInRangeBlocking(startTs: start, endTs: end)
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

        dbHelper.smartInsertBlocking(action: action.rawValue, timestamp: now, force: false)
        
        return .result(value: String(format: String(localized: "result_stamped"), action.rawValue))
    }
}

@available(iOS 16.0, *)
struct MyTimeTaggingShortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: StampTimeIntent(),
            phrases: [
                "Stamp \(\.$action) with \(.applicationName)",
                "\(.applicationName) \(\.$action)"
            ],
            shortTitle: LocalizedStringResource("shortcut_title"),
            systemImageName: "timer"
        )
    }
}
