package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogWithFood
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.HevyColumn
import dev.tomislavmiksik.peak.core.domain.model.LimbPick
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.PeakReadResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class PeakExportReaderTest {

    private val today = LocalDate.of(2026, 12, 22)

    private fun measurements(text: String) =
        (PeakExportReader.parse("m.csv", text, today) as PeakReadResult.Measurements).file

    private fun food(text: String) = (PeakExportReader.parse("f.csv", text, today) as PeakReadResult.FoodLog).file

    @Test
    fun `a measurements file in any column order reads as kg, percent and cm`() {
        val file = measurements(
            "thighs_cm,date,WEIGHT_KG,arms_cm,hips_cm,body_fat_percent\n" +
                "61.0,2026-12-21,90.0,36.5,99,17.5\n" +
                ",2026-12-22,89.8,,,\n",
        )

        assertEquals(2, file.days.size)
        assertEquals(
            mapOf(
                HevyColumn.WEIGHT to 90.0,
                HevyColumn.BODY_FAT to 17.5,
                HevyColumn.ARMS to 36.5,
                HevyColumn.THIGHS to 61.0,
            ),
            file.days[LocalDate.of(2026, 12, 21)],
        )
        // One value for arms and thighs: no Left, Right or Average to pick.
        assertFalse(file.hasArms)
        assertFalse(file.hasThighs)
        val resolved = HevyImportPlanner.resolve(file, LimbPick.LEFT, LimbPick.LEFT)
        assertEquals(36.5, resolved.getValue(LocalDate.of(2026, 12, 21))[MeasurementType.ARMS])
    }

    @Test
    fun `bad dates are counted, future days and out-of-range values left out`() {
        val file = measurements(
            "date,weight_kg,waist_cm\n" +
                "21.12.2026,90,\n" +
                "2026-12-23,90,\n" +
                "2026-12-20,900,84\n",
        )

        assertEquals(1, file.unreadableRows)
        assertEquals(setOf(LocalDate.of(2026, 12, 20)), file.days.keys)
        assertEquals(mapOf(HevyColumn.WAIST to 84.0), file.days[LocalDate.of(2026, 12, 20)])
    }

    @Test
    fun `a food log reads its rows, quick adds without food or grams`() {
        val file = food(
            "kcal,date,food,grams,time,protein_g,carbs_g,fat_g\n" +
                "300,2026-12-22,\"Chicken, breast\",250,08:05,56,0,7\n" +
                "450,2026-12-22,,,,30,50,14\n" +
                ",2026-12-22,Oats,40,09:00,5,27,3\n",
        )

        assertEquals(1, file.unreadableRows)
        val rows = file.days.getValue(today)
        assertEquals(2, rows.size)
        assertEquals("Chicken, breast", rows[0].food)
        assertEquals(LocalTime.of(8, 5), rows[0].time)
        assertTrue(rows[0].isFood)
        assertNull(rows[1].food)
        assertFalse(rows[1].isFood)
        assertEquals(LocalTime.NOON, rows[1].time)
        assertEquals(MacroGrams(30.0, 50.0, 14.0), rows[1].macros)
    }

    @Test
    fun `other files aren't Peak's`() {
        val hevy = HevyMeasurementsParser.HEVY_COLUMNS.joinToString(",") +
            "\n\"21 Dec 2026, 00:00\",90" + ",".repeat(15)
        assertEquals(PeakReadResult.NotPeak, PeakExportReader.parse("h.csv", hevy, today))
        assertEquals(PeakReadResult.NotPeak, PeakExportReader.parse("e.csv", "", today))
        assertEquals(PeakReadResult.NotPeak, PeakExportReader.parse("d.csv", "date\n2026-12-22\n", today))
        assertEquals(
            PeakReadResult.NothingToImport,
            PeakExportReader.parse("m.csv", "date,weight_kg\n2026-12-22,\n", today),
        )
    }

    @Test
    fun `what Peak writes, Peak reads back`() {
        val measurements = listOf(
            Measurement(
                date = today,
                timestamp = Instant.parse("2026-12-22T08:00:00Z"),
                type = MeasurementType.WEIGHT,
                value = 90.4f,
            ),
            Measurement(
                date = today,
                timestamp = Instant.parse("2026-12-22T08:00:00Z"),
                type = MeasurementType.CHEST,
                value = 101.2f,
            ),
        )
        val back = measurements(PeakCsvWriter.measurements(measurements))
        assertEquals(mapOf(HevyColumn.WEIGHT to 90.4, HevyColumn.CHEST to 101.2), back.days[today])

        val entries = listOf(
            BlockLogWithFood(
                BlockLog(
                    id = 1,
                    date = today,
                    timestamp = Instant.parse("2026-12-22T08:05:00Z"),
                    proteinG = 56.0,
                    carbG = 0.0,
                    fatG = 7.5,
                    foodId = 3,
                    foodGrams = 250.0,
                    kcal = 300.0,
                ),
                "Soup, \"homemade\"",
                null,
            ),
        )
        val row = food(PeakCsvWriter.foodLog(entries, ZoneOffset.UTC)).days.getValue(today).single()
        assertEquals("Soup, \"homemade\"", row.food)
        assertEquals(250.0, row.grams)
        assertEquals(300.0, row.kcal, 0.0)
        assertEquals(MacroGrams(56.0, 0.0, 7.5), row.macros)
        assertEquals(LocalTime.of(8, 5), row.time)
    }
}
