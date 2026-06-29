package de.wobilix.mytimetagging

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private val validActions = setOf("check-in", "check-out", "oncl")
    private var pendingContent: String? = null
    private var pendingCallback: ((String?) -> Unit)? = null

    private val createDocLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null && pendingContent != null) {
            contentResolver.openOutputStream(uri)?.use { it.write(pendingContent!!.toByteArray()) }
            pendingCallback?.invoke(uri.toString())
        } else {
            pendingCallback?.invoke(null)
        }
        pendingContent = null
        pendingCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appContext = applicationContext

        fileSaverLauncher = { fileName, content, callback ->
            pendingContent = content
            pendingCallback = callback
            createDocLauncher.launch(fileName)
        }

        val dbHelper = DatabaseHelper(DriverFactory(applicationContext))

        val action = intent.getStringExtra("action")
        if (action in validActions) {
            if (action == "oncl" && dbHelper.hasOnclToday(startOfTodayMillis())) {
                Toast.makeText(this, "Bereitschaft heute bereits erfasst", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            dbHelper.insertEntry(action!!, System.currentTimeMillis())
            Toast.makeText(this, "Erfolgreich gestempelt: $action", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContent {
            App(dbHelper)
        }
    }
}
