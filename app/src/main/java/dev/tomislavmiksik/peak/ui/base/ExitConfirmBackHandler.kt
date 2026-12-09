package dev.tomislavmiksik.peak.ui.base

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.tomislavmiksik.peak.R

/**
 * On the app's first screen, Back doesn't leave at once: the first Back shows "Press back again
 * to exit", and a second one within [EXIT_WINDOW_MS] closes the app (decided by Tomislav,
 * 2026-12-09). While [enabled], Android's predictive back animation to the home screen is off
 * for this screen, because the app handles Back itself.
 */
@Composable
fun ExitConfirmBackHandler(enabled: Boolean) {
    val context = LocalContext.current
    var firstBackAt by remember { mutableLongStateOf(0L) }
    BackHandler(enabled = enabled) {
        val now = SystemClock.uptimeMillis()
        if (firstBackAt != 0L && now - firstBackAt <= EXIT_WINDOW_MS) {
            context.findActivity()?.finish()
        } else {
            firstBackAt = now
            Toast.makeText(context, R.string.common_press_back_again_to_exit, Toast.LENGTH_SHORT).show()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val EXIT_WINDOW_MS = 2_000L
