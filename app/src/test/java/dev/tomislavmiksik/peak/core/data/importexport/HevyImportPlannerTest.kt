package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.HEVY_SOURCE
import dev.tomislavmiksik.peak.core.domain.model.HevyColumn
import dev.tomislavmiksik.peak.core.domain.model.HevyFile
import dev.tomislavmiksik.peak.core.domain.model.ImportAction
import dev.tomislavmiksik.peak.core.domain.model.LimbPick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class HevyImportPlannerTest {

    private val zone = ZoneOffset.UTC
    private val now = Instant.parse("2026-12-21T18:00:00Z")
    private val day = LocalDate.of(2026, 12, 20)
    private val weight = MeasurementType.WEIGHT

    private fun plan(
        existing: List<Measurement>,
        choice: ExistingChoice,
        values: Map<MeasurementType, Double> = mapOf(weight to 90.0),
        toHealthConnect: Boolean = false,
    ) = HevyImportPlanner.plan(sortedMapOf(day to values), existing, choice, toHealthConnect, zone, now)

    private fun row(
        id: Long,
        value: Float,
        source: String?,
        time: String = "2026-12-20T08:00:00Z",
        hc: String? = null,
    ) =
        Measurement(
            id = id, date = day, timestamp = Instant.parse(time), type = weight, value = value,
            sourceApp = source, healthConnectId = hc,
        )

    @Test
    fun `nothing that day inserts at noon, Hevy's without Health Connect and Peak's with it`() {
        for (choice in ExistingChoice.entries) {
            val off = plan(emptyList(), choice).actions.single() as ImportAction.Insert
            assertEquals(Instant.parse("2026-12-20T12:00:00Z"), off.measurement.timestamp)
            assertEquals(HEVY_SOURCE, off.measurement.sourceApp)
            val on = plan(emptyList(), choice, toHealthConnect = true).actions.single() as ImportAction.Insert
            assertNull(on.measurement.sourceApp)
        }
    }

    @Test
    fun `today's noon in the future is capped at now`() {
        val today = LocalDate.of(2026, 12, 21)
        val morning = Instant.parse("2026-12-21T07:00:00Z")
        val values = sortedMapOf(today to mapOf(weight to 90.0))
        val plan = HevyImportPlanner.plan(values, emptyList(), ExistingChoice.KEEP_PEAK, false, zone, morning)
        assertEquals(morning, plan.actions.single().measurement.timestamp)
    }

    @Test
    fun `Keep Peak's skips any entry Peak has that day`() {
        for (source in listOf(null, HEVY_SOURCE, "com.scale")) {
            val plan = plan(listOf(row(1, 92f, source)), ExistingChoice.KEEP_PEAK)
            assertTrue(plan.actions.isEmpty())
            assertEquals(1, plan.existingDays)
            assertEquals(1, plan.skippedDays)
            assertTrue(plan.changedDays.isEmpty())
        }
    }

    @Test
    fun `Overwrite updates Peak's own entry and unlinks it for the push`() {
        val action = plan(listOf(row(1, 92f, null, hc = "hc-1")), ExistingChoice.OVERWRITE).actions.single()
        action as ImportAction.Update
        assertEquals(1L, action.measurement.id)
        assertEquals(90f, action.measurement.value)
        assertNull(action.measurement.healthConnectId)
        assertNull(action.measurement.sourceApp)
    }

    @Test
    fun `Overwrite updates an earlier Hevy import instead of adding another`() {
        val action = plan(listOf(row(7, 91f, HEVY_SOURCE)), ExistingChoice.OVERWRITE).actions.single()
        action as ImportAction.Update
        assertEquals(7L, action.measurement.id)
        assertEquals(HEVY_SOURCE, action.measurement.sourceApp)
    }

    @Test
    fun `Overwrite with the same value changes nothing`() {
        val plan = plan(listOf(row(7, 90f, HEVY_SOURCE)), ExistingChoice.OVERWRITE)
        assertTrue(plan.actions.isEmpty())
        assertEquals(1, plan.skippedDays)
    }

    @Test
    fun `Overwrite over another app's entry inserts one minute after it`() {
        val action = plan(listOf(row(1, 92f, "com.scale")), ExistingChoice.OVERWRITE).actions.single()
        action as ImportAction.Insert
        assertEquals(Instant.parse("2026-12-20T08:01:00Z"), action.measurement.timestamp)
    }

    @Test
    fun `Overwrite moves Peak's entry after a later one from another app, so Hevy's shows`() {
        val existing = listOf(row(1, 92f, null), row(2, 93f, "com.scale", time = "2026-12-20T09:00:00Z"))
        val action = plan(existing, ExistingChoice.OVERWRITE).actions.single() as ImportAction.Update
        assertEquals(1L, action.measurement.id)
        assertEquals(Instant.parse("2026-12-20T09:01:00Z"), action.measurement.timestamp)
    }

    @Test
    fun `a day with a skipped weight but new body fat counts as changed`() {
        val plan = plan(
            listOf(row(1, 92f, null)),
            ExistingChoice.KEEP_PEAK,
            values = mapOf(weight to 90.0, MeasurementType.BODY_FAT to 18.0),
        )
        assertEquals(listOf(day), plan.changedDays)
        assertEquals(0, plan.skippedDays)
        assertEquals(mapOf(MeasurementType.BODY_FAT to 1), plan.savedCounts)
    }

    @Test
    fun `arms and thighs follow the picks, and a missing side falls back to the other`() {
        val file = HevyFile(
            "f.csv",
            sortedMapOf(
                day to mapOf(
                    HevyColumn.LEFT_BICEP to 36.0, HevyColumn.RIGHT_BICEP to 38.4,
                    HevyColumn.LEFT_THIGH to 60.0, HevyColumn.RIGHT_THIGH to 62.0,
                ),
                day.plusDays(1) to mapOf(HevyColumn.RIGHT_BICEP to 37.0),
            ),
            0,
        )
        val left = HevyImportPlanner.resolve(file, LimbPick.LEFT, LimbPick.AVERAGE)
        assertEquals(36.0, left.getValue(day)[MeasurementType.ARMS])
        assertEquals(61.0, left.getValue(day)[MeasurementType.THIGHS])
        assertEquals(37.0, left.getValue(day.plusDays(1))[MeasurementType.ARMS])
        val average = HevyImportPlanner.resolve(file, LimbPick.AVERAGE, LimbPick.RIGHT)
        assertEquals(37.2, average.getValue(day)[MeasurementType.ARMS]!!, 0.0001)
        assertEquals(62.0, average.getValue(day)[MeasurementType.THIGHS])
    }
}
