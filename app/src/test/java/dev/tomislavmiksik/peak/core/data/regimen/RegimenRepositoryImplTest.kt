package dev.tomislavmiksik.peak.core.data.regimen

import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.testing.FakeNutritionDb
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class RegimenRepositoryImplTest {

    private val clock = MutableClock(Instant.parse("2026-12-10T12:00:00Z"))
    private val db = FakeNutritionDb()
    private val repository = RegimenRepositoryImpl(db.regimenDao, db.weekScheduleDao, clock)
    private val today = LocalDate.now(clock)
    private val yesterday = today.minusDays(1)

    private val trainingTarget = DailyTarget(
        date = today, dayTypeId = DayType.TRAINING,
        proteinBlocks = 7, carbBlocks = 5, fatBlocks = 2,
        proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10,
    )

    @Test
    fun `block sizes are the defaults until some are saved`() = runTest {
        assertEquals(BlockSizes.DEFAULT, repository.blockSizes.first())
        assertEquals(emptyList<DayTargets>(), repository.dayTargets.first())
        assertEquals(emptyMap<DayOfWeek, String>(), repository.schedule.first())
        assertNull(repository.lastMealTime.first())
    }

    @Test
    fun `save stores block sizes and both day types in order, with their inputs`() = runTest {
        val training = DayTargets(BuiltInDayType.Training.id, 7, 5, 2, CalculatorInputs(1700, 170, 75))
        val rest = DayTargets(BuiltInDayType.Rest.id, 7, 4, 2, CalculatorInputs(1500, 170, 75))

        repository.save(BlockSizes.DEFAULT, listOf(training, rest))

        assertEquals(BlockSizes.DEFAULT, repository.blockSizes.first())
        assertEquals(listOf(training, rest), repository.dayTargets.first())
        assertEquals(listOf(0, 1), db.dayTypes.value.map { it.sortOrder })
    }

    @Test
    fun `targets entered by hand have no inputs`() = runTest {
        val manual = DayTargets(BuiltInDayType.Rest.id, 6, 3, 2, inputs = null)

        repository.save(BlockSizes.DEFAULT, listOf(manual))

        assertEquals(listOf(manual), repository.dayTargets.first())
    }

    @Test
    fun `a regimen change keeps yesterday's target and updates today's`() = runTest {
        db.targets.value = mapOf(yesterday to trainingTarget.copy(date = yesterday), today to trainingTarget)

        repository.save(
            BlockSizes(proteinGrams = 20, carbGrams = 30, fatGrams = 10),
            listOf(DayTargets(DayType.TRAINING, 8, 6, 2, inputs = null)),
        )

        assertEquals(trainingTarget.copy(date = yesterday), db.targets.value[yesterday])
        assertEquals(
            trainingTarget.copy(proteinBlocks = 8, carbBlocks = 6, proteinBlockGrams = 20),
            db.targets.value[today],
        )
    }

    @Test
    fun `block sizes alone change today's grams per block, not yesterday's, nor the blocks`() = runTest {
        db.onboarded()
        db.targets.value = mapOf(yesterday to trainingTarget.copy(date = yesterday), today to trainingTarget)

        repository.saveBlockSizes(BlockSizes(proteinGrams = 20, carbGrams = 30, fatGrams = 10))

        assertEquals(BlockSizes(20, 30, 10), repository.blockSizes.first())
        assertEquals(trainingTarget.copy(proteinBlockGrams = 20), db.targets.value[today])
        assertEquals(trainingTarget.copy(date = yesterday), db.targets.value[yesterday])
        // The day types' blocks are untouched.
        assertEquals(listOf(4, 4), db.dayTypes.value.map { it.proteinBlocks })
    }

    @Test
    fun `a new day type is listed after the others, with its name`() = runTest {
        db.onboarded()

        repository.saveDayType(DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed"))

        val listed = repository.dayTargets.first()
        assertEquals(listOf(DayType.TRAINING, DayType.REST, "refeed-1"), listed.map { it.dayTypeId })
        assertEquals("Refeed", listed.last().name)
        assertEquals(2, db.dayTypes.value.last().sortOrder)
    }

    @Test
    fun `editing a day type keeps its place and updates today's target`() = runTest {
        db.onboarded()
        db.targets.value = mapOf(today to trainingTarget.copy(proteinBlocks = 4, carbBlocks = 5, fatBlocks = 5))

        repository.saveDayType(DayTargets(DayType.TRAINING, 5, 5, 5, inputs = null))

        assertEquals(listOf(DayType.TRAINING, DayType.REST), db.dayTypes.value.map { it.id })
        assertEquals(5, db.dayTypes.value.first().proteinBlocks)
        assertEquals(5, db.targets.value[today]?.proteinBlocks)
        // A built-in type never stores a name.
        assertNull(db.dayTypes.value.first().name)
    }

    @Test
    fun `deleting a day type moves its weekdays and today to Rest, and past days keep their blocks`() = runTest {
        db.onboarded()
        repository.saveDayType(DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed"))
        db.schedule.value = listOf(
            WeekSchedule(DayOfWeek.MONDAY, DayType.TRAINING),
            WeekSchedule(DayOfWeek.SATURDAY, "refeed-1"),
            WeekSchedule(DayOfWeek.SUNDAY, "refeed-1"),
        )
        val refeedTarget = trainingTarget.copy(dayTypeId = "refeed-1", proteinBlocks = 4, carbBlocks = 8)
        db.targets.value = mapOf(yesterday to refeedTarget.copy(date = yesterday), today to refeedTarget)

        repository.deleteDayType("refeed-1")

        assertEquals(listOf(DayType.TRAINING, DayType.REST), db.dayTypes.value.map { it.id })
        assertEquals(
            mapOf(
                DayOfWeek.MONDAY to DayType.TRAINING,
                DayOfWeek.SATURDAY to DayType.REST,
                DayOfWeek.SUNDAY to DayType.REST,
            ),
            repository.schedule.first(),
        )
        // Today takes Rest's 4 / 4 / 4; yesterday keeps 4 / 8 / 2 and loses only its day type.
        val todayAfter = db.targets.value.getValue(today)
        assertEquals(DayType.REST, todayAfter.dayTypeId)
        assertEquals(listOf(4, 4, 4), listOf(todayAfter.proteinBlocks, todayAfter.carbBlocks, todayAfter.fatBlocks))
        assertEquals(refeedTarget.copy(date = yesterday, dayTypeId = null), db.targets.value[yesterday])
    }

    @Test(expected = IllegalArgumentException::class)
    fun `built-in day types can't be deleted`() = runTest {
        db.onboarded()
        repository.deleteDayType(DayType.REST)
    }

    @Test
    fun `the schedule and the last meal time are kept`() = runTest {
        db.onboarded()

        repository.saveSchedule(mapOf(DayOfWeek.TUESDAY to DayType.TRAINING, DayOfWeek.MONDAY to DayType.REST))
        repository.setLastMealTime(LocalTime.of(17, 30))

        assertEquals(
            mapOf(DayOfWeek.TUESDAY to DayType.TRAINING, DayOfWeek.MONDAY to DayType.REST),
            repository.schedule.first(),
        )
        assertEquals(LocalTime.of(17, 30), repository.lastMealTime.first())
        // Setting the time keeps the block sizes.
        assertEquals(BlockSizes(25, 30, 10), repository.blockSizes.first())
    }

    @Test
    fun `after onboarding's Manual, saves start from the default block sizes`() = runTest {
        repository.setLastMealTime(LocalTime.of(18, 0))

        assertEquals(BlockSizes.DEFAULT, repository.blockSizes.first())
        assertEquals(LocalTime.of(18, 0), repository.lastMealTime.first())
    }

    //region The calculator opened again (TOM-125)
    private val newTraining = DayTargets(DayType.TRAINING, 5, 6, 6, CalculatorInputs(2020, 125, 40))
    private val newRest = DayTargets(DayType.REST, 5, 5, 5, CalculatorInputs(1800, 125, 40))

    @Test
    fun `new targets apply from today, and past days and own day types keep theirs`() = runTest {
        db.onboarded()
        repository.saveDayType(DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed"))
        val refeed = repository.dayTargets.first().last()
        db.targets.value = mapOf(yesterday to trainingTarget.copy(date = yesterday), today to trainingTarget)

        repository.saveTargets(listOf(newTraining, newRest))

        assertEquals(trainingTarget.copy(date = yesterday), db.targets.value[yesterday])
        assertEquals(
            trainingTarget.copy(proteinBlocks = 5, carbBlocks = 6, fatBlocks = 6, kcal = 2020),
            db.targets.value[today],
        )
        assertEquals(listOf(newTraining, newRest, refeed), repository.dayTargets.first())
        assertEquals(listOf(0, 1, 2), db.dayTypes.value.map { it.sortOrder })
    }

    @Test
    fun `Undo puts back the targets, today's and the date of the last change`() = runTest {
        db.onboarded()
        val before = repository.dayTargets.first()
        db.targets.value = mapOf(today to trainingTarget.copy(proteinBlocks = 4, carbBlocks = 5, fatBlocks = 5))

        val undo = repository.saveTargets(listOf(newTraining))
        assertEquals(today, repository.targetsChangedOn.first())
        repository.undoTargets(requireNotNull(undo))

        assertEquals(before, repository.dayTargets.first())
        assertEquals(4, db.targets.value[today]?.proteinBlocks)
        assertNull(repository.targetsChangedOn.first())
    }

    @Test
    fun `the first targets offer no Undo and aren't a change`() = runTest {
        assertNull(repository.saveTargets(listOf(newTraining, newRest)))

        assertEquals(listOf(newTraining, newRest), repository.dayTargets.first())
        assertNull(repository.targetsChangedOn.first())
    }

    @Test
    fun `every change to Training or Rest is dated, the same blocks and other day types aren't`() = runTest {
        repository.save(BlockSizes.DEFAULT, listOf(newTraining, newRest))
        assertNull(repository.targetsChangedOn.first())

        repository.saveDayType(newRest)
        repository.saveDayType(DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed"))
        repository.saveDayType(DayTargets("refeed-1", 4, 9, 2, inputs = null, name = "Refeed"))
        repository.saveBlockSizes(BlockSizes.DEFAULT)
        assertNull(repository.targetsChangedOn.first())

        repository.saveDayType(newRest.copy(carbBlocks = 4, inputs = null))
        assertEquals(today, repository.targetsChangedOn.first())

        // Later writes that change nothing keep the date.
        clock.now = Instant.parse("2026-12-12T12:00:00Z")
        repository.setLastMealTime(LocalTime.of(18, 0))
        repository.saveDayType(newRest.copy(carbBlocks = 4, inputs = null))
        assertEquals(today, repository.targetsChangedOn.first())

        repository.saveBlockSizes(BlockSizes(20, 30, 10))
        assertEquals(LocalDate.of(2026, 12, 12), repository.targetsChangedOn.first())
    }

    @Test
    fun `block sizes changed before there are any blocks aren't a change`() = runTest {
        repository.saveBlockSizes(BlockSizes(20, 30, 10))
        repository.saveBlockSizes(BlockSizes(22, 30, 10))

        assertNull(repository.targetsChangedOn.first())
    }
    //endregion
}
