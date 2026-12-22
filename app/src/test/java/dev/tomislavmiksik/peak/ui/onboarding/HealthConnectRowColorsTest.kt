package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.ui.theme.errorContainerDark
import dev.tomislavmiksik.peak.ui.theme.errorContainerLight
import dev.tomislavmiksik.peak.ui.theme.errorDark
import dev.tomislavmiksik.peak.ui.theme.errorLight
import dev.tomislavmiksik.peak.ui.theme.extendedDark
import dev.tomislavmiksik.peak.ui.theme.extendedLight
import dev.tomislavmiksik.peak.ui.theme.onErrorContainerDark
import dev.tomislavmiksik.peak.ui.theme.onErrorContainerLight
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test

/** Step 1's badges use their data colours, never the error colours (TOM-148). */
class HealthConnectRowColorsTest {

    private val themes = mapOf("light" to extendedLight, "dark" to extendedDark)

    @Test
    fun `each row uses its data family in both themes`() {
        themes.values.forEach { scheme ->
            val data = scheme.data
            assertSame(data.activity, HealthConnectData.Steps.family(data))
            assertSame(data.sleep, HealthConnectData.Sleep.family(data))
            assertSame(data.heart, HealthConnectData.HeartRate.family(data))
            assertSame(data.activity, HealthConnectData.Workouts.family(data))
            assertSame(data.bodyFat, HealthConnectData.Body.family(data))
        }
    }

    @Test
    fun `no badge uses the error colours`() {
        val errorColors = setOf(
            errorLight, errorContainerLight, onErrorContainerLight,
            errorDark, errorContainerDark, onErrorContainerDark,
        )
        themes.forEach { (theme, scheme) ->
            HealthConnectData.entries.forEach { kind ->
                val family = kind.family(scheme.data)
                assertFalse("$theme $kind fill is an error colour", family.soft in errorColors)
                assertFalse("$theme $kind icon is an error colour", family.onSoft in errorColors)
            }
        }
    }
}
