package de.wobilix.mytimetagging

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appContext = applicationContext
        initFilePicker(this)

        handleIntent(intent)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val rawAction = intent?.getStringExtra("action")
        val baseAction = rawAction?.let { Action.normalize(it) } ?: rawAction
        
        val koin = GlobalContext.get()
        val dbHelper = koin.get<DatabaseHelper>()
        val settings = koin.get<Settings>()

        if (baseAction != null && baseAction in Action.all) {
            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    dbHelper.smartInsertBlocking(baseAction, System.currentTimeMillis())
                }
                val message = IntentFeedbackStrings.stampSuccess(baseAction)
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
            }
            // We don't finish() here anymore to allow the UI to stay open and show the result
            // If the user wants a background-only shortcut, they should use a Service/Receiver
        }

        if (baseAction == "export") {
            lifecycleScope.launch {
                val path = withContext(Dispatchers.IO) {
                    val start = startOfMonthMillis()
                    val end = endOfMonthMillis()
                    val entries = dbHelper.getEntriesInRangeBlocking(start, end)
                    exportEntriesToFolder(
                        entries = entries,
                        formatStr = settings.getString("export_format", ExportFormat.JSON.name),
                        folderPath = settings.getString("export_folder", ""),
                    )
                }
                val message = if (path != null) {
                    IntentFeedbackStrings.exportSuccess(path)
                } else {
                    IntentFeedbackStrings.exportFailed()
                }
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
