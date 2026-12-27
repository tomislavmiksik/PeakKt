package dev.tomislavmiksik.peak.testing

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import dev.tomislavmiksik.peak.core.data.local.dao.UserDao
import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BodyAccess
import dev.tomislavmiksik.peak.core.domain.model.HEALTH_CONNECT_TYPES
import dev.tomislavmiksik.peak.core.domain.model.HealthBodyRecord
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.core.domain.model.MeasurementSaveResult
import dev.tomislavmiksik.peak.core.domain.model.MeasurementUndo
import dev.tomislavmiksik.peak.core.domain.model.MeasurementValues
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.EnergyProfile
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.GoalChoice
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.ProfileDetails
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Health Connect whose answers each test sets; "steps" stands in for the steps permission. */
class FakeHealthConnectRepository : HealthConnectRepository {
    var available = true
    var status: suspend () -> HealthConnectStatus = { HealthConnectStatus.Connected }
    var snapshot: suspend () -> HealthSnapshot = { HealthSnapshot() }
    var sessions: suspend () -> List<ExerciseSession> = { emptyList() }
    var snapshotCalls = 0
    var stepsByDate: Map<LocalDate, Long> = emptyMap()

    override suspend fun isAvailable() = available
    override fun getRequiredPermissions() = setOf("steps")
    override suspend fun getStatus() = status()
    override fun isConnected(granted: Set<String>) = "steps" in granted
    override suspend fun getTodaySnapshot(): HealthSnapshot {
        snapshotCalls++
        return snapshot()
    }

    override suspend fun getStepsForDate(date: LocalDate) = 0L
    override suspend fun getStepsForDateRange(startDate: LocalDate, endDate: LocalDate) =
        stepsByDate.filterKeys { it in startDate..endDate }

    override suspend fun getExerciseSessions(startDate: LocalDate, endDate: LocalDate) = sessions()
    override suspend fun getActiveCaloriesForDate(date: LocalDate) = 0L
    override suspend fun getActiveCaloriesForDateRange(startDate: LocalDate, endDate: LocalDate) =
        emptyMap<LocalDate, Long>()

    /** The newest height, in cm; null also stands for a read that failed. */
    var heightCm: suspend () -> Double? = { null }
    override suspend fun latestHeightCm() = heightCm()

    //region Weight and body fat: records in memory, as Health Connect keeps them
    var access = BodyAccess(read = HEALTH_CONNECT_TYPES, write = HEALTH_CONNECT_TYPES, history = true)
    val records = mutableListOf<HealthBodyRecord>()
    /** Set to make reads throw, as an unreachable Health Connect would. */
    var failReads = false
    var failWrites = false
    var readSince: Instant? = null
    private var nextRecordId = 1
    private val clientIds = mutableMapOf<String, String>()

    override suspend fun bodyAccess() = access

    override suspend fun readBodyRecords(type: MeasurementType, since: Instant?): List<HealthBodyRecord> {
        if (failReads) throw java.io.IOException("Health Connect unreachable")
        readSince = since
        return records.filter { it.type == type && (since == null || !it.time.isBefore(since)) }
    }

    override suspend fun writeBodyRecord(
        type: MeasurementType,
        value: Double,
        time: Instant,
        clientRecordId: String,
        version: Long,
    ): String {
        if (failWrites || type !in access.write) throw SecurityException("write refused")
        val id = clientIds.getOrPut(clientRecordId) { "hc-${nextRecordId++}" }
        records.removeAll { it.id == id }
        records += HealthBodyRecord(id, type, value, time, "peak", fromPeak = true)
        return id
    }

    override suspend fun deleteBodyRecord(type: MeasurementType, clientRecordId: String) {
        val id = clientIds.remove(clientRecordId) ?: return
        records.removeAll { it.id == id }
    }

    /** A record another app wrote. */
    fun addOtherApp(id: String, type: MeasurementType, value: Double, time: Instant) {
        records += HealthBodyRecord(id, type, value, time, "com.scale", fromPeak = false)
    }
    //endregion
}

class FakeMeasurementRepository : MeasurementRepository {
    val stored = MutableStateFlow<List<Measurement>>(emptyList())
    var weights: List<Measurement>
        get() = stored.value
        set(value) {
            stored.value = value
        }
    var syncCalls = 0
    var failSync = false
    var failSave = false
    var saveResult: HealthConnectWrite = HealthConnectWrite.Written
    val saved = mutableListOf<MeasurementValues>()
    val undone = mutableListOf<MeasurementUndo>()

    override val measurements: Flow<List<Measurement>> = stored
    override suspend fun getMeasurementData(type: MeasurementType) =
        weights.filter { it.type == type }

    override suspend fun saveToday(values: MeasurementValues): MeasurementSaveResult {
        if (failSave) throw android.database.sqlite.SQLiteException("disk full")
        saved += values
        savedOn += null
        return MeasurementSaveResult(MeasurementUndo(LocalDate.EPOCH, values.mapValues { null }), saveResult)
    }

    /** The day each save in [saved] was for; null for [saveToday]. */
    val savedOn = mutableListOf<LocalDate?>()

    override suspend fun saveOn(date: LocalDate, values: MeasurementValues): MeasurementSaveResult {
        if (failSave) throw android.database.sqlite.SQLiteException("disk full")
        saved += values
        savedOn += date
        return MeasurementSaveResult(MeasurementUndo(date, values.mapValues { null }), saveResult)
    }

    override suspend fun deleteLength(date: LocalDate, type: MeasurementType): MeasurementUndo {
        if (failSave) throw android.database.sqlite.SQLiteException("disk full")
        val old = stored.value.firstOrNull { it.date == date && it.type == type }
        stored.value = stored.value.filter { it != old }
        return MeasurementUndo(date, mapOf(type to old))
    }

    override suspend fun undo(undo: MeasurementUndo) {
        undone += undo
    }

    override suspend fun sync() {
        syncCalls++
        if (failSync) throw java.io.IOException("Health Connect unreachable")
    }

    val imported = mutableListOf<dev.tomislavmiksik.peak.core.domain.model.HevyImportPlan>()
    var importResult: HealthConnectWrite = HealthConnectWrite.NotNeeded
    var failImport = false

    override suspend fun measurementsBetween(from: LocalDate, to: LocalDate) =
        stored.value.filter { it.date in from..to }

    override suspend fun importHevy(
        plan: dev.tomislavmiksik.peak.core.domain.model.HevyImportPlan,
    ): dev.tomislavmiksik.peak.core.domain.model.HevyImportResult {
        if (failImport) throw android.database.sqlite.SQLiteException("disk full")
        imported += plan
        return dev.tomislavmiksik.peak.core.domain.model.HevyImportResult(importResult)
    }
}

/** Regimen kept in memory; set [failSaves] to make saving throw as a broken database would. */
class FakeRegimenRepository(sizes: BlockSizes = BlockSizes.DEFAULT) : RegimenRepository {
    private val storedSizes = MutableStateFlow(sizes)
    val storedTargets = MutableStateFlow<List<DayTargets>>(emptyList())
    val storedSchedule = MutableStateFlow<Map<DayOfWeek, String>>(emptyMap())
    val storedLastMeal = MutableStateFlow<LocalTime?>(null)
    var failSaves = false

    /** Set to make reading the day types throw, as a broken database would. */
    var failReads = false

    override val blockSizes: Flow<BlockSizes> = storedSizes
    override val dayTargets: Flow<List<DayTargets>> = storedTargets.onStart {
        if (failReads) throw android.database.sqlite.SQLiteException("disk I/O error")
    }
    override val schedule: Flow<Map<DayOfWeek, String>> = storedSchedule
    override val lastMealTime: Flow<LocalTime?> = storedLastMeal
    val storedChangedOn = MutableStateFlow<LocalDate?>(null)
    override val targetsChangedOn: Flow<LocalDate?> = storedChangedOn

    /** Each call to [saveTargets]. */
    val savedTargets = mutableListOf<List<DayTargets>>()

    override suspend fun saveTargets(targets: List<DayTargets>): TargetsUndo? {
        checkWritable()
        savedTargets += targets
        val ids = targets.map { it.dayTypeId }
        val before = storedTargets.value.filter { it.dayTypeId in ids }
        targets.forEach { saveDayType(it) }
        return TargetsUndo(before, storedChangedOn.value).takeIf { before.size == targets.size }
    }

    override suspend fun undoTargets(undo: TargetsUndo) {
        undo.targets.forEach { saveDayType(it) }
        storedChangedOn.value = undo.changedOn
    }

    private fun checkWritable() {
        if (failSaves) throw android.database.sqlite.SQLiteException("disk I/O error")
    }

    override suspend fun save(blockSizes: BlockSizes, targets: List<DayTargets>) {
        checkWritable()
        storedSizes.value = blockSizes
        storedTargets.value = targets
    }

    override suspend fun saveBlockSizes(blockSizes: BlockSizes) {
        checkWritable()
        storedSizes.value = blockSizes
    }

    override suspend fun saveDayType(targets: DayTargets) {
        checkWritable()
        val current = storedTargets.value
        storedTargets.value = if (current.any { it.dayTypeId == targets.dayTypeId }) {
            current.map { if (it.dayTypeId == targets.dayTypeId) targets else it }
        } else {
            current + targets
        }
    }

    override suspend fun deleteDayType(dayTypeId: String) {
        checkWritable()
        storedTargets.value = storedTargets.value.filterNot { it.dayTypeId == dayTypeId }
        storedSchedule.value = storedSchedule.value.mapValues { (_, id) -> if (id == dayTypeId) "rest" else id }
    }

    override suspend fun saveSchedule(schedule: Map<DayOfWeek, String>) {
        checkWritable()
        storedSchedule.value = storedSchedule.value + schedule
    }

    override suspend fun setLastMealTime(time: LocalTime?) {
        checkWritable()
        storedLastMeal.value = time
    }
}

class FakeUserRepository : UserRepository {
    /** The saved user; tests set it directly or through the setters. */
    val storedUser = MutableStateFlow(User())
    override val user: Flow<User> = storedUser

    /** The unit settings; tests set them directly or through the setters. */
    val storedUnits = MutableStateFlow(Units())
    override val units: Flow<Units> = storedUnits

    /** Set to make every write fail as a full disk would. */
    var failWrites = false

    private fun checkWritable() {
        if (failWrites) throw android.database.sqlite.SQLiteException("disk full")
    }

    override suspend fun setWeightUnit(unit: WeightUnit) {
        checkWritable()
        storedUnits.value = storedUnits.value.copy(weight = unit)
    }

    override suspend fun setLengthUnit(unit: LengthUnit) {
        checkWritable()
        storedUnits.value = storedUnits.value.copy(length = unit)
    }

    override suspend fun setDistanceUnit(unit: DistanceUnit) {
        checkWritable()
        storedUnits.value = storedUnits.value.copy(distance = unit)
    }

    override suspend fun saveProfile(details: ProfileDetails) {
        checkWritable()
        storedUser.value = storedUser.value.copy(
            name = details.name?.trim()?.takeIf(String::isNotEmpty),
            height = details.heightCm,
            birthDate = details.birthYear?.let { LocalDate.of(it, 1, 1) },
            gender = details.sex,
        )
    }

    override suspend fun saveEnergyProfile(profile: EnergyProfile) {
        checkWritable()
        storedUser.value = storedUser.value.copy(
            gender = profile.sex,
            birthDate = LocalDate.of(profile.birthYear, 1, 1),
            height = profile.heightCm,
            activityLevel = profile.activity,
            bodyFatPercent = profile.bodyFatPercent,
            weightGoal = profile.goal,
            weightGoalPace = profile.pace,
            goalKcal = profile.goalKcal,
            goalKcalIsOwn = profile.isOwnKcal,
        )
    }

    override suspend fun saveGoal(choice: GoalChoice) {
        checkWritable()
        storedUser.value = storedUser.value.copy(
            weightGoal = choice.goal,
            weightGoalPace = choice.pace,
            goalKcal = choice.kcal,
            goalKcalIsOwn = choice.isOwnKcal,
        )
    }

    override suspend fun setStepGoal(steps: Int) {
        checkWritable()
        storedUser.value = storedUser.value.copy(goalSteps = steps)
    }

    override suspend fun setCardioGoalMinutesWeekly(minutes: Int) {
        checkWritable()
        storedUser.value = storedUser.value.copy(goalCardioMinutesWeekly = minutes)
    }

    override suspend fun setGoalWeightKg(kg: Double) {
        checkWritable()
        storedUser.value = storedUser.value.copy(goalWeightKg = kg)
    }

    override suspend fun restore(user: User, units: Units) {
        checkWritable()
        storedUser.value = user
        storedUnits.value = units
    }
}

/** The user table in memory: one row, or none until something is saved. */
class FakeUserDao : UserDao {
    val stored = MutableStateFlow<User?>(null)
    override fun getUser(): Flow<User?> = stored
    override suspend fun getUserSync(): User? = stored.value
    override suspend fun upsert(user: User) {
        stored.value = user
    }
}

/** A clock that only moves when a test sets [now]. */
class MutableClock(var now: Instant, private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = MutableClock(now, zone)
    override fun instant(): Instant = now
}

class InMemoryDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        transform(state.value).also { state.value = it }
}

/** Today's nutrition as a test sets it; no midnight timer, so runTest can finish. */
class FakeNutritionRepository : dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository {
    val day = MutableStateFlow<dev.tomislavmiksik.peak.core.domain.model.NutritionDay?>(null)
    override val today = day.filterNotNull()
    override fun day(date: LocalDate) = day.filterNotNull()
    override val loggedDates = MutableStateFlow<Set<LocalDate>>(emptySet())

    /** Each date's logged kcal; [failReads] makes reading it throw, as a broken database would. */
    var kcalByDay: Map<LocalDate, Double> = emptyMap()
    var failReads = false
    override suspend fun loggedKcal(from: LocalDate, to: LocalDate): Map<LocalDate, Double> {
        if (failReads) throw android.database.sqlite.SQLiteException("disk I/O error")
        return kcalByDay.filterKeys { it in from..to }
    }

    override suspend fun adjustButtons(
        date: LocalDate,
        macro: dev.tomislavmiksik.peak.core.domain.model.Macro,
        blocks: Double,
    ): dev.tomislavmiksik.peak.core.domain.model.ButtonUndo? = null

    override suspend fun undo(undo: dev.tomislavmiksik.peak.core.domain.model.ButtonUndo) = Unit
    override suspend fun setDayType(date: LocalDate, dayTypeId: String) = Unit
    override suspend fun addFood(
        date: LocalDate,
        food: dev.tomislavmiksik.peak.core.domain.model.FoodItem,
        grams: Double,
    ): dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo = error("Not used by these tests")

    override suspend fun removeFood(entryId: Long): dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo? = null
    override suspend fun undoAddFood(undo: dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo) = Unit
    override suspend fun restoreFood(undo: dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo) = Unit

    override suspend fun logMeal(
        date: LocalDate,
        meal: dev.tomislavmiksik.peak.core.domain.model.Meal,
    ): dev.tomislavmiksik.peak.core.domain.model.MealLogUndo? = null

    override suspend fun undoLogMeal(undo: dev.tomislavmiksik.peak.core.domain.model.MealLogUndo) = Unit

    /** The food log imports saved, with the food IDs they were given. */
    val foodImports =
        mutableListOf<Pair<dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan, Map<String, Long>>>()

    override suspend fun importFoodLog(
        plan: dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan,
        foodIds: Map<String, Long>,
    ) {
        foodImports += plan to foodIds
    }
}
