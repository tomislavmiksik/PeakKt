package dev.tomislavmiksik.peak.core.data.food.catalog

import java.text.Normalizer
import java.util.Locale

/**
 * Food names as search sees them (TOM-116): lower case, accents removed ("Pileća" → "pileca",
 * "đ" → "d"), anything that isn't a letter or digit as a space. The catalogue stores names this
 * way, and typed text is normalised the same way before it is matched.
 */
object FoodSearchText {

    private val COMBINING_MARKS = Regex("\\p{Mn}+")
    private val NOT_LETTER_OR_DIGIT = Regex("[^\\p{L}\\p{N}]+")

    fun normalize(text: String): String {
        val lower = text.lowercase(Locale.ROOT).replace('đ', 'd').replace('ø', 'o').replace('ß', 's')
        val decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD).replace(COMBINING_MARKS, "")
        return decomposed.replace(NOT_LETTER_OR_DIGIT, " ").trim()
    }

    /** Both names, for the full-text index. */
    fun index(name: String, nameHr: String?): String =
        listOfNotNull(normalize(name), nameHr?.let(::normalize)).joinToString(" ")

    /**
     * The FTS4 query for typed [text]: every word as a prefix, all required ("pile* prsa*"), or
     * null when nothing searchable was typed.
     */
    fun matchQuery(text: String): String? {
        val words = normalize(text).split(' ').filter { it.isNotBlank() }
        return if (words.isEmpty()) null else words.joinToString(" ") { "$it*" }
    }
}
