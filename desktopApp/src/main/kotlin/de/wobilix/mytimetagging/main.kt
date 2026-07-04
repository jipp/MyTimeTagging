package de.wobilix.mytimetagging

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main(args: Array<String>) {
    val dbHelper = DatabaseHelper(DriverFactory())
    val settings = Settings()

    // Parse --from and --to args (format: yyyy-MM-dd)
    var fromMillis: Long? = null
    var toMillis: Long? = null
    val filteredArgs = mutableListOf<String>()

    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--from" -> {
                if (i + 1 < args.size) {
                    fromMillis = parseDateToMillis(args[i + 1])
                    if (fromMillis == null) {
                        println("Error: invalid date format for --from: ${args[i + 1]} (expected yyyy-MM-dd)")
                        return
                    }
                    i += 2
                } else {
                    println("Error: --from requires a date value (yyyy-MM-dd)")
                    return
                }
            }
            "--to" -> {
                if (i + 1 < args.size) {
                    toMillis = parseDateToMillis(args[i + 1])
                    if (toMillis == null) {
                        println("Error: invalid date format for --to: ${args[i + 1]} (expected yyyy-MM-dd)")
                        return
                    }
                    i += 2
                } else {
                    println("Error: --to requires a date value (yyyy-MM-dd)")
                    return
                }
            }
            else -> {
                filteredArgs.add(args[i])
                i++
            }
        }
    }

    // Apply date overrides to settings if provided
    if (fromMillis != null) settings.putLong("start_date_millis", fromMillis)
    if (toMillis != null) settings.putLong("end_date_millis", toMillis)

    if (filteredArgs.isNotEmpty()) {
        val actionInput = filteredArgs[0].lowercase()
        val normalizedAction = when (actionInput) {
            "oncl" -> Action.ONCL
            "ill" -> Action.ILL
            "vac", "vacation" -> Action.VAC
            "check-in" -> Action.CHECK_IN
            "check-out" -> Action.CHECK_OUT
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

    if (filteredArgs.isNotEmpty() && filteredArgs[0] == "export") {
        val start = fromMillis ?: startOfMonthMillis()
        val end = toMillis ?: endOfMonthMillis()
        val entries = dbHelper.getEntriesInRangeBlocking(start, end)
        val json = buildJsonExport(entries)
        val startDate = formatDateYYYYMMDD(start)
        val endDate = formatDateYYYYMMDD(end)
        val fileName = "mytimetagging_${startDate}_${endDate}.json"
        val folderPath = settings.getString("export_folder", "")
        val path = saveFileToExportFolder(fileName, json, folderPath)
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
        ) {
            App(deps)
        }
    }
}
