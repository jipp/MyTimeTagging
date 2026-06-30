package de.wobilix.mytimetagging

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main(args: Array<String>) {
    val dbHelper = DatabaseHelper(DriverFactory())
    val settings = Settings()

    if (args.isNotEmpty() && args[0] in Action.all) {
        if (args[0] == Action.ONCL) {
            val start = settings.getLong("start_date_millis", startOfTodayMillis())
            val end = settings.getLong("end_date_millis", currentTimeMillis() + 86400000)
            if (dbHelper.hasOnclInRangeBlocking(start, end)) {
                println("Error: oncl already used in date range")
                return
            }
        }
        dbHelper.insertEntryBlocking(args[0], System.currentTimeMillis())
        println("Inserted: ${args[0]}")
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
