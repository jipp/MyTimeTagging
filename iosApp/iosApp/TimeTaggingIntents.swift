import AppIntents
import Shared
import Foundation

@available(iOS 16.0, *)
enum ActionType: String, AppEnum {
    case checkIn = "check-in"
    case checkOut = "check-out"
    case oncl = "oncl"

    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Aktion"
    static var caseDisplayRepresentations: [ActionType: DisplayRepresentation] = [
        .checkIn: "Check-In",
        .checkOut: "Check-Out",
        .oncl: "Bereitschaft (oncl)"
    ]
}

@available(iOS 16.0, *)
struct StampTimeIntent: AppIntent {
    static var title: LocalizedStringResource = "Zeit stempeln"
    static var description = IntentDescription("Erstellt sofort einen Zeitstempel in MyTimeTagging.")

    @Parameter(title: "Aktion")
    var action: ActionType

    static var parameterSummary: some ParameterSummary {
        Summary("Stemple \(\.$action)")
    }

    func perform() async throws -> some IntentResult & ReturnsValue<String> {
        let dbHelper = DatabaseHelper(driverFactory: DriverFactory())
        let settings = Settings()
        let now = Platform_iosKt.currentTimeMillis()
        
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
        }

        return .result(value: "Erfolgreich gestempelt: \(label)")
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
