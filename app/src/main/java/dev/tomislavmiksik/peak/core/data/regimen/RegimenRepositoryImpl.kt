package dev.tomislavmiksik.peak.core.data.regimen

import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.dao.WeekScheduleDao
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

class RegimenRepositoryImpl @Inject constructor(
    private val regimenDao: RegimenDao,
    private val weekScheduleDao: WeekScheduleDao,
    private val clock: Clock,
) : RegimenRepository {

    override val blockSizes: Flow<BlockSizes> =
        regimenDao.observeRegimen().map { it?.toBlockSizes() ?: BlockSizes.DEFAULT }

    override val dayTargets: Flow<List<DayTargets>> =
        regimenDao.observeDayTypes().map { rows -> rows.map { it.toDayTargets() } }

    override val schedule: Flow<Map<DayOfWeek, String>> =
        weekScheduleDao.observeAll().map { rows -> rows.associate { it.dayOfWeek to it.dayTypeId } }

    override val lastMealTime: Flow<LocalTime?> =
        regimenDao.observeRegimen().map { regimen ->
            regimen?.lastMealMinutes?.let { LocalTime.of(it / MINUTES_PER_HOUR, it % MINUTES_PER_HOUR) }
        }

    override val targetsChangedOn: Flow<LocalDate?> = regimenDao.observeRegimen().map { it?.targetsChangedOn }

    override suspend fun save(blockSizes: BlockSizes, targets: List<DayTargets>) {
        regimenDao.save(
            regimen = storedRegimen().withSizes(blockSizes),
            dayTypes = targets.mapIndexed { index, it -> it.toEntity(sortOrder = index) },
            // A regimen saved today also rewrites today's target, not past days' (TOM-98).
            today = LocalDate.now(clock),
        )
    }

    override suspend fun saveBlockSizes(blockSizes: BlockSizes) {
        regimenDao.saveBlockSizes(storedRegimen().withSizes(blockSizes), LocalDate.now(clock))
    }

    override suspend fun saveDayType(targets: DayTargets) {
        regimenDao.save(storedRegimen(), listOf(targets).inOrder(), LocalDate.now(clock))
    }

    override suspend fun saveTargets(targets: List<DayTargets>): TargetsUndo? {
        val regimen = storedRegimen()
        val ids = targets.map { it.dayTypeId }
        val before = regimenDao.observeDayTypes().first().filter { it.id in ids }.map { it.toDayTargets() }
        regimenDao.save(regimen, targets.inOrder(), LocalDate.now(clock))
        return TargetsUndo(before, regimen.targetsChangedOn).takeIf { before.size == targets.size }
    }

    override suspend fun undoTargets(undo: TargetsUndo) {
        regimenDao.restore(
            regimen = storedRegimen().copy(targetsChangedOn = undo.changedOn),
            dayTypes = undo.targets.inOrder(),
            today = LocalDate.now(clock),
        )
    }

    /** Stored day types keep their place in the list; new ones go after them. */
    private suspend fun List<DayTargets>.inOrder(): List<DayType> {
        val places = regimenDao.observeDayTypes().first().associate { it.id to it.sortOrder }
        var next = (places.values.maxOrNull() ?: -1) + 1
        return map { it.toEntity(sortOrder = places[it.dayTypeId] ?: next++) }
    }

    override suspend fun deleteDayType(dayTypeId: String) {
        // Training and Rest carry the week plan; they can be changed, never deleted.
        require(dayTypeId != DayType.TRAINING && dayTypeId != DayType.REST) { "Built-in day types stay" }
        regimenDao.deleteDayType(dayTypeId, LocalDate.now(clock))
    }

    override suspend fun saveSchedule(schedule: Map<DayOfWeek, String>) {
        schedule.forEach { (day, dayTypeId) -> weekScheduleDao.set(WeekSchedule(day, dayTypeId)) }
    }

    override suspend fun setLastMealTime(time: LocalTime?) {
        val minutes = time?.let { it.hour * MINUTES_PER_HOUR + it.minute }
        regimenDao.upsertRegimen(storedRegimen().copy(lastMealMinutes = minutes))
    }

    /** The stored row, or the defaults when onboarding's Manual stored none. */
    private suspend fun storedRegimen(): Regimen =
        regimenDao.observeRegimen().first() ?: BlockSizes.DEFAULT.let {
            Regimen(proteinBlockGrams = it.proteinGrams, carbBlockGrams = it.carbGrams, fatBlockGrams = it.fatGrams)
        }

    private companion object {
        const val MINUTES_PER_HOUR = 60
    }
}

private fun Regimen.withSizes(sizes: BlockSizes) = copy(
    proteinBlockGrams = sizes.proteinGrams,
    carbBlockGrams = sizes.carbGrams,
    fatBlockGrams = sizes.fatGrams,
)

private fun Regimen.toBlockSizes() = BlockSizes(
    proteinGrams = proteinBlockGrams,
    carbGrams = carbBlockGrams,
    fatGrams = fatBlockGrams,
)

private fun DayType.toDayTargets(): DayTargets {
    val inputs = if (calcKcal != null && calcProteinGrams != null && calcCarbShare != null) {
        CalculatorInputs(kcal = calcKcal, proteinGrams = calcProteinGrams, carbShare = calcCarbShare)
    } else {
        null
    }
    return DayTargets(
        dayTypeId = id,
        proteinBlocks = proteinBlocks,
        carbBlocks = carbBlocks,
        fatBlocks = fatBlocks,
        inputs = inputs,
        name = name,
    )
}

// Built-in day types have no stored name; the UI names them from strings.
private fun DayTargets.toEntity(sortOrder: Int) = DayType(
    id = dayTypeId,
    name = name.takeUnless { isBuiltIn },
    proteinBlocks = proteinBlocks,
    carbBlocks = carbBlocks,
    fatBlocks = fatBlocks,
    calcKcal = inputs?.kcal,
    calcProteinGrams = inputs?.proteinGrams,
    calcCarbShare = inputs?.carbShare,
    sortOrder = sortOrder,
)
