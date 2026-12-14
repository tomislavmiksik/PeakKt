package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate

/** The week-plan scenarios of the `nutrition` spec (changes 0006 and 0007). */
class DayTypePlannerTest {

    private val t = BuiltInDayType.Training.id
    private val r = BuiltInDayType.Rest.id
    private val refeed = "refeed-1"

    // 2026-12-07 is a Monday.
    private val monday = LocalDate.of(2026, 12, 7)

    /**
     * Opens each day of the week in turn, storing what the planner gave unless [switched] says
     * the person switched that day to the other type. [skipped] days are never opened.
     */
    private fun week(
        schedule: Map<DayOfWeek, String>,
        switched: Set<DayOfWeek> = emptySet(),
        skipped: Set<DayOfWeek> = emptySet(),
        start: LocalDate = monday,
        earlier: Map<LocalDate, String?> = emptyMap(),
        // The app was in use before this week, unless a test says otherwise.
        firstUse: LocalDate? = monday.minusWeeks(1),
    ): List<DayTypePlanner.PlannedDay> {
        val stored = earlier.toMutableMap()
        return (0L until 7L).map { offset ->
            val date = start.plusDays(offset)
            val firstDay = listOfNotNull(firstUse, stored.keys.minOrNull()).minOrNull()
            val planned = DayTypePlanner.plan(date, schedule, stored, firstDay)
            when (date.dayOfWeek) {
                in skipped -> Unit
                in switched -> stored[date] = if (planned.dayTypeId == t) r else t
                else -> stored[date] = planned.dayTypeId
            }
            planned
        }
    }

    @Test
    fun `planned trainings first, then rest for the rest of the week`() {
        val days = week(mapOf(MONDAY to t, TUESDAY to t, WEDNESDAY to r))
        assertEquals(listOf(t, t, r, r, r, r, r), days.map { it.dayTypeId })
        days.forEach { assertNull(it.movedFrom) }
    }

    @Test
    fun `a missed training moves to the next day`() {
        val days = week(mapOf(MONDAY to t, WEDNESDAY to t, FRIDAY to t), switched = setOf(MONDAY))
        // Monday itself was planned as Training, then switched to Rest.
        assertEquals(listOf(t, t, t, r, t, r, r), days.map { it.dayTypeId })
        assertEquals(MONDAY, days[1].movedFrom)
        assertNull(days[2].movedFrom)
        assertNull(days[4].movedFrom)
    }

    @Test
    fun `a missed training doesn't carry into the next week`() {
        val schedule = mapOf(MONDAY to t, WEDNESDAY to t, FRIDAY to t)
        val lastWeek = mapOf(
            monday to t,
            monday.plusDays(1) to r,
            monday.plusDays(2) to t,
            monday.plusDays(3) to r,
            monday.plusDays(4) to r, // Friday, switched to Rest
            monday.plusDays(5) to r, // Saturday took it over, switched to Rest
            monday.plusDays(6) to r, // Sunday too
        )
        val nextMonday = monday.plusWeeks(1)
        val nextWeek = week(schedule, start = nextMonday, earlier = lastWeek)
        assertEquals(t, nextWeek[0].dayTypeId)
        assertNull(nextWeek[0].movedFrom)
        assertEquals(r, nextWeek[1].dayTypeId)
    }

    @Test
    fun `without a schedule, days alternate from Monday`() {
        val days = week(emptyMap())
        assertEquals(listOf(t, r, t, r, t, r, t), days.map { it.dayTypeId })
    }

    @Test
    fun `a day the app wasn't opened on counts as missed`() {
        val days = week(mapOf(MONDAY to t, WEDNESDAY to t, FRIDAY to t), skipped = setOf(MONDAY))
        assertEquals(t, days[1].dayTypeId)
        assertEquals(MONDAY, days[1].movedFrom)
    }

    @Test
    fun `an extra training counts as done`() {
        // Tuesday was planned as Rest and switched to Training, so Wednesday's training is done.
        val days = week(mapOf(MONDAY to t, WEDNESDAY to t, FRIDAY to t), switched = setOf(TUESDAY))
        assertEquals(listOf(t, r, r, r, t, r, r), days.map { it.dayTypeId })
    }

    @Test
    fun `days before the app was first used are neither planned nor missed`() {
        val schedule = mapOf(MONDAY to t, WEDNESDAY to t, FRIDAY to t)
        val friday = monday.plusDays(4)
        // Installed on Friday: nothing stored yet, so the count starts that day.
        val installedFriday = DayTypePlanner.plan(friday, schedule, emptyMap(), firstDay = null)
        assertEquals(t, installedFriday.dayTypeId)
        assertNull(installedFriday.movedFrom)

        // Installed on Tuesday with the default plan: Tuesday is a rest day.
        val tuesday = monday.plusDays(1)
        assertEquals(r, DayTypePlanner.plan(tuesday, emptyMap(), emptyMap(), firstDay = null).dayTypeId)

        // First used on Wednesday; on Thursday, Monday's training isn't owed.
        val wednesday = monday.plusDays(2)
        val thursday = DayTypePlanner.plan(
            monday.plusDays(3), schedule, mapOf(wednesday to t), firstDay = wednesday,
        )
        assertEquals(r, thursday.dayTypeId)
    }

    @Test
    fun `a weekday scheduled with a custom type is that type`() {
        val schedule = mapOf(
            MONDAY to t, TUESDAY to r, WEDNESDAY to t, THURSDAY to r,
            FRIDAY to r, SATURDAY to refeed, SUNDAY to r,
        )
        assertEquals(listOf(t, r, t, r, r, refeed, r), week(schedule).map { it.dayTypeId })

        // Wednesday missed: Thursday takes its training, Saturday stays Refeed.
        val wednesdayMissed = week(schedule, switched = setOf(WEDNESDAY))
        assertEquals(t, wednesdayMissed[3].dayTypeId)
        assertEquals(refeed, wednesdayMissed[5].dayTypeId)

        // Monday and Wednesday missed, Thursday and Friday done as Rest: a training is still owed,
        // and it goes before Refeed.
        val stillOwed = week(schedule, switched = setOf(MONDAY, WEDNESDAY, THURSDAY, FRIDAY))
        assertEquals(t, stillOwed[5].dayTypeId)
    }
}
