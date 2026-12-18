package dev.tomislavmiksik.peak.core.language

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `no stored language follows the phone`() {
        assertEquals(AppLanguage.System, AppLanguage.fromTags(""))
    }

    @Test
    fun `stored tags map to Peak's languages, with or without a region`() {
        assertEquals(AppLanguage.Croatian, AppLanguage.fromTags("hr"))
        assertEquals(AppLanguage.Croatian, AppLanguage.fromTags("hr-HR"))
        assertEquals(AppLanguage.English, AppLanguage.fromTags("en-GB,hr"))
    }

    @Test
    fun `a stored language Peak doesn't have counts as System default`() {
        assertEquals(AppLanguage.System, AppLanguage.fromTags("de-DE"))
    }

    @Test
    fun `System default resolves to the first phone language Peak has`() {
        assertEquals(AppLanguage.Croatian, AppLanguage.resolveSystem(listOf("hr-HR", "en-US")))
        assertEquals(AppLanguage.Croatian, AppLanguage.resolveSystem(listOf("de-DE", "hr-HR")))
        assertEquals(AppLanguage.English, AppLanguage.resolveSystem(listOf("en-US", "hr-HR")))
    }

    @Test
    fun `System default resolves to English for any other phone language`() {
        assertEquals(AppLanguage.English, AppLanguage.resolveSystem(listOf("de-DE", "fr-FR")))
        assertEquals(AppLanguage.English, AppLanguage.resolveSystem(emptyList()))
    }

    @Test
    fun `each language's tag is what Android stores`() {
        assertEquals(null, AppLanguage.System.tag)
        assertEquals("en", AppLanguage.English.tag)
        assertEquals("hr", AppLanguage.Croatian.tag)
    }
}
