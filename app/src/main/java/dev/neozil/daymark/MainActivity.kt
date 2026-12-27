package dev.neozil.daymark

import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import dev.neozil.daymark.ui.DaymarkRoot

class MainActivity : ComponentActivity() {
    private val appIsForeground = mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        appIsForeground.value = true
    }

    override fun onPause() {
        appIsForeground.value = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep the gesture-navigation region fully transparent. Without this,
        // Android may draw a full-width contrast scrim behind the floating
        // Compose navigation pill, making it look like a square navigation bar.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // No system divider/scrim should form a rectangular panel around the
            // Compose capsule, in either gesture or three-button navigation mode.
            window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
        }
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        setContent {
            DaymarkRoot(isForeground = appIsForeground.value)
        }
    }
}
