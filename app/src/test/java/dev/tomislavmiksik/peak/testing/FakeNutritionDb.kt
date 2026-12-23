package dev.tomislavmiksik.peak.testing

import dev.tomislavmiksik.peak.core.data.local.Transactor
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogDao
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogWithFood
import dev.tomislavmiksik.peak.core.data.local.dao.FoodDao
import dev.tomislavmiksik.peak.core.data.local.dao.DailyTargetDao
import dev.tomislavmiksik.peak.core.data.local.dao.DateKcal
import dev.tomislavmiksik.peak.core.data.local.dao.DayTotals
import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.dao.SavedMealDao
import dev.tomislavmiksik.peak.core.data.local.dao.WeekScheduleDao
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import dev.tomislavmiksik.peak.core.data.local.entity.FoodSource
import dev.tomislavmiksik.peak.core.data.local.entity.MealWithItems
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMeal
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMealItem
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMealItemWithFood
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate

/** The nutrition tables in memory, behaving like Room for what the repository uses. */
class FakeNutritionDb {
    val logs = MutableStateFlow<List<BlockLog>>(emptyList())
    val foods = MutableStateFlow<List<Food>>(emptyList())
    val meals = MutableStateFlow<List<SavedMeal>>(emptyList())
    val mealItems = MutableStateFlow<List<SavedMealItem>>(emptyList())
    val targets = MutableStateFlow<Map<LocalDate, DailyTarget>>(emptyMap())
    val regimen = MutableStateFlow<Regimen?>(null)
    val dayTypes = MutableStateFlow<List<DayType>>(emptyList())
    val schedule = MutableStateFlow<List<WeekSchedule>>(emptyList())

    /** Set to make every write throw, as a broken database would. */
    var failWrites = false
    private var nextId = 1L

    private fun checkWritable() {
        if (failWrites) throw android.database.sqlite.SQLiteException("disk I/O error")
    }

    val blockLogDao = object : BlockLogDao {
        override suspend fun insert(entry: BlockLog): Long {
            checkWritable()
            // As Room does: a given ID is kept (Undo restores an entry under its old ID).
            val id = if (entry.id != 0L) entry.id else nextId++
            nextId = maxOf(nextId, id + 1)
            logs.value = logs.value + entry.copy(id = id)
            return id
        }

        override suspend fun delete(entry: BlockLog) {
            checkWritable()
            logs.value = logs.value.filterNot { it.id == entry.id }
        }

        override suspend fun update(entry: BlockLog) {
            checkWritable()
            logs.value = logs.value.map { if (it.id == entry.id) entry else it }
        }

        override suspend fun findButtonEntry(date: LocalDate): BlockLog? =
            logs.value.filter { it.date == date && it.quickAdd && it.foodId == null }.minByOrNull { it.id }

        override fun observeEntries(date: LocalDate): Flow<List<BlockLog>> =
            logs.map { all -> all.filter { it.date == date }.sortedBy { it.timestamp } }

        override fun observeEntriesWithFood(date: LocalDate): Flow<List<BlockLogWithFood>> =
            combine(observeEntries(date), foods) { entries, all ->
                entries.map { entry ->
                    val food = all.firstOrNull { it.id == entry.foodId }
                    BlockLogWithFood(entry, food?.name, food?.nameHr)
                }
            }

        override suspend fun getById(id: Long): BlockLog? = logs.value.firstOrNull { it.id == id }

        override suspend fun getAllWithFood(): List<BlockLogWithFood> =
            logs.value.sortedWith(compareBy({ it.date }, { it.timestamp }, { it.id })).map { entry ->
                val food = foods.value.firstOrNull { it.id == entry.foodId }
                BlockLogWithFood(entry, food?.name, food?.nameHr)
            }

        override fun observeLoggedDates(): Flow<List<LocalDate>> = logs.map { all -> all.map { it.date }.distinct() }

        override suspend fun getKcalByDate(from: LocalDate, to: LocalDate): List<DateKcal> =
            logs.value.filter { it.date in from..to }.groupBy { it.date }
                .map { (date, day) -> DateKcal(date, day.sumOf { it.kcal }) }

        override fun observeDayTotals(date: LocalDate): Flow<DayTotals> = observeEntries(date).map { day ->
            DayTotals(day.sumOf { it.proteinG }, day.sumOf { it.carbG }, day.sumOf { it.fatG }, day.sumOf { it.kcal })
        }
    }

    val foodDao = object : FoodDao {
        private var nextFoodId = 1L

        override suspend fun upsert(food: Food) {
            checkWritable()
            foods.value = foods.value.filterNot { it.id == food.id } + food
        }

        override suspend fun delete(food: Food) {
            checkWritable()
            foods.value = foods.value.filterNot { it.id == food.id }
            // As the foreign key does: SET NULL on logged entries.
            logs.value = logs.value.map { if (it.foodId == food.id) it.copy(foodId = null) else it }
            // CASCADE on saved meals.
            mealItems.value = mealItems.value.filterNot { it.foodId == food.id }
        }

        override suspend fun insert(food: Food): Long {
            checkWritable()
            val id = nextFoodId++
            foods.value = foods.value + food.copy(id = id)
            return id
        }

        override suspend fun findBySourceId(source: FoodSource, fdcId: String): Food? =
            foods.value.filter { it.source == source && it.fdcId == fdcId }.minByOrNull { it.id }

        override suspend fun getById(id: Long): Food? = foods.value.firstOrNull { it.id == id }

        override suspend fun findByName(name: String): Food? =
            foods.value.filter { it.name == name }.minByOrNull { it.id }

        override suspend fun findByBarcode(barcode: String): Food? =
            foods.value.filter { it.barcode == barcode }.minByOrNull { it.id }

        override fun observeFavorites(): Flow<List<Food>> = foods.map { all -> all.filter { it.isFavorite } }

        override fun searchByName(query: String): Flow<List<Food>> =
            foods.map { all -> all.filter { it.name.contains(query, ignoreCase = true) } }
    }

    val savedMealDao = object : SavedMealDao {
        private var nextMealId = 1L
        private var nextItemId = 1L

        override suspend fun insertMeal(meal: SavedMeal): Long {
            checkWritable()
            val id = nextMealId++
            meals.value = meals.value + meal.copy(id = id)
            return id
        }

        override suspend fun insertItems(items: List<SavedMealItem>) {
            checkWritable()
            mealItems.value = mealItems.value + items.map { it.copy(id = nextItemId++) }
        }

        override suspend fun updateMeal(meal: SavedMeal) {
            checkWritable()
            meals.value = meals.value.map { if (it.id == meal.id) meal else it }
        }

        override suspend fun deleteItems(mealId: Long) {
            mealItems.value = mealItems.value.filterNot { it.mealId == mealId }
        }

        override suspend fun getMeal(id: Long): SavedMeal? = meals.value.firstOrNull { it.id == id }

        override suspend fun deleteById(id: Long) {
            checkWritable()
            meals.value = meals.value.filterNot { it.id == id }
            deleteItems(id)
        }

        override fun observeMealsWithItemsRaw(): Flow<List<MealWithItems>> =
            combine(meals, mealItems, foods) { meals, items, foods ->
                meals.map { meal ->
                    MealWithItems(
                        meal,
                        items.filter { it.mealId == meal.id }
                            .map { item -> SavedMealItemWithFood(item, foods.firstOrNull { it.id == item.foodId }) },
                    )
                }
            }
    }

    val dailyTargetDao = object : DailyTargetDao {
        override fun observeByDate(date: LocalDate): Flow<DailyTarget?> = targets.map { it[date] }

        override fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DailyTarget>> =
            targets.map { all -> all.values.filter { it.date in from..to }.sortedBy { it.date } }

        override fun observeFirstDate(): Flow<LocalDate?> = targets.map { it.keys.minOrNull() }

        override suspend fun insertIfAbsent(target: DailyTarget) {
            checkWritable()
            if (target.date !in targets.value) targets.value = targets.value + (target.date to target)
        }

        override suspend fun upsert(target: DailyTarget) {
            checkWritable()
            targets.value = targets.value + (target.date to target)
        }
    }

    val regimenDao = object : RegimenDao {
        override fun observeRegimen(): Flow<Regimen?> = regimen
        override suspend fun getRegimen(): Regimen? = regimen.value
        override fun observeDayTypes(): Flow<List<DayType>> = dayTypes
        override suspend fun upsertRegimen(regimen: Regimen) {
            this@FakeNutritionDb.regimen.value = regimen
        }

        override suspend fun upsertDayTypes(dayTypes: List<DayType>) {
            val byId = this@FakeNutritionDb.dayTypes.value.associateBy { it.id } + dayTypes.associateBy { it.id }
            this@FakeNutritionDb.dayTypes.value = byId.values.sortedBy { it.sortOrder }
        }

        override suspend fun deleteDayTypes(dayTypes: List<DayType>) = Unit
        override suspend fun getTargetSync(date: LocalDate, dayTypeId: String): DailyTarget? =
            targets.value[date]?.takeIf { it.dayTypeId == dayTypeId }

        override suspend fun upsertTarget(target: DailyTarget) = dailyTargetDao.upsert(target)
        override suspend fun getDayType(id: String): DayType? = dayTypes.value.firstOrNull { it.id == id }
        override suspend fun moveScheduleTo(from: String, to: String) {
            schedule.value = schedule.value.map { if (it.dayTypeId == from) it.copy(dayTypeId = to) else it }
        }

        override suspend fun deleteDayTypeById(id: String) {
            dayTypes.value = dayTypes.value.filterNot { it.id == id }
            // As the foreign keys do: CASCADE on the schedule, SET NULL on targets.
            schedule.value = schedule.value.filterNot { it.dayTypeId == id }
            targets.value = targets.value.mapValues { (_, t) -> if (t.dayTypeId == id) t.copy(dayTypeId = null) else t }
        }

        override suspend fun getTargetByDate(date: LocalDate): DailyTarget? = targets.value[date]
    }

    val weekScheduleDao = object : WeekScheduleDao {
        override fun observeAll(): Flow<List<WeekSchedule>> = schedule
        override suspend fun set(entry: WeekSchedule) {
            schedule.value = schedule.value.filterNot { it.dayOfWeek == entry.dayOfWeek } + entry
        }

        override suspend fun clear(dayOfWeek: DayOfWeek) {
            schedule.value = schedule.value.filterNot { it.dayOfWeek == dayOfWeek }
        }
    }

    /** Rolls the logs back when the block throws, as a transaction would. */
    val transactor = object : Transactor {
        override suspend fun <T> transaction(block: suspend () -> T): T {
            val before = logs.value
            val foodsBefore = foods.value
            return try {
                block()
            } catch (e: Throwable) {
                logs.value = before
                foods.value = foodsBefore
                throw e
            }
        }
    }

    /** What onboarding stores with the Nutrition flows' targets: Training 4/5/5, Rest 4/4/4. */
    fun onboarded() {
        regimen.value = Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10)
        dayTypes.value = listOf(
            DayType(DayType.TRAINING, null, 4, 5, 5, 1700, null, null, 0),
            DayType(DayType.REST, null, 4, 4, 4, 1500, null, null, 1),
        )
    }
}
