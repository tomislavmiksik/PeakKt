package dev.tomislavmiksik.peak.core.data.local.converters

import androidx.room.TypeConverter
import dev.tomislavmiksik.peak.core.data.local.entity.FoodSource
import java.time.DayOfWeek

/** Converters for the nutrition tables (TOM-98), split out of [Converters]. */
class NutritionConverters {

    // FoodSource
    @TypeConverter
    fun fromFoodSource(source: FoodSource): String = source.name

    @TypeConverter
    fun toFoodSource(name: String): FoodSource = FoodSource.valueOf(name)

    // DayOfWeek, stored as its ISO value (1 = Monday … 7 = Sunday)
    @TypeConverter
    fun fromDayOfWeek(dayOfWeek: DayOfWeek): Int = dayOfWeek.value

    @TypeConverter
    fun toDayOfWeek(value: Int): DayOfWeek = DayOfWeek.of(value)
}
