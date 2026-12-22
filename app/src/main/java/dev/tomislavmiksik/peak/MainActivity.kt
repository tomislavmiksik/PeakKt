package dev.tomislavmiksik.peak

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.health.connect.client.PermissionController
import dagger.hilt.android.AndroidEntryPoint
import dev.tomislavmiksik.peak.ui.base.clearFocusOnTap
import dev.tomislavmiksik.peak.ui.platform.rootnav.RootNavScreen
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

// AppCompatActivity, not ComponentActivity: AppCompat applies the language chosen in Peak
// (AppCompatDelegate.setApplicationLocales) on Android 11 and 12 too (TOM-138).
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private var pendingPermissionCallback: ((Set<String>) -> Unit)? = null

    private val permissionsLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        pendingPermissionCallback?.invoke(granted)
        pendingPermissionCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The default styles follow the system's light or dark setting, as PeakTheme does: dark
        // icons on the light theme, light icons on the dark one.
        enableEdgeToEdge()
        setContent {
            PeakTheme {
                // Exposes Modifier.testTag values as resource IDs, so Maestro flows can select by them.
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true },
                    // Top and sides only: the bottom bar draws its colour behind the system
                    // navigation bar and pads itself, and onboarding pads for safeDrawing.
                    contentWindowInsets = WindowInsets.systemBars
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            // Marks the status bar as handled, so screens that pad for
                            // WindowInsets.safeDrawing only add what's left (the navigation bar
                            // and the keyboard).
                            .consumeWindowInsets(innerPadding)
                            // Tapping outside a field clears its focus, on every screen (change 0024).
                            .clearFocusOnTap(),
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
