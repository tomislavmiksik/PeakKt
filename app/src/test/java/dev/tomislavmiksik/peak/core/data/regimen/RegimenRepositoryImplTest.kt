package dev.tomislavmiksik.peak.core.data.regimen

import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RegimenRepositoryImplTest {

    private val dao = FakeRegimenDao()
    private val repository = RegimenRepositoryImpl(dao)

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
}

private class FakeRegimenDao : RegimenDao {
    val regimen = MutableStateFlow<Regimen?>(null)
    val dayTypes = MutableStateFlow<List<DayType>>(emptyList())

    override fun observeRegimen(): Flow<Regimen?> = regimen
    override fun observeDayTypes(): Flow<List<DayType>> = dayTypes

    override suspend fun upsertRegimen(regimen: Regimen) {
        this.regimen.value = regimen
    }

    override suspend fun upsertDayTypes(dayTypes: List<DayType>) {
        val byId = this.dayTypes.value.associateBy { it.id } + dayTypes.associateBy { it.id }
        this.dayTypes.value = byId.values.sortedBy { it.sortOrder }
    }
}
