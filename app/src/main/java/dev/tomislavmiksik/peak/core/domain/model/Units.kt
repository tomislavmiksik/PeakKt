package dev.tomislavmiksik.peak.core.domain.model

interface Unit

enum class WeightUnit : Unit {
    KG,
    LBS;
}

/** Height and other body lengths. `IN` shows heights as feet and inches. */
enum class LengthUnit : Unit {
    CM,
    IN
}

enum class DistanceUnit : Unit {
    KM,
    MI
}

enum class PercentUnit : Unit {
    PERCENT
}

/** The person's unit settings, each chosen on its own. Data is always stored in metric. */
data class Units(
    val weight: WeightUnit = WeightUnit.KG,
    val length: LengthUnit = LengthUnit.CM,
    val distance: DistanceUnit = DistanceUnit.KM,
)
