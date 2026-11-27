package pt.nesthub.tablet

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import pt.nesthub.tablet.ui.NestHubApp
import pt.nesthub.tablet.ui.theme.NestHubTheme
import pt.nesthub.tablet.ui.util.applyImmersiveFullscreen

class MainActivity : ComponentActivity() {
    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A Google Home precisa de registar o ecrã de autorização antes de a Activity arrancar.
        (application as NestHubApplication).container.googleHomeAdapter.registerActivity(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        enableEdgeToEdge()
        setContent {
            NestHubTheme {
                NestHubApp(application as NestHubApplication)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as NestHubApplication
        applyImmersiveFullscreen(true)
        app.container.mediaRepository.refreshActiveSession()
    }
}