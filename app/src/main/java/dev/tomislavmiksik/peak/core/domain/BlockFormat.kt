package dev.tomislavmiksik.peak.core.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Blocks as people read them: halves as "½" ("1½", "½"), whole numbers plain, and anything else
 * (from foods, or after a block size changed) with one decimal ("1.6"). Rounded to one decimal
 * first, so 1.98 reads "2".
 */
object BlockFormat {

    private const val HALF = "½"
    private const val TENTHS = 10.0

    fun format(blocks: Double, locale: Locale = Locale.getDefault()): String {
        val tenths = (abs(blocks) * TENTHS).roundToInt()
        val sign = if (blocks < 0 && tenths != 0) "-" else ""
        val whole = tenths / TENTHS.toInt()
        val rest = tenths % TENTHS.toInt()
        val text = when (rest) {
            0 -> whole.toString()
            HALF_TENTHS -> if (whole == 0) HALF else "$whole$HALF"
            else -> DecimalFormat("0.0", DecimalFormatSymbols.getInstance(locale)).format(tenths / TENTHS)
        }
        return sign + text
    }

    private const val HALF_TENTHS = 5
}
