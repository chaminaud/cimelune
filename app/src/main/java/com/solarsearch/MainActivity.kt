package com.solarsearch

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.mutableIntStateOf
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.solarsearch.data.LunarAlerts
import com.solarsearch.ui.AppRoot
import com.solarsearch.ui.AppViewModel
import com.solarsearch.ui.theme.SolarSearchTheme
import org.osmdroid.config.Configuration

class MainActivity : AppCompatActivity() {

    private val viewModel: AppViewModel by viewModels()

    /** Incrémenté quand une notification demande l'onglet des lunes. */
    private val openCalendar = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().apply {
            load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = packageName
            // Cache des tuiles 2D dans le stockage privé de l'application : Android ne le vide pas,
            // les cartes des lieux favoris restent donc disponibles hors ligne.
            osmdroidBasePath = java.io.File(filesDir, "osmdroid")
            osmdroidTileCache = java.io.File(filesDir, "osmdroid/tiles")
        }
        handle(intent)
        enableEdgeToEdge()
        setContent {
            SolarSearchTheme {
                AppRoot(viewModel, openCalendar.intValue)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.getBooleanExtra(LunarAlerts.EXTRA_OPEN_CALENDAR, false) == true) openCalendar.intValue++
    }
}
