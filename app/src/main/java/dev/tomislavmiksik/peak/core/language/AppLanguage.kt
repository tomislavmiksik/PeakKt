package dev.tomislavmiksik.peak.core.language

/**
 * The languages Peak can show (TOM-138). [System] follows the phone's language; [tag] is the
 * BCP 47 language Android stores as Peak's own language, null for [System].
 */
enum class AppLanguage(val tag: String?) {
    System(null),
    English("en"),
    Croatian("hr");

    companion object {

        /** The languages Peak has text for; any other phone language gets English. */
        private val translated = listOf(English, Croatian)

        /**
         * Peak's choice from the language tags Android stores for it ("" when it follows the
         * phone; "hr-HR" is Croatian). A language Peak doesn't have counts as [System].
         */
        fun fromTags(tags: String): AppLanguage {
            val first = tags.split(',').firstOrNull()?.trim().orEmpty()
            return translated.firstOrNull { it.tag == languageOf(first) } ?: System
        }

        /**
         * The language Peak shows while following a phone whose languages, in order, are
         * [phoneTags]: the first one Peak has, else English, as Android picks resources.
         */
        fun resolveSystem(phoneTags: List<String>): AppLanguage =
            phoneTags.firstNotNullOfOrNull { tag -> translated.firstOrNull { it.tag == languageOf(tag) } }
                ?: English

        private fun languageOf(tag: String): String = tag.substringBefore('-').substringBefore('_').lowercase()
    }
}
