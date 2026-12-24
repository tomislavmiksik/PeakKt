package dev.tomislavmiksik.peak.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The data tints stay readable: text on a tile meets WCAG AA in light and dark (TOM-104). */
class DataColorsTest {

    private val themes = mapOf("light" to extendedLight, "dark" to extendedDark)

    private fun DataColors.families() = mapOf(
        "weight" to weight,
        "bodyFat" to bodyFat,
        "measurements" to measurements,
        "goal" to goal,
        "activity" to activity,
        "sleep" to sleep,
        "heart" to heart,
        "protein" to protein,
        "carbs" to carbs,
        "fat" to fat,
    )

    private fun contrast(a: Color, b: Color): Double {
        val l1 = a.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        return (maxOf(l1, l2) + LUMINANCE_OFFSET) / (minOf(l1, l2) + LUMINANCE_OFFSET)
    }

    private fun assertReadable(label: String, text: Color, background: Color) {
        val ratio = contrast(text, background)
        assertTrue("$label: contrast %.2f is under %.1f".format(ratio, AA_TEXT), ratio >= AA_TEXT)
    }

    @Test
    fun `onContainer is readable on container in both themes`() {
        themes.forEach { (theme, scheme) ->
            scheme.data.families().forEach { (name, family) ->
                assertReadable("$theme $name container", family.onContainer, family.container)
            }
        }
    }

    @Test
    fun `onSoft is readable on soft in both themes`() {
        themes.forEach { (theme, scheme) ->
            scheme.data.families().forEach { (name, family) ->
                assertReadable("$theme $name soft", family.onSoft, family.soft)
            }
        }
    }

    @Test
    fun `light theme tiles use the container colours`() {
        extendedLight.data.families().forEach { (name, family) ->
            assertEquals("$name soft", family.container, family.soft)
            assertEquals("$name onSoft", family.onContainer, family.onSoft)
        }
    }

    @Test
    fun `dark theme tiles are a faint tint, darker than the container`() {
        val tinted = listOf("weight", "bodyFat", "measurements", "goal", "protein", "carbs", "fat")
        val families = extendedDark.data.families()
        tinted.forEach { name ->
            val family = families.getValue(name)
            assertTrue(
                "$name soft should be darker than its container",
                family.soft.luminance() < family.container.luminance(),
            )
        }
    }

    /** The heart rate bars (TOM-168): muted, but still told apart from the card (WCAG 1.4.11). */
    @Test
    fun `dark heart bars are softer than the line colour and stand out from the card`() {
        val heart = extendedDark.data.heart
        assertTrue(heart.bar.luminance() < heart.color.luminance() * 0.7)
        assertTrue(contrast(heart.bar, surfaceContainerLowestDark) >= 3.0)
        assertEquals(extendedLight.data.heart.color, extendedLight.data.heart.bar)
        assertEquals(extendedDark.data.activity.color, extendedDark.data.activity.bar)
    }

    @Test
    fun `the soft error tint is readable in both themes`() {
        themes.forEach { (theme, scheme) ->
            assertReadable("$theme errorSoft", scheme.onErrorSoft, scheme.errorSoft)
        }
    }

    @Test
    fun `the soft error tint is faint in dark theme and the error container in light`() {
        assertEquals(errorSoftDark, extendedDark.errorSoft)
        assertEquals(errorDark, extendedDark.onErrorSoft)
        assertTrue(
            "errorSoft should be darker than errorContainer",
            extendedDark.errorSoft.luminance() < errorContainerDark.luminance(),
        )
        assertEquals(errorContainerLight, extendedLight.errorSoft)
        assertEquals(onErrorContainerLight, extendedLight.onErrorSoft)
    }

    private companion object {
        const val AA_TEXT = 4.5
        const val LUMINANCE_OFFSET = 0.05
    }
}
