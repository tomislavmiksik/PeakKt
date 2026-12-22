package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.domain.model.HevyColumn
import dev.tomislavmiksik.peak.core.domain.model.HevyReadResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HevyMeasurementsParserTest {

    private val today = LocalDate.of(2026, 12, 21)
    private val header = HevyMeasurementsParser.HEVY_COLUMNS.joinToString(",")

    /** A row with [values] by column name; the rest empty. */
    private fun row(date: String, vararg values: Pair<String, String>): String {
        val byName = values.toMap()
        return HevyMeasurementsParser.HEVY_COLUMNS.joinToString(",") { name ->
            if (name == "date") "\"$date\"" else byName[name].orEmpty()
        }
    }

    private fun parse(text: String) = HevyMeasurementsParser.parse("measurements.csv", text, today)

    private fun file(text: String) = (parse(text) as HevyReadResult.Hevy).file

    @Test
    fun `reads weight, body fat and lengths by day, in kg and cm`() {
        val file = file(
            listOf(
                header,
                row("20 Dec 2026, 07:30", "weight_kg" to "90.4", "fat_percent" to "18.5", "waist_cm" to "88"),
                row("28 Mar 2024, 00:00", "weight_kg" to "95", "left_bicep_cm" to "36", "right_thigh_cm" to "62"),
            ).joinToString("\n"),
        )

        assertEquals(listOf(LocalDate.of(2024, 3, 28), LocalDate.of(2026, 12, 20)), file.days.keys.toList())
        assertEquals(
            mapOf(HevyColumn.WEIGHT to 90.4, HevyColumn.BODY_FAT to 18.5, HevyColumn.WAIST to 88.0),
            file.days[LocalDate.of(2026, 12, 20)],
        )
        assertTrue(file.hasArms)
        assertTrue(file.hasThighs)
        assertEquals(0, file.unreadableRows)
    }

    @Test
    fun `columns in any order, with a byte order mark and CRLF`() {
        val text = "\uFEFFweight_kg,date,hips_cm\r\n80,\"1 Sep 2026, 00:00\",100\r\n"
        val file = file(text)
        assertEquals(mapOf(HevyColumn.WEIGHT to 80.0), file.days[LocalDate.of(2026, 9, 1)])
        assertFalse(file.hasArms)
    }

    @Test
    fun `empty, zero, unreadable and out of range values mean nothing was logged`() {
        val file = file(
            listOf(
                header,
                row("1 Dec 2026, 00:00", "weight_kg" to "0", "fat_percent" to "abc", "waist_cm" to "900"),
                row("2 Dec 2026, 00:00", "weight_kg" to "89.9", "chest_cm" to ""),
            ).joinToString("\n"),
        )
        assertEquals(setOf(LocalDate.of(2026, 12, 2)), file.days.keys)
    }

    @Test
    fun `rows whose date can't be read are skipped and counted, future days left out`() {
        val file = file(
            listOf(
                header,
                row("not a date", "weight_kg" to "90"),
                row("", "weight_kg" to "90"),
                row("22 Dec 2026, 00:00", "weight_kg" to "90"),
                row("21 Dec 2026, 00:00", "weight_kg" to "90"),
            ).joinToString("\n"),
        )
        assertEquals(2, file.unreadableRows)
        assertEquals(setOf(today), file.days.keys)
    }

    @Test
    fun `two rows on one day, the later values win`() {
        val file = file(
            listOf(
                header,
                row("5 Dec 2026, 07:00", "weight_kg" to "90", "waist_cm" to "88"),
                row("5 Dec 2026, 19:00", "weight_kg" to "91"),
            ).joinToString("\n"),
        )
        assertEquals(mapOf(HevyColumn.WEIGHT to 91.0, HevyColumn.WAIST to 88.0), file.days[LocalDate.of(2026, 12, 5)])
    }

    @Test
    fun `Hevy's workout export is recognised as the wrong file`() {
        val text = "title,start_time,end_time,description,exercise_title,superset_id,exercise_notes," +
            "set_index,set_type,weight_kg,reps,distance_km,duration_seconds,rpe\n" +
            "Push,\"20 Dec 2026, 18:00\",\"20 Dec 2026, 19:00\",,Bench Press,,,0,normal,80,5,,,"
        assertEquals(HevyReadResult.WorkoutExport, parse(text))
    }

    @Test
    fun `other files aren't Hevy's`() {
        assertEquals(HevyReadResult.NotHevy, parse(""))
        assertEquals(HevyReadResult.NotHevy, parse("date,weight_kg,mood\n\"1 Dec 2026, 00:00\",90,ok"))
        assertEquals(HevyReadResult.NotHevy, parse("date,fat_percent\n\"1 Dec 2026, 00:00\",20"))
    }

    @Test
    fun `a Hevy file with only columns Peak doesn't keep has nothing to import`() {
        val text = listOf(header, row("1 Dec 2026, 00:00", "neck_cm" to "40", "hips_cm" to "100")).joinToString("\n")
        assertEquals(HevyReadResult.NothingToImport, parse(text))
    }
}
