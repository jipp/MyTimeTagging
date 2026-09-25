package de.wobilix.mytimetagging

import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import de.wobilix.mytimetagging.di.initKoin
import mytimetagging.shared.generated.resources.Res
import mytimetagging.shared.generated.resources.app_icon
import org.jetbrains.compose.resources.painterResource
import org.koin.dsl.module

fun main(args: Array<String>) {
    val koinApp = initKoin {
        modules(module {
            single { DriverFactory() }
            single { Settings() }
        })
    }
    val koin = koinApp.koin

    val dbHelper = koin.get<DatabaseHelper>()
    val settings = koin.get<Settings>()

    if (args.isNotEmpty()) {
        val baseAction = Action.normalize(args[0])

        if (baseAction != null && baseAction != "export") {
            dbHelper.smartInsertBlocking(baseAction, System.currentTimeMillis())
            println("Inserted: $baseAction")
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

    application {
        var isWindowOpen by remember { mutableStateOf(true) }
        val lastAction by dbHelper.observeLastClockAction().collectAsState(null)
        val isClockedIn = lastAction?.button_id == Action.CLOCK_IN

        Tray(
            icon = painterResource(Res.drawable.app_icon),
            tooltip = "MyTimeTagging",
            menu = {
                Item(
                    text = if (isClockedIn) "Clock Out" else "Clock In",
                    onClick = {
                        dbHelper.smartInsertBlocking(Action.CLOCK_TOGGLE, System.currentTimeMillis())
                    }
                )
                Item(
                    text = if (isWindowOpen) "Hide Window" else "Show Window",
                    onClick = { isWindowOpen = !isWindowOpen }
                )
                Separator()
                Item(
                    text = "Exit",
                    onClick = {
                        dbHelper.close()
                        exitApplication()
                    }
                )
            }
        )

        if (isWindowOpen) {
            Window(
                onCloseRequest = { isWindowOpen = false },
                title = "MyTimeTagging",
                icon = painterResource(Res.drawable.app_icon),
                state = rememberWindowState(width = 1280.dp, height = 800.dp),
            ) {
                App()
            }
        }
    }
}
