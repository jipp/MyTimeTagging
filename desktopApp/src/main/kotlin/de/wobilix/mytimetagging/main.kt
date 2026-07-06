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
        val actionInput = args[0].lowercase()
        val normalizedAction = when (actionInput) {
            "oncl" -> Action.ONCL
            "ill" -> Action.ILL
            "vac", "vacation" -> Action.VAC
            "clock-in", "check-in" -> Action.CLOCK_IN
            "clock-out", "check-out" -> Action.CLOCK_OUT
            else -> null
        }

        if (normalizedAction != null) {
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

    if (args.isNotEmpty() && args[0] == "export") {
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
