package dev.tomislavmiksik.peak.core.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import dev.tomislavmiksik.peak.core.data.local.converters.Converters
import dev.tomislavmiksik.peak.core.data.local.converters.EnergyConverters
import dev.tomislavmiksik.peak.core.data.local.converters.NutritionConverters
import dev.tomislavmiksik.peak.core.data.local.dao.BarcodeLinkDao
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogDao
import dev.tomislavmiksik.peak.core.data.local.dao.DailyTargetDao
import dev.tomislavmiksik.peak.core.data.local.dao.FoodDao
import dev.tomislavmiksik.peak.core.data.local.dao.HealthSnapshotDao
import dev.tomislavmiksik.peak.core.data.local.dao.MeasurementDao
import dev.tomislavmiksik.peak.core.data.local.dao.ProgressPhotoDao
import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.dao.SavedMealDao
import dev.tomislavmiksik.peak.core.data.local.dao.UserDao
import dev.tomislavmiksik.peak.core.data.local.dao.WeekScheduleDao
import dev.tomislavmiksik.peak.core.data.local.entity.BarcodeLink
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.ProgressPhoto
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMeal
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMealItem
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule

@Database(
    entities = [
        HealthSnapshot::class,
        User::class,
        ProgressPhoto::class,
        Measurement::class,
        Regimen::class,
        DayType::class,
        Food::class,
        BlockLog::class,
        SavedMeal::class,
        SavedMealItem::class,
        WeekSchedule::class,
        DailyTarget::class,
        BarcodeLink::class,
    ],
    version = 13,
    exportSchema = true,
    autoMigrations = [
        // Only adds the regimen and day_type tables (TOM-111).
        AutoMigration(from = 3, to = 4),
        // Only adds the nutrition tables (TOM-98).
        AutoMigration(from = 4, to = 5),
        // Only adds regimen.lastMealMinutes, nullable (TOM-105).
        AutoMigration(from = 5, to = 6),
        // Only adds user.goalWeightKg (nullable) and user.goalCardioMinutesWeekly (default 120) (TOM-114).
        AutoMigration(from = 6, to = 7),
        // Only adds nullable user columns for About you and Your goal, and daily_target.kcal (TOM-121).
        AutoMigration(from = 7, to = 8),
        // Adds block_log.kcal, filled for existing entries, and food.nameHr (TOM-116).
        AutoMigration(from = 8, to = 9, spec = Migration8To9::class),
        // Only adds barcode_link (change 0019).
        AutoMigration(from = 9, to = 10),
        // Only adds regimen.targetsChangedOn, nullable (TOM-125).
        AutoMigration(from = 10, to = 11),
        // Only adds user.goalKcalIsOwn, false (TOM-125).
        AutoMigration(from = 11, to = 12),
        // Adds saved_meal's slot and day types, and saved_meal_item.kcal, filled from the foods (TOM-117).
        AutoMigration(from = 12, to = 13, spec = Migration12To13::class),
    ],
)
@TypeConverters(
    Converters::class,
    NutritionConverters::class,
    EnergyConverters::class,
)
abstract class PeakDatabase : RoomDatabase() {
    abstract fun healthSnapshotDao(): HealthSnapshotDao
    abstract fun userDao(): UserDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun progressPhotoDao(): ProgressPhotoDao
    abstract fun regimenDao(): RegimenDao
    abstract fun foodDao(): FoodDao
    abstract fun blockLogDao(): BlockLogDao
    abstract fun savedMealDao(): SavedMealDao
    abstract fun weekScheduleDao(): WeekScheduleDao
    abstract fun dailyTargetDao(): DailyTargetDao
    abstract fun barcodeLinkDao(): BarcodeLinkDao

}
