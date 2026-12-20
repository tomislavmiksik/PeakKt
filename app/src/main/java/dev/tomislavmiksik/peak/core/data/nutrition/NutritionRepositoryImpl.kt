package dev.tomislavmiksik.peak.core.data.nutrition

import dev.tomislavmiksik.peak.core.data.local.Transactor
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogDao
import dev.tomislavmiksik.peak.core.data.local.dao.DailyTargetDao
import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.dao.WeekScheduleDao
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.domain.DayTypePlanner
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BlockTargets
import dev.tomislavmiksik.peak.core.domain.model.ButtonEntry
import dev.tomislavmiksik.peak.core.domain.model.ButtonUndo
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.max

class NutritionRepositoryImpl @Inject constructor(
    private val blockLogDao: BlockLogDao,
    private val dailyTargetDao: DailyTargetDao,
    private val regimenDao: RegimenDao,
    private val weekScheduleDao: WeekScheduleDao,
    private val transactor: Transactor,
    private val clock: Clock,
) : NutritionRepository {

    /** Today's date, then the next one each local midnight. */
    private val dates: Flow<LocalDate> = flow {
        while (true) {
            val now = clock.instant().atZone(clock.zone)
            emit(now.toLocalDate())
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(clock.zone)
            delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1))
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override val today: Flow<NutritionDay> = dates.flatMapLatest(::observeDay)

    private fun observeDay(date: LocalDate): Flow<NutritionDay> {
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val stored = combine(
            dailyTargetDao.observeRange(monday, date),
            regimenDao.observeDayTypes(),
            weekScheduleDao.observeAll(),
            dailyTargetDao.observeFirstDate(),
        ) { week, dayTypes, schedule, firstDay -> StoredWeek(week, dayTypes, schedule, firstDay) }

        @OptIn(ExperimentalCoroutinesApi::class)
        val withTarget = stored.transformLatest { current ->
            val (week, dayTypes, schedule) = current
            val target = week.firstOrNull { it.date == date }
            val plan = DayTypePlanner.plan(
                date = date,
                schedule = schedule.associate { it.dayOfWeek to it.dayTypeId },
                earlierDays = week.filter { it.date < date }.associate { it.date to it.dayTypeId },
                firstDay = current.firstDay,
            )
            if (target == null && dayTypes.isNotEmpty()) {
                // The first read of the day stores its target; the insert brings us back here.
                val dayType = dayTypes.firstOrNull { it.id == plan.dayTypeId } ?: dayTypes.first()
                dailyTargetDao.insertIfAbsent(dayType.targetFor(date, blockSizes()))
            } else {
                emit(target to plan)
            }
        }

        return combine(withTarget, blockLogDao.observeEntries(date)) { (target, plan), entries ->
            val buttons = entries.firstOrNull { it.isButtonEntry }
            NutritionDay(
                date = date,
                dayTypeId = target?.dayTypeId,
                targets = target?.toBlockTargets(),
                eaten = MacroGrams(
                    protein = entries.sumOf { it.proteinG },
                    carb = entries.sumOf { it.carbG },
                    fat = entries.sumOf { it.fatG },
                ),
                buttons = buttons?.let { ButtonEntry(it.grams, it.timestamp) },
                // Only while today keeps the moved training: switching it to Rest drops the notice.
                movedFrom = plan.movedFrom.takeIf { target?.dayTypeId == plan.dayTypeId },
            )
        }
    }

    override suspend fun adjustButtons(date: LocalDate, macro: Macro, blocks: Double): ButtonUndo? =
        transactor.transaction {
            val sizes = dailyTargetDao.observeByDate(date).first()?.toBlockTargets()?.sizes ?: blockSizes()
            val gramsPerBlock = BlockTargets(0, 0, 0, sizes).gramsPerBlock(macro)
            val entry = blockLogDao.findButtonEntry(date)
            val before = entry?.grams ?: MacroGrams.ZERO
            val after = before.with(macro, max(0.0, before[macro] + blocks * gramsPerBlock))
            when {
                after == before -> null
                else -> {
                    write(date, entry, after)
                    ButtonUndo(date, previous = entry?.grams)
                }
            }
        }

    override suspend fun undo(undo: ButtonUndo) {
        transactor.transaction {
            write(undo.date, blockLogDao.findButtonEntry(undo.date), undo.previous ?: MacroGrams.ZERO)
        }
    }

    override suspend fun setDayType(date: LocalDate, dayTypeId: String) {
        val dayType = regimenDao.observeDayTypes().first().firstOrNull { it.id == dayTypeId } ?: return
        dailyTargetDao.upsert(dayType.targetFor(date, blockSizes()))
    }

    /** Stores [grams] as the date's button entry; all zero removes it. */
    private suspend fun write(date: LocalDate, entry: BlockLog?, grams: MacroGrams) {
        val now = clock.instant()
        when {
            grams.isZero -> entry?.let { blockLogDao.delete(it) }
            entry == null -> blockLogDao.insert(
                BlockLog(
                    date = date,
                    timestamp = now,
                    proteinG = grams.protein,
                    carbG = grams.carb,
                    fatG = grams.fat,
                    quickAdd = true,
                ),
            )

            else -> blockLogDao.update(
                entry.copy(timestamp = now, proteinG = grams.protein, carbG = grams.carb, fatG = grams.fat),
            )
        }
    }

    private suspend fun blockSizes(): BlockSizes =
        regimenDao.observeRegimen().first()?.toBlockSizes() ?: BlockSizes.DEFAULT
}

private data class StoredWeek(
    val week: List<DailyTarget>,
    val dayTypes: List<DayType>,
    val schedule: List<WeekSchedule>,
    val firstDay: LocalDate?,
)

private val BlockLog.isButtonEntry: Boolean get() = quickAdd && foodId == null

private val BlockLog.grams: MacroGrams get() = MacroGrams(proteinG, carbG, fatG)

private fun Regimen.toBlockSizes() = BlockSizes(proteinBlockGrams, carbBlockGrams, fatBlockGrams)

private fun DayType.targetFor(date: LocalDate, sizes: BlockSizes) = DailyTarget(
    date = date,
    dayTypeId = id,
    proteinBlocks = proteinBlocks,
    carbBlocks = carbBlocks,
    fatBlocks = fatBlocks,
    proteinBlockGrams = sizes.proteinGrams,
    carbBlockGrams = sizes.carbGrams,
    fatBlockGrams = sizes.fatGrams,
    kcal = calcKcal,
)

private fun DailyTarget.toBlockTargets() = BlockTargets(
    protein = proteinBlocks,
    carb = carbBlocks,
    fat = fatBlocks,
    sizes = BlockSizes(proteinBlockGrams, carbBlockGrams, fatBlockGrams),
    kcal = kcal,
)

