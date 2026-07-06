package de.wobilix.mytimetagging

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appContext = applicationContext
        initFilePicker(this)

        val dbHelper = DatabaseHelper(DriverFactory(applicationContext))
        val settings = Settings(applicationContext)

        val rawAction = intent.getStringExtra("action")?.lowercase()
        val action = when (rawAction) {
            "oncl" -> Action.ONCL
            "ill" -> Action.ILL
            "vac", "vacation" -> Action.VAC
            "clock-in", "check-in" -> Action.CLOCK_IN
            "clock-out", "check-out" -> Action.CLOCK_OUT
            else -> rawAction
        }

        if (action != null && action in Action.all) {
            if (action == Action.ONCL || action == Action.ILL || action == Action.VAC) {
                val todayStart = startOfTodayMillis()
                val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
                val todayEntries = dbHelper.getEntriesInRangeBlocking(todayStart, todayEnd)
                if (todayEntries.any { it.button_id == action }) {
                    Toast.makeText(this, "$action bereits heute gestempelt", Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }
            }
            dbHelper.insertEntryBlocking(action, System.currentTimeMillis())
            Toast.makeText(this, "Erfolgreich gestempelt: $action", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (action == "export") {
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
                Toast.makeText(this, "Exportiert: $path", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Export fehlgeschlagen", Toast.LENGTH_SHORT).show()
            }
            finish()
            return
        }

        val deps = AppDependencies(dbHelper, settings)
        setContent {
            App(deps)
        }
    }
}
