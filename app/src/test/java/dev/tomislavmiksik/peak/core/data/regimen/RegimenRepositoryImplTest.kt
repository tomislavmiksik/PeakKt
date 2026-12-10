package dev.tomislavmiksik.peak.core.data.regimen

import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class RegimenRepositoryImplTest {

    private val clock = MutableClock(Instant.parse("2026-12-10T12:00:00Z"))
    private val dao = FakeRegimenDao()
    private val repository = RegimenRepositoryImpl(dao, clock)

    @Test
    fun `block sizes are the defaults until some are saved`() = runTest {
        assertEquals(BlockSizes.DEFAULT, repository.blockSizes.first())
        assertEquals(emptyList<DayTargets>(), repository.dayTargets.first())
    }

    @Test
    fun `save stores block sizes and both day types in order, with their inputs`() = runTest {
        val training = DayTargets(BuiltInDayType.Training.id, 7, 5, 2, CalculatorInputs(1700, 170, 75))
        val rest = DayTargets(BuiltInDayType.Rest.id, 7, 4, 2, CalculatorInputs(1500, 170, 75))

        repository.save(BlockSizes.DEFAULT, listOf(training, rest))

        assertEquals(BlockSizes.DEFAULT, repository.blockSizes.first())
        assertEquals(listOf(training, rest), repository.dayTargets.first())
        assertEquals(listOf(0, 1), dao.dayTypes.value.map { it.sortOrder })
    }

    @Test
    fun `targets entered by hand have no inputs`() = runTest {
        val manual = DayTargets(BuiltInDayType.Rest.id, 6, 3, 2, inputs = null)

        repository.save(BlockSizes.DEFAULT, listOf(manual))

        assertEquals(listOf(manual), repository.dayTargets.first())
    }

    @Test
    fun `a regimen change keeps yesterday's target and updates today's`() = runTest {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)
        val before = DailyTarget(
            date = today, dayTypeId = DayType.TRAINING,
            proteinBlocks = 7, carbBlocks = 5, fatBlocks = 2,
            proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10,
        )
        dao.dailyTargets.value = mapOf(
            yesterday to before.copy(date = yesterday),
            today to before,
        )

        repository.save(
            BlockSizes(proteinGrams = 20, carbGrams = 30, fatGrams = 10),
            listOf(DayTargets(DayType.TRAINING, 8, 6, 2, inputs = null)),
        )

        assertEquals(before.copy(date = yesterday), dao.dailyTargets.value[yesterday])
        assertEquals(
            before.copy(
                proteinBlocks = 8, carbBlocks = 6,
                proteinBlockGrams = 20, carbBlockGrams = 30, fatBlockGrams = 10,
            ),
            dao.dailyTargets.value[today],
        )
    }
}

private class FakeRegimenDao : RegimenDao {
    val regimen = MutableStateFlow<Regimen?>(null)
    val dayTypes = MutableStateFlow<List<DayType>>(emptyList())
    val dailyTargets = MutableStateFlow<Map<LocalDate, DailyTarget>>(emptyMap())

    override fun observeRegimen(): Flow<Regimen?> = regimen
    override fun observeDayTypes(): Flow<List<DayType>> = dayTypes

    override suspend fun upsertRegimen(regimen: Regimen) {
        this.regimen.value = regimen
    }

    override suspend fun upsertDayTypes(dayTypes: List<DayType>) {
        val byId = this.dayTypes.value.associateBy { it.id } + dayTypes.associateBy { it.id }
        this.dayTypes.value = byId.values.sortedBy { it.sortOrder }
    }

    override suspend fun deleteDayTypes(dayTypes: List<DayType>) {
        val removed = dayTypes.map { it.id }.toSet()
        this.dayTypes.value = this.dayTypes.value.filterNot { it.id in removed }
    }

    override suspend fun save(regimen: Regimen, dayTypes: List<DayType>, today: LocalDate) {
        upsertRegimen(regimen)
        upsertDayTypes(dayTypes)
        for (dayType in dayTypes) {
            val target = getTargetSync(today, dayType.id)
            if (target != null) {
                upsertTarget(
                    target.copy(
                        proteinBlocks = dayType.proteinBlocks,
                        carbBlocks = dayType.carbBlocks,
                        fatBlocks = dayType.fatBlocks,
                        proteinBlockGrams = regimen.proteinBlockGrams,
                        carbBlockGrams = regimen.carbBlockGrams,
                        fatBlockGrams = regimen.fatBlockGrams,
                    )
                )
            }
        }
    }

    override suspend fun getTargetSync(date: LocalDate, dayTypeId: String): DailyTarget? =
        dailyTargets.value[date]?.takeIf { it.dayTypeId == dayTypeId }

    override suspend fun upsertTarget(target: DailyTarget) {
        dailyTargets.value = dailyTargets.value + (target.date to target)
    }
}
