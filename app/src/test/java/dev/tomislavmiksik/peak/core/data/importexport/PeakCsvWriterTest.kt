package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogWithFood
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class PeakCsvWriterTest {

    private val day = LocalDate.of(2026, 12, 21)

    private fun m(date: LocalDate, type: MeasurementType, value: Float, time: String, source: String? = null) =
        Measurement(
            date = date,
            timestamp = Instant.parse("${date}T$time:00Z"),
            type = type,
            value = value,
            sourceApp = source,
        )

    @Test
    fun `measurements are one row per day with each kind's latest value, in kg and cm`() {
        val text = PeakCsvWriter.measurements(
            listOf(
                m(day, MeasurementType.WEIGHT, 91.2f, "07:00"),
                m(day, MeasurementType.WEIGHT, 90.0f, "20:00", source = "com.withings"),
                m(day, MeasurementType.WAIST, 84.3f, "08:00"),
                m(day.minusDays(2), MeasurementType.BODY_FAT, 17.25f, "08:00"),
                m(day.minusDays(2), MeasurementType.ARMS, 36f, "08:00"),
                m(day.minusDays(2), MeasurementType.HIPS, 98.5f, "08:00"),
            ),
        )

        assertEquals(
            "date,weight_kg,body_fat_percent,waist_cm,chest_cm,hips_cm,arms_cm,thighs_cm\n" +
                "2026-12-19,,17.25,,,98.5,36.0,\n" +
                "2026-12-21,90.0,,84.3,,,,\n",
            text,
        )
    }

    @Test
    fun `an empty export is the header alone`() {
        assertEquals(
            "date,weight_kg,body_fat_percent,waist_cm,chest_cm,hips_cm,arms_cm,thighs_cm\n",
            PeakCsvWriter.measurements(emptyList()),
        )
    }

    @Test
    fun `the food log is one row per entry, quick adds without food or grams, names quoted`() {
        val entries = listOf(
            BlockLogWithFood(
                BlockLog(
                    id = 2,
                    date = day,
                    timestamp = Instant.parse("2026-12-21T19:30:00Z"),
                    proteinG = 30.0,
                    carbG = 50.0,
                    fatG = 14.0,
                    quickAdd = true,
                    kcal = 450.0,
                ),
                null,
                null,
            ),
            BlockLogWithFood(
                BlockLog(
                    id = 1,
                    date = day,
                    timestamp = Instant.parse("2026-12-21T08:05:00Z"),
                    proteinG = 56.25,
                    carbG = 0.0,
                    fatG = 6.5,
                    foodId = 7,
                    foodGrams = 250.0,
                    kcal = 300.0,
                ),
                "Soup, \"homemade\"",
                null,
            ),
            // The food was deleted: the grams stay, the name is gone.
            BlockLogWithFood(
                BlockLog(
                    id = 3,
                    date = day.minusDays(1),
                    timestamp = Instant.parse("2026-12-20T12:00:00Z"),
                    proteinG = 1.0,
                    carbG = 2.0,
                    fatG = 3.0,
                    foodGrams = 100.0,
                    kcal = 39.0,
                ),
                null,
                null,
            ),
        )

        assertEquals(
            "date,time,food,grams,kcal,protein_g,carbs_g,fat_g\n" +
                "2026-12-20,12:00,,100,39,1,2,3\n" +
                "2026-12-21,08:05,\"Soup, \"\"homemade\"\"\",250,300,56.25,0,6.5\n" +
                "2026-12-21,19:30,,,450,30,50,14\n",
            PeakCsvWriter.foodLog(entries, ZoneOffset.UTC),
        )
    }

    @Test
    fun `fields are quoted only when they need it`() {
        assertEquals("Oats", PeakCsvWriter.quote("Oats"))
        assertEquals("\"a,b\"", PeakCsvWriter.quote("a,b"))
        assertEquals("\"line\nbreak\"", PeakCsvWriter.quote("line\nbreak"))
    }

    @Test
    fun `file names carry the day`() {
        assertEquals("peak-measurements-2026-12-21.csv", PeakExportKind.MEASUREMENTS.fileName(day))
        assertEquals("peak-food-log-2026-12-21.csv", PeakExportKind.FOOD_LOG.fileName(day))
    }
}
