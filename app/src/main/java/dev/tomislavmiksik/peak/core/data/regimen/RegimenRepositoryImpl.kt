package dev.tomislavmiksik.peak.core.data.regimen

import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class RegimenRepositoryImpl @Inject constructor(
    private val regimenDao: RegimenDao,
    private val clock: Clock,
) : RegimenRepository {

    override val blockSizes: Flow<BlockSizes> =
        regimenDao.observeRegimen().map { it?.toBlockSizes() ?: BlockSizes.DEFAULT }

    override val dayTargets: Flow<List<DayTargets>> =
        regimenDao.observeDayTypes().map { rows -> rows.map { it.toDayTargets() } }

    override suspend fun save(blockSizes: BlockSizes, targets: List<DayTargets>) {
        regimenDao.save(
            regimen = Regimen(
                proteinBlockGrams = blockSizes.proteinGrams,
                carbBlockGrams = blockSizes.carbGrams,
                fatBlockGrams = blockSizes.fatGrams,
            ),
            dayTypes = targets.mapIndexed { index, it -> it.toEntity(sortOrder = index) },
            // A regimen saved today also rewrites today's target, not past days' (TOM-98).
            today = LocalDate.now(clock),
        )
    }
}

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
    )
}

// Built-in day types have no stored name; the UI names them from strings.
private fun DayTargets.toEntity(sortOrder: Int) = DayType(
    id = dayTypeId,
    name = null,
    proteinBlocks = proteinBlocks,
    carbBlocks = carbBlocks,
    fatBlocks = fatBlocks,
    calcKcal = inputs?.kcal,
    calcProteinGrams = inputs?.proteinGrams,
    calcCarbShare = inputs?.carbShare,
    sortOrder = sortOrder,
)
