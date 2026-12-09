package dev.tomislavmiksik.peak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.health.connect.client.PermissionController
import dagger.hilt.android.AndroidEntryPoint
import dev.tomislavmiksik.peak.ui.platform.rootnav.RootNavScreen
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var pendingPermissionCallback: ((Set<String>) -> Unit)? = null

    private val permissionsLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        pendingPermissionCallback?.invoke(granted)
        pendingPermissionCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        setContent {
            PeakTheme {
                // Exposes Modifier.testTag values as resource IDs, so Maestro flows can select by them.
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true }
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            // Marks the system bars as handled, so screens that pad for
                            // WindowInsets.safeDrawing only add what's left (the keyboard).
                            .consumeWindowInsets(innerPadding),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        RootNavScreen(
                            onLaunchPermissionRequest = { permissions, onResult ->
                                pendingPermissionCallback = onResult
                                permissionsLauncher.launch(permissions)
                            }
                        )
                    }
                }
            }
        }
    }
}
