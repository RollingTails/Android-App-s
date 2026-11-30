package com.example.anytypewidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.anytypewidget.widget.AnytypeWidgetProvider

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(AnytypeWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)

        fun field(hint: String, key: String, default: String = ""): EditText = EditText(this).apply {
            this.hint = hint
            setText(prefs.getString(key, default))
            setSingleLine(true)
        }

        val baseUrlField = field(
            "Base-URL (z. B. http://10.0.2.2:31009 oder LAN-IP:31009)",
            AnytypeWidgetProvider.KEY_BASE_URL,
            AnytypeWidgetProvider.DEFAULT_BASE_URL
        )
        val apiKeyField = field("API-Key (Bearer-Token)", AnytypeWidgetProvider.KEY_API_KEY)
        val spaceField = field("Space-ID", AnytypeWidgetProvider.KEY_SPACE_ID)
        val collectionField = field("Collection-ID", AnytypeWidgetProvider.KEY_COLLECTION_ID)

        val saveButton = Button(this).apply {
            text = "Speichern & Widget aktualisieren"
            setOnClickListener {
                prefs.edit()
                    .putString(AnytypeWidgetProvider.KEY_BASE_URL, baseUrlField.text.toString().trim())
                    .putString(AnytypeWidgetProvider.KEY_API_KEY, apiKeyField.text.toString().trim())
                    .putString(AnytypeWidgetProvider.KEY_SPACE_ID, spaceField.text.toString().trim())
                    .putString(AnytypeWidgetProvider.KEY_COLLECTION_ID, collectionField.text.toString().trim())
                    .apply()
                Toast.makeText(this@MainActivity, "Konfiguration gespeichert", Toast.LENGTH_SHORT).show()
                refreshAllWidgets()
            }
        }

        val title = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 20f
            setPadding(0, 0, 0, 24)
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
            addView(title, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            listOf(baseUrlField, apiKeyField, spaceField, collectionField).forEach { input ->
                addView(input, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = 24 })
            }
            addView(saveButton, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        setContentView(layout)
    }

    private fun refreshAllWidgets() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val ids = appWidgetManager.getAppWidgetIds(ComponentName(this, AnytypeWidgetProvider::class.java))
        val intent = Intent(this, AnytypeWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        sendBroadcast(intent)
    }
}
