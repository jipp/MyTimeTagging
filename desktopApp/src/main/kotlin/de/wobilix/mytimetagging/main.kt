package de.wobilix.mytimetagging

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main(args: Array<String>) {
    val dbHelper = DatabaseHelper(DriverFactory())
    val validActions = setOf("check-in", "check-out", "oncl")

    if (args.isNotEmpty() && args[0] in validActions) {
        if (args[0] == "oncl" && dbHelper.hasOnclToday(startOfTodayMillis())) {
            println("Error: oncl already used today")
            return
        }
        dbHelper.insertEntry(args[0], System.currentTimeMillis())
        println("Inserted: ${args[0]}")
        return
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "MyTimeTagging",
        ) {
            App(dbHelper)
        }
    }
}
