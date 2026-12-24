package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.domain.energy.Sex
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** About you's ranges and parsing (TOM-122). */
class AboutYouValidationTest {

    private val sample = AboutYouInputs(
        sex = Gender.MALE,
        age = "25",
        height = "186",
        weight = "94,1",
        activity = ActivityLevel.ON_FEET,
    )

    @Test
    fun `ranges include their ends`() {
        assertFalse(AboutYouValidation.isError(AboutYouField.Age, "16"))
        assertFalse(AboutYouValidation.isError(AboutYouField.Age, "100"))
        assertTrue(AboutYouValidation.isError(AboutYouField.Age, "15"))
        assertFalse(AboutYouValidation.isError(AboutYouField.Height, "120"))
        assertTrue(AboutYouValidation.isError(AboutYouField.Height, "230.5"))
        assertFalse(AboutYouValidation.isError(AboutYouField.Weight, "35"))
        assertTrue(AboutYouValidation.isError(AboutYouField.Weight, "940"))
        assertFalse(AboutYouValidation.isError(AboutYouField.BodyFat, "3"))
        assertTrue(AboutYouValidation.isError(AboutYouField.BodyFat, "61"))
    }

    @Test
    fun `an empty field isn't an error, but text that isn't a number is`() {
        assertFalse(AboutYouValidation.isError(AboutYouField.Weight, ""))
        assertTrue(AboutYouValidation.isError(AboutYouField.Weight, "abc"))
        assertTrue(AboutYouValidation.isError(AboutYouField.Age, "25.5"))
    }

    @Test
    fun `a comma works as the decimal mark`() {
        assertEquals(94.1, AboutYouValidation.weightKg("94,1")!!, 0.0)
        assertEquals(94.1, sample.profile!!.weightKg, 0.0)
    }

    @Test
    fun `the profile needs every answer, and body fat only when typed`() {
        assertNotNull(sample.profile)
        assertNull(sample.copy(sex = null).profile)
        assertNull(sample.copy(activity = null).profile)
        assertNull(sample.copy(height = "").profile)
        assertNull(sample.copy(bodyFat = "80").profile)
        assertEquals(21.8, sample.copy(bodyFat = "21.8").profile!!.bodyFatPercent!!, 0.0)
    }

    @Test
    fun `every sex, Other too, gives a profile`() {
        assertEquals(Sex.entries, Gender.entries.map { sample.copy(sex = it).profile?.sex })
    }

    @Test
    fun `stored numbers show without a trailing zero`() {
        assertEquals("186", 186.0.toFieldText())
        assertEquals("94.1", 94.1.toFieldText())
    }
}
