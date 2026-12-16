package dev.tomislavmiksik.peak.ui.base

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.intl.Locale
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * The time as the phone shows its clock: 24-hour or 12-hour from the phone's setting, not
 * only from the language, so it matches the time picker.
 */
@Composable
fun clockTime(time: LocalTime): String {
    val context = LocalContext.current
    val locale = Locale.current.platformLocale
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    return time.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
}
