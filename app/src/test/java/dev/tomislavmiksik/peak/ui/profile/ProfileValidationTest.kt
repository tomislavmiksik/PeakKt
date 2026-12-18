package dev.tomislavmiksik.peak.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Edit profile sheet's ranges (TOM-133). */
class ProfileValidationTest {

    @Test
    fun `a height in cm is valid from 100 to 250`() {
        assertEquals(FieldState.Valid to 168.0, ProfileValidation.heightCm("168"))
        assertEquals(FieldState.Valid to 100.0, ProfileValidation.heightCm("100"))
        assertEquals(FieldState.Valid to 250.0, ProfileValidation.heightCm("250"))
        assertEquals(FieldState.Invalid to null, ProfileValidation.heightCm("251"))
        assertEquals(FieldState.Invalid to null, ProfileValidation.heightCm("99"))
    }

    @Test
    fun `a height still being typed shows no message, one that can't become valid does`() {
        assertEquals(FieldState.Incomplete, ProfileValidation.heightCm("16").first)
        assertEquals(FieldState.Incomplete, ProfileValidation.heightCm("1").first)
        assertEquals(FieldState.Invalid, ProfileValidation.heightCm("30").first)
        assertEquals(FieldState.Invalid, ProfileValidation.heightCm("3").first)
        assertEquals(FieldState.Empty, ProfileValidation.heightCm("").first)
    }

    @Test
    fun `feet and inches become centimetres, unrounded`() {
        val (state, error, cm) = ProfileValidation.heightFeetInches("5", "6")
        assertEquals(FieldState.Valid, state)
        assertNull(error)
        assertEquals(167.64, cm!!, 1e-9)
        // Empty inches count as 0 once feet are typed.
        assertEquals(152.4, ProfileValidation.heightFeetInches("5", "").third!!, 1e-9)
    }

    @Test
    fun `inches accept 0 to 11`() {
        assertEquals(FieldState.Valid, ProfileValidation.heightFeetInches("5", "11").first)
        assertEquals(
            Triple(FieldState.Invalid, HeightError.Inches, null),
            ProfileValidation.heightFeetInches("5", "12"),
        )
    }

    @Test
    fun `feet and inches must still be 100 to 250 cm`() {
        assertEquals(FieldState.Valid, ProfileValidation.heightFeetInches("3", "4").first)
        assertEquals(HeightError.FeetInchesRange, ProfileValidation.heightFeetInches("3", "3").second)
        assertEquals(FieldState.Valid, ProfileValidation.heightFeetInches("8", "2").first)
        assertEquals(HeightError.FeetInchesRange, ProfileValidation.heightFeetInches("8", "3").second)
        assertEquals(HeightError.FeetInchesRange, ProfileValidation.heightFeetInches("9", "").second)
        assertEquals(FieldState.Empty, ProfileValidation.heightFeetInches("", "").first)
        assertEquals(FieldState.Incomplete, ProfileValidation.heightFeetInches("", "6").first)
    }

    @Test
    fun `birth years are those for ages 13 to 100`() {
        val years = ProfileValidation.birthYears(2026)
        assertEquals(1926..2013, years)
        assertEquals(FieldState.Valid, ProfileValidation.check("1990", years))
        assertEquals(FieldState.Incomplete, ProfileValidation.check("199", years))
        assertEquals(FieldState.Invalid, ProfileValidation.check("1900", years))
        assertEquals(FieldState.Invalid, ProfileValidation.check("2025", years))
        assertEquals(FieldState.Invalid, ProfileValidation.check("190", years))
    }
}
