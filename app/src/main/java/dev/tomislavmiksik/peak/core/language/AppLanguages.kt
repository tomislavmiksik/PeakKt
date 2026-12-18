package dev.tomislavmiksik.peak.core.language

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat
import androidx.core.os.LocaleListCompat

/**
 * Reads and sets Peak's language through Android's per-app languages (TOM-138). On Android 13
 * and up the system keeps the choice, and it is the same setting as Settings > Apps > Peak >
 * Language; on 11 and 12 AppCompat keeps it (autoStoreLocales in the manifest).
 */
object AppLanguages {

    /** Peak's current choice. */
    fun current(): AppLanguage = AppLanguage.fromTags(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    /**
     * Switches Peak to [language]. The open activity is recreated in the new language; the
     * back stack is kept.
     */
    fun set(language: AppLanguage) {
        val locales = language.tag?.let { LocaleListCompat.forLanguageTags(it) }
            ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }

    /** The language Peak shows when it follows the phone, from the phone's own languages. */
    fun systemLanguage(context: Context): AppLanguage {
        val phone = LocaleManagerCompat.getSystemLocales(context)
        return AppLanguage.resolveSystem((0 until phone.size()).mapNotNull { phone[it]?.toLanguageTag() })
    }
}
