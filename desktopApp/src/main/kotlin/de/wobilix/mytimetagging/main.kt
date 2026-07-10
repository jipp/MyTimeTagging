package de.wobilix.mytimetagging

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import mytimetagging.shared.generated.resources.Res
import mytimetagging.shared.generated.resources.app_icon
import org.jetbrains.compose.resources.painterResource

fun main(args: Array<String>) {
    val dbHelper = DatabaseHelper(DriverFactory())
    val settings = Settings()

    if (args.isNotEmpty()) {
        val normalizedAction = Action.normalize(args[0])

        if (normalizedAction != null && normalizedAction != "export") {
            val allEntries = dbHelper.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
            val lastCheck = allEntries.firstOrNull { it.button_id == Action.CLOCK_IN || it.button_id == Action.CLOCK_OUT }?.button_id
            val lastTravel = allEntries.firstOrNull { it.button_id == Action.TRAV_IN || it.button_id == Action.TRAV_OUT }?.button_id

            if (normalizedAction == Action.CLOCK_IN && lastCheck == Action.CLOCK_IN) {
                println("Error: Already clocked in")
                return
            }
            if (normalizedAction == Action.CLOCK_OUT && (lastCheck == null || lastCheck == Action.CLOCK_OUT)) {
                println("Error: Must clock in before clocking out")
                return
            }
            if (normalizedAction == Action.TRAV_IN && lastTravel == Action.TRAV_IN) {
                println("Error: Travel already in progress")
                return
            }
            if (normalizedAction == Action.TRAV_OUT && (lastTravel == null || lastTravel == Action.TRAV_OUT)) {
                println("Error: No active travel to end")
                return
            }

            if (normalizedAction == Action.ONCL || normalizedAction == Action.ILL || normalizedAction == Action.VAC) {
                val todayStart = startOfTodayMillis()
                val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
                val todayEntries = dbHelper.getEntriesInRangeBlocking(todayStart, todayEnd)
                if (todayEntries.any { it.button_id == normalizedAction }) {
                    println("Error: $normalizedAction already used today")
                    return
                }
            }
            dbHelper.insertEntryBlocking(normalizedAction, System.currentTimeMillis())
            println("Inserted: $normalizedAction")
            return
        }
    }

    if (args.isNotEmpty() && Action.normalize(args[0]) == "export") {
        val start = startOfMonthMillis()
        val end = endOfMonthMillis()
        val entries = dbHelper.getEntriesInRangeBlocking(start, end)
        val formatStr = settings.getString("export_format", ExportFormat.JSON.name)
        val format = try { ExportFormat.valueOf(formatStr) } catch (_: IllegalArgumentException) { ExportFormat.JSON }
        val content = buildExport(entries, format)
        val startDate = formatDateYYYYMMDD(start)
        val endDate = formatDateYYYYMMDD(end)
        val fileName = "mytimetagging_${startDate}_${endDate}.${exportFileExtension(format)}"
        val folderPath = settings.getString("export_folder", "")
        val path = saveFileToExportFolder(fileName, content, folderPath)
        if (path != null) {
            println("Exported to: $path")
        } else {
            println("Error: export failed")
        }
        return
    }

    val deps = AppDependencies(dbHelper, settings)
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "MyTimeTagging",
            icon = painterResource(Res.drawable.app_icon)
        ) {
            App(deps)
        }
    }
}
