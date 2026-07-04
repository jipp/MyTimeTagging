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

        // Parse optional from/to date extras (format: yyyy-MM-dd)
        val fromDate = intent.getStringExtra("from")
        val toDate = intent.getStringExtra("to")
        if (fromDate != null) {
            parseDateToMillis(fromDate)?.let { settings.putLong("start_date_millis", it) }
        }
        if (toDate != null) {
            parseDateToMillis(toDate)?.let { settings.putLong("end_date_millis", it) }
        }

        val rawAction = intent.getStringExtra("action")?.lowercase()
        val action = when (rawAction) {
            "oncl" -> Action.ONCL
            "ill" -> Action.ILL
            "vac", "vacation" -> Action.VAC
            "check-in" -> Action.CHECK_IN
            "check-out" -> Action.CHECK_OUT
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
            val fromParsed = fromDate?.let { parseDateToMillis(it) }
            val toParsed = toDate?.let { parseDateToMillis(it) }
            val start = fromParsed ?: startOfMonthMillis()
            val end = toParsed ?: endOfMonthMillis()
            val entries = dbHelper.getEntriesInRangeBlocking(start, end)
            val json = buildJsonExport(entries)
            val startDate = formatDateYYYYMMDD(start)
            val endDate = formatDateYYYYMMDD(end)
            val fileName = "mytimetagging_${startDate}_${endDate}.json"
            val folderPath = settings.getString("export_folder", "")
            val path = saveFileToExportFolder(fileName, json, folderPath)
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
