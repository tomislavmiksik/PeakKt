package dev.tomislavmiksik.peak.ui.base

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient

/**
 * Opens Health Connect's page in Google Play (to install or update it), or in the browser
 * on a phone without the Play Store. The `url` parameter is Health Connect's own onboarding
 * link, so the Play Store returns the person to it after installing.
 */
fun Context.openHealthConnectInstall() {
    val uri = Uri.parse(
        "market://details?id=$HEALTH_CONNECT_PACKAGE&url=healthconnect%3A%2F%2Fonboarding",
    )
    try {
        startActivity(
            Intent(Intent.ACTION_VIEW, uri)
                .setPackage(PLAY_STORE_PACKAGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        startActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Opens Health Connect's settings (where Peak's permissions are), or its store page without it. */
fun Context.openHealthConnectSettings() {
    try {
        startActivity(
            Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        openHealthConnectInstall()
    }
}

private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
private const val PLAY_STORE_PACKAGE = "com.android.vending"
