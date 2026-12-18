package dev.tomislavmiksik.peak.ui.base

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * A screen header's date with the weekday, as Peak's language writes it: "Tuesday, December 1"
 * in English, "utorak, 1. prosinca" in Croatian (TOM-138). The order and punctuation come from
 * the language, so it isn't a fixed pattern.
 */
@Composable
fun headerDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = DateFormat.getBestDateTimePattern(locale, HEADER_DATE_SKELETON)
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

private const val HEADER_DATE_SKELETON = "EEEEMMMMd"
