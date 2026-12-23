package dev.tomislavmiksik.peak.core.data.nutrition

import dev.tomislavmiksik.peak.core.data.food.localIdOf
import dev.tomislavmiksik.peak.core.data.local.Transactor
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogDao
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogWithFood
import dev.tomislavmiksik.peak.core.data.local.dao.FoodDao
import dev.tomislavmiksik.peak.core.data.local.dao.DailyTargetDao
import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.dao.WeekScheduleDao
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.DayTypePlanner
import dev.tomislavmiksik.peak.core.domain.FoodMath
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BlockTargets
import dev.tomislavmiksik.peak.core.domain.model.ButtonEntry
import dev.tomislavmiksik.peak.core.domain.model.ButtonUndo
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan
import dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo
import dev.tomislavmiksik.peak.core.domain.model.LoggedFood
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealLogUndo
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.max

// One DAO per table it reads or writes, plus the transaction, the clock and nothing else.
@Suppress("LongParameterList")
class NutritionRepositoryImpl @Inject constructor(
    private val blockLogDao: BlockLogDao,
    private val foodDao: FoodDao,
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
    override val today: Flow<NutritionDay> = dates.flatMapLatest(::day)

    override val loggedDates: Flow<Set<LocalDate>> = blockLogDao.observeLoggedDates().map { it.toSet() }

    override suspend fun loggedKcal(from: LocalDate, to: LocalDate): Map<LocalDate, Double> =
        blockLogDao.getKcalByDate(from, to).associate { it.date to it.kcal }

    override fun day(date: LocalDate): Flow<NutritionDay> {
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val stored = combine(
            dailyTargetDao.observeRange(monday, date),
            regimenDao.observeDayTypes(),
            weekScheduleDao.observeAll(),
            dailyTargetDao.observeFirstDate(),
        ) { week, dayTypes, schedule, firstDay -> StoredWeek(week, dayTypes, schedule, firstDay) }

        @OptIn(ExperimentalCoroutinesApi::class)
        val withTarget = stored.transformLatest { current ->
            val target = current.week.firstOrNull { it.date == date }
            val plan = current.plan(date)
            val planned = if (target == null) current.plannedTarget(date, plan, blockSizes()) else null
            when {
                // The first read of today stores its target; the insert brings us back here.
                planned != null && date >= LocalDate.now(clock) -> dailyTargetDao.insertIfAbsent(planned)
                // A past day only shows the plan's target until something is logged on it (TOM-152).
                planned != null -> emit(planned to plan)
                else -> emit(target to plan)
            }
        }

        return combine(withTarget, blockLogDao.observeEntriesWithFood(date)) { (target, plan), rows ->
            val entries = rows.map { it.entry }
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
                eatenKcal = entries.sumOf { it.kcal },
                foods = rows.filter { it.entry.isFoodEntry }.map { it.toLoggedFood() },
            )
        }
    }

    override suspend fun adjustButtons(date: LocalDate, macro: Macro, blocks: Double): ButtonUndo? =
        transactor.transaction {
            storePlannedTarget(date)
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

    override suspend fun addFood(date: LocalDate, food: FoodItem, grams: Double): FoodLogUndo =
        transactor.transaction {
            storePlannedTarget(date)
            val foodId = foodDao.localIdOf(food)
            val macros = FoodMath.macros(food, grams)
            val entry = BlockLog(
                date = date,
                timestamp = clock.instant(),
                proteinG = macros.protein,
                carbG = macros.carb,
                fatG = macros.fat,
                foodId = foodId,
                foodGrams = grams,
                quickAdd = false,
                kcal = FoodMath.kcal(food, grams),
            )
            val id = blockLogDao.insert(entry)
            entry.copy(id = id).toUndo(food.name, food.nameHr)
        }

    override suspend fun removeFood(entryId: Long): FoodLogUndo? = transactor.transaction {
        val entry = blockLogDao.getById(entryId) ?: return@transaction null
        val food = entry.foodId?.let { foodDao.getById(it) }
        blockLogDao.delete(entry)
        entry.toUndo(food?.name.orEmpty(), food?.nameHr)
    }

    override suspend fun undoAddFood(undo: FoodLogUndo) {
        blockLogDao.getById(undo.entryId)?.let { blockLogDao.delete(it) }
    }

    override suspend fun restoreFood(undo: FoodLogUndo) {
        transactor.transaction {
            if (blockLogDao.getById(undo.entryId) != null) return@transaction
            // The food may have been deleted meanwhile; the entry keeps its grams either way.
            val foodId = undo.foodId?.takeIf { foodDao.getById(it) != null }
            blockLogDao.insert(
                BlockLog(
                    id = undo.entryId,
                    date = undo.date,
                    timestamp = undo.at,
                    proteinG = undo.macros.protein,
                    carbG = undo.macros.carb,
                    fatG = undo.macros.fat,
                    foodId = foodId,
                    foodGrams = undo.grams,
                    quickAdd = false,
                    kcal = undo.kcal,
                ),
            )
        }
    }

    override suspend fun logMeal(date: LocalDate, meal: Meal): MealLogUndo? {
        if (meal.items.isEmpty()) return null
        return transactor.transaction {
            storePlannedTarget(date)
            val now = clock.instant()
            val ids = meal.items.map { item ->
                blockLogDao.insert(
                    BlockLog(
                        date = date,
                        timestamp = now,
                        proteinG = item.macros.protein,
                        carbG = item.macros.carb,
                        fatG = item.macros.fat,
                        foodId = foodDao.localIdOf(item.food),
                        foodGrams = item.grams,
                        quickAdd = false,
                        kcal = item.kcal,
                    ),
                )
            }
            val sizes = dailyTargetDao.observeByDate(date).first()?.toBlockTargets()?.sizes ?: blockSizes()
            MealLogUndo(ids, meal.name, meal.kcal, meal.macros, sizes)
        }
    }

    override suspend fun undoLogMeal(undo: MealLogUndo) {
        transactor.transaction {
            undo.entryIds.forEach { id -> blockLogDao.getById(id)?.let { blockLogDao.delete(it) } }
        }
    }

    override suspend fun importFoodLog(plan: FoodLogImportPlan, foodIds: Map<String, Long>) {
        transactor.transaction {
            plan.days.forEach { (date, rows) ->
                if (plan.replace) blockLogDao.observeEntries(date).first().forEach { blockLogDao.delete(it) }
                storePlannedTarget(date)
                val (foods, quick) = rows.partition { row -> row.isFood && row.food in foodIds }
                foods.forEach { row ->
                    blockLogDao.insert(
                        BlockLog(
                            date = date,
                            timestamp = date.atTime(row.time).atZone(clock.zone).toInstant(),
                            proteinG = row.macros.protein,
                            carbG = row.macros.carb,
                            fatG = row.macros.fat,
                            foodId = foodIds.getValue(row.food.orEmpty()),
                            foodGrams = row.grams,
                            quickAdd = false,
                            kcal = row.kcal,
                        ),
                    )
                }
                // Nutrition keeps one quick add a day, the one its buttons change.
                if (quick.isNotEmpty()) {
                    val existing = blockLogDao.findButtonEntry(date)
                    val sum = BlockLog(
                        date = date,
                        timestamp = date.atTime(quick.maxOf { it.time }).atZone(clock.zone).toInstant(),
                        proteinG = quick.sumOf { it.macros.protein } + (existing?.proteinG ?: 0.0),
                        carbG = quick.sumOf { it.macros.carb } + (existing?.carbG ?: 0.0),
                        fatG = quick.sumOf { it.macros.fat } + (existing?.fatG ?: 0.0),
                        quickAdd = true,
                        kcal = quick.sumOf { it.kcal } + (existing?.kcal ?: 0.0),
                    )
                    if (existing == null) blockLogDao.insert(sum) else blockLogDao.update(sum.copy(id = existing.id))
                }
            }
        }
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
                    kcal = BlockCalculator.entryKcal(grams),
                ),
            )

            else -> blockLogDao.update(
                entry.copy(
                    timestamp = now,
                    proteinG = grams.protein,
                    carbG = grams.carb,
                    fatG = grams.fat,
                    kcal = BlockCalculator.entryKcal(grams),
                ),
            )
        }
    }

    /** Stores the plan's target for a date that has none yet, so a logged past day keeps it. */
    private suspend fun storePlannedTarget(date: LocalDate) {
        if (dailyTargetDao.observeByDate(date).first() != null) return
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val week = StoredWeek(
            week = dailyTargetDao.observeRange(monday, date).first(),
            dayTypes = regimenDao.observeDayTypes().first(),
            schedule = weekScheduleDao.observeAll().first(),
            firstDay = dailyTargetDao.observeFirstDate().first(),
        )
        week.plannedTarget(date, week.plan(date), blockSizes())?.let { dailyTargetDao.insertIfAbsent(it) }
    }

    private suspend fun blockSizes(): BlockSizes =
        regimenDao.observeRegimen().first()?.toBlockSizes() ?: BlockSizes.DEFAULT
}

private data class StoredWeek(
    val week: List<DailyTarget>,
    val dayTypes: List<DayType>,
    val schedule: List<WeekSchedule>,
    val firstDay: LocalDate?,
) {
    fun plan(date: LocalDate): DayTypePlanner.PlannedDay = DayTypePlanner.plan(
        date = date,
        schedule = schedule.associate { it.dayOfWeek to it.dayTypeId },
        earlierDays = week.filter { it.date < date }.associate { it.date to it.dayTypeId },
        firstDay = firstDay,
    )

    /** The target the plan gives [date], or null without day types. */
    fun plannedTarget(date: LocalDate, plan: DayTypePlanner.PlannedDay, sizes: BlockSizes): DailyTarget? {
        val dayType = dayTypes.firstOrNull { it.id == plan.dayTypeId } ?: dayTypes.firstOrNull()
        return dayType?.targetFor(date, sizes)
    }
}

private val BlockLog.isButtonEntry: Boolean get() = quickAdd && foodId == null

/** Logged from a food (its link may be gone if the food was deleted; the grams stay). */
private val BlockLog.isFoodEntry: Boolean get() = !quickAdd && foodGrams != null

private fun BlockLogWithFood.toLoggedFood() = LoggedFood(
    entryId = entry.id,
    name = foodName.orEmpty(),
    nameHr = foodNameHr,
    grams = entry.foodGrams ?: 0.0,
    kcal = entry.kcal,
    macros = entry.grams,
    at = entry.timestamp,
)

private fun BlockLog.toUndo(name: String, nameHr: String?) = FoodLogUndo(
    entryId = id,
    date = date,
    foodId = foodId,
    name = name,
    nameHr = nameHr,
    grams = foodGrams ?: 0.0,
    kcal = kcal,
    macros = grams,
    at = timestamp,
)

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

