package de.wobilix.mytimetagging

import android.content.Intent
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

        DatabaseSingleton.doInit(DriverFactory(applicationContext), Settings(applicationContext))
        val deps = DatabaseSingleton.instance
        val dbHelper = deps.databaseHelper
        val settings = deps.settings

        handleIntent(intent)

        setContent {
            App(deps)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val rawAction = intent?.getStringExtra("action")
        val baseAction = rawAction?.let { Action.normalize(it) } ?: rawAction
        val deps = DatabaseSingleton.instance
        val dbHelper = deps.databaseHelper
        val settings = deps.settings

        if (baseAction != null && baseAction in Action.all) {
            runBlocking(Dispatchers.IO) {
                dbHelper.smartInsertBlocking(baseAction, System.currentTimeMillis())
                runOnUiThread { 
                    Toast.makeText(this@MainActivity, "Erfolgreich gestempelt: $baseAction", Toast.LENGTH_SHORT).show() 
                }
            }
            // We don't finish() here anymore to allow the UI to stay open and show the result
            // If the user wants a background-only shortcut, they should use a Service/Receiver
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
            }
        }
    }
}
