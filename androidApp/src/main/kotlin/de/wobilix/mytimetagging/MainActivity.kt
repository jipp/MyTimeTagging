package de.wobilix.mytimetagging

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appContext = applicationContext
        initFilePicker(this)

        val dbHelper = DatabaseHelper(DriverFactory(applicationContext))
        val settings = Settings(applicationContext)

        val rawAction = intent.getStringExtra("action")
        val baseAction = rawAction?.let { Action.normalize(it) } ?: rawAction

        if (baseAction != null && baseAction in Action.all) {
            runBlocking(Dispatchers.IO) {
                val action = dbHelper.resolveToggleBlocking(baseAction)
                val lastCheck = dbHelper.getLastClockActionBlocking()?.button_id
                val lastTravel = dbHelper.getLastTravelActionBlocking()?.button_id

                if (action == Action.CLOCK_IN && lastCheck == Action.CLOCK_IN) {
                    runOnUiThread { Toast.makeText(this@MainActivity, "Bereits eingestempelt", Toast.LENGTH_SHORT).show() }
                    finish()
                    return@runBlocking
                }
                if (action == Action.CLOCK_OUT && (lastCheck == null || lastCheck == Action.CLOCK_OUT)) {
                    runOnUiThread { Toast.makeText(this@MainActivity, "Zuerst Einstempeln erforderlich", Toast.LENGTH_SHORT).show() }
                    finish()
                    return@runBlocking
                }
                if (action == Action.TRAV_IN && lastTravel == Action.TRAV_IN) {
                    runOnUiThread { Toast.makeText(this@MainActivity, "Reise bereits aktiv", Toast.LENGTH_SHORT).show() }
                    finish()
                    return@runBlocking
                }
                if (action == Action.TRAV_OUT && (lastTravel == null || lastTravel == Action.TRAV_OUT)) {
                    runOnUiThread { Toast.makeText(this@MainActivity, "Keine aktive Reise zum Beenden", Toast.LENGTH_SHORT).show() }
                    finish()
                    return@runBlocking
                }

                if (action == Action.ONCL || action == Action.ILL || action == Action.VAC) {
                    val todayStart = startOfTodayMillis()
                    val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
                    if (dbHelper.countTodayByActionBlocking(todayStart, todayEnd, action) > 0) {
                        runOnUiThread { Toast.makeText(this@MainActivity, "$action bereits heute gestempelt", Toast.LENGTH_SHORT).show() }
                        finish()
                        return@runBlocking
                    }
                }
                dbHelper.insertEntryBlocking(action, System.currentTimeMillis())
                runOnUiThread { Toast.makeText(this@MainActivity, "Erfolgreich gestempelt: $action", Toast.LENGTH_SHORT).show() }
                finish()
            }
            return
        }

        if (baseAction == "export") {
            runBlocking(Dispatchers.IO) {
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
                runOnUiThread {
                    if (path != null) {
                        Toast.makeText(this@MainActivity, "Exportiert: $path", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MainActivity, "Export fehlgeschlagen", Toast.LENGTH_SHORT).show()
                    }
                }
                finish()
            }
            return
        }

        val deps = AppDependencies(dbHelper, settings)
        setContent {
            App(deps)
        }
    }
}
