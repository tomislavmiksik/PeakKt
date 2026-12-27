package dev.coralforge.peak.seeder

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Mass
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Reads records written as `type day from to value`, separated by commas:
 *
 * - `steps w1 10:00 11:00 12400`, `distance` in metres, `active` and `total` in kcal
 * - `heart today 00:01 58` (one reading, in bpm), `weight yesterday 07:00 93.2` in kg,
 *   `height yesterday 07:00 183` in cm
 * - `sleep w1 23:40 06:52 light:60+deep:82` (ends on that day; a start later than the end is the evening
 *   before; the stages in minutes from the start are optional)
 *
 * A day is `today`, `yesterday`, `w1` to `w7` for last week's Monday to Sunday, or `m1` to `m28` for a day
 * of last month, so a flow's numbers are the same whatever day it runs. `24:00` is the day's end. Health
 * Connect refuses times to come, so today's records belong in its first minutes.
 */
class SeedParser(
    private val today: LocalDate = LocalDate.now(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    fun parse(data: String): List<Record> =
        data.split(",").map { it.trim() }.filter { it.isNotEmpty() }.map { record(it.split(Regex("\\s+"))) }

    private fun record(words: List<String>): Record {
        val day = day(words[1])
        return when (val type = words[0]) {
            "steps" -> StepsRecord(
                at(day, words[2]), null, at(day, words[3]), null, words[4].toLong(), Metadata.manualEntry(),
            )
            "distance" -> DistanceRecord(
                at(day, words[2]), null, at(day, words[3]), null, Length.meters(words[4].toDouble()),
                Metadata.manualEntry(),
            )
            "active" -> ActiveCaloriesBurnedRecord(
                at(day, words[2]), null, at(day, words[3]), null, Energy.kilocalories(words[4].toDouble()),
                Metadata.manualEntry(),
            )
            "total" -> TotalCaloriesBurnedRecord(
                at(day, words[2]), null, at(day, words[3]), null, Energy.kilocalories(words[4].toDouble()),
                Metadata.manualEntry(),
            )
            "heart" -> at(day, words[2]).let { time ->
                HeartRateRecord(
                    time, null, time.plusSeconds(1), null,
                    listOf(HeartRateRecord.Sample(time, words[3].toLong())), Metadata.manualEntry(),
                )
            }
            "weight" -> WeightRecord(
                at(day, words[2]), null, Mass.kilograms(words[3].toDouble()), Metadata.manualEntry(),
            )
            "height" -> HeightRecord(
                at(day, words[2]), null, Length.meters(words[3].toDouble() / CM_PER_METER), Metadata.manualEntry(),
            )
            "sleep" -> sleep(day, words)
            else -> error("Unknown record type $type")
        }
    }

    private fun sleep(day: LocalDate, words: List<String>): SleepSessionRecord {
        val end = at(day, words[3])
        val start = at(day, words[2]).takeIf { it < end } ?: at(day.minusDays(1), words[2])
        var from = start
        val stages = words.getOrNull(4)?.split("+").orEmpty().map { stage ->
            val (name, minutes) = stage.split(":")
            val to = from.plusSeconds(minutes.toLong() * SECONDS_PER_MINUTE)
            SleepSessionRecord.Stage(from, to, STAGES.getValue(name)).also { from = to }
        }
        return SleepSessionRecord(start, null, end, null, Metadata.manualEntry(), stages = stages)
    }

    private fun day(word: String): LocalDate = when {
        word == "today" -> today
        word == "yesterday" -> today.minusDays(1)
        word.startsWith("w") -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusWeeks(1).plusDays(word.drop(1).toLong() - 1)
        word.startsWith("m") -> today.minusMonths(1).withDayOfMonth(word.drop(1).toInt())
        else -> error("Unknown day $word")
    }

    private fun at(day: LocalDate, time: String): Instant =
        (if (time == "24:00") day.plusDays(1).atStartOfDay() else day.atTime(LocalTime.parse(time)))
            .atZone(zone).toInstant()

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
        const val CM_PER_METER = 100
        val STAGES = mapOf(
            "deep" to SleepSessionRecord.STAGE_TYPE_DEEP,
            "light" to SleepSessionRecord.STAGE_TYPE_LIGHT,
            "rem" to SleepSessionRecord.STAGE_TYPE_REM,
            "awake" to SleepSessionRecord.STAGE_TYPE_AWAKE,
        )
    }
}
