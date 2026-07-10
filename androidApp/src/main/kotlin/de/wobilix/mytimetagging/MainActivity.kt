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

        val rawAction = intent.getStringExtra("action")
        val action = rawAction?.let { Action.normalize(it) } ?: rawAction

        if (action != null && action in Action.all) {
            val allEntries = dbHelper.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
            val lastCheck = allEntries.firstOrNull { it.button_id == Action.CLOCK_IN || it.button_id == Action.CLOCK_OUT }?.button_id
            val lastTravel = allEntries.firstOrNull { it.button_id == Action.TRAV_IN || it.button_id == Action.TRAV_OUT }?.button_id

            if (action == Action.CLOCK_IN && lastCheck == Action.CLOCK_IN) {
                Toast.makeText(this, "Bereits eingestempelt", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            if (action == Action.CLOCK_OUT && (lastCheck == null || lastCheck == Action.CLOCK_OUT)) {
                Toast.makeText(this, "Zuerst Einstempeln erforderlich", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            if (action == Action.TRAV_IN && lastTravel == Action.TRAV_IN) {
                Toast.makeText(this, "Reise bereits aktiv", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            if (action == Action.TRAV_OUT && (lastTravel == null || lastTravel == Action.TRAV_OUT)) {
                Toast.makeText(this, "Keine aktive Reise zum Beenden", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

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
