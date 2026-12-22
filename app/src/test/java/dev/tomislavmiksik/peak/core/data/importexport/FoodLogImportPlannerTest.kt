package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.FoodLogFile
import dev.tomislavmiksik.peak.core.domain.model.FoodLogRow
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FoodLogImportPlannerTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val yesterday = today.minusDays(1)
    private fun row(food: String?) = FoodLogRow(LocalTime.NOON, food, food?.let { 100.0 }, 100.0, MacroGrams.ZERO)
    private val file = FoodLogFile(
        "f.csv",
        sortedMapOf(yesterday to listOf(row("Oats"), row(null)), today to listOf(row("Rice"))),
        0,
    )

    @Test
    fun `Keep Peak's skips days with any entry`() {
        val plan = FoodLogImportPlanner.plan(file, setOf(today), ExistingChoice.KEEP_PEAK)

        assertEquals(listOf(yesterday), plan.changedDays)
        assertEquals(1, plan.existingDays)
        assertEquals(1, plan.skippedDays)
        assertFalse(plan.replace)
        assertEquals(1, plan.foods)
        assertEquals(1, plan.quickAdds)
    }

    @Test
    fun `Overwrite saves every day and replaces Peak's`() {
        val plan = FoodLogImportPlanner.plan(file, setOf(today), ExistingChoice.OVERWRITE)

        assertEquals(listOf(yesterday, today), plan.changedDays)
        assertEquals(1, plan.existingDays)
        assertEquals(0, plan.skippedDays)
        assertTrue(plan.replace)
    }
}
