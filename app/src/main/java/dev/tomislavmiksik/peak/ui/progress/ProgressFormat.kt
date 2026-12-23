package dev.tomislavmiksik.peak.ui.progress

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.units.UnitConverter
import dev.tomislavmiksik.peak.core.units.UnitFormat
import java.math.RoundingMode
import java.text.NumberFormat
import kotlin.math.abs

/** Numbers on Progress: one decimal, halves up, the locale's separator, a true minus sign. */
internal object ProgressFormat {
    private const val MINUS = "−"
    private const val PLUS = "+"

    fun decimal(value: Double): String = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
        roundingMode = RoundingMode.HALF_UP
    }.format(value)

    /** "−3.2", "+0.4", "0.0": the sign of the rounded number. */
    fun signed(value: Double): String {
        val text = decimal(abs(value))
        return when {
            text == decimal(0.0) -> text
            value < 0 -> MINUS + text
            else -> PLUS + text
        }
    }

    fun lengthIn(cm: Double, unit: LengthUnit): Double = if (unit == LengthUnit.CM) cm else UnitConverter.cmToIn(cm)
}

@Composable
internal fun weightText(kg: Double, unit: WeightUnit): String = UnitFormat.weight(kg, unit).asString()

/** A weight change with its sign: "−3.2 kg". */
@Composable
internal fun signedWeightText(kg: Double, unit: WeightUnit): String {
    val number = ProgressFormat.signed(UnitConverter.weightFromKg(kg, unit))
    return stringResource(if (unit == WeightUnit.KG) R.string.unit_weight_kg else R.string.unit_weight_lb, number)
}

@Composable
internal fun lengthText(cm: Double, unit: LengthUnit): String = stringResource(
    if (unit == LengthUnit.CM) R.string.unit_length_cm else R.string.unit_length_in,
    ProgressFormat.decimal(ProgressFormat.lengthIn(cm, unit)),
)

/** A length change with its sign: "−4.0 cm". */
@Composable
internal fun signedLengthText(cm: Double, unit: LengthUnit): String = stringResource(
    if (unit == LengthUnit.CM) R.string.unit_length_cm else R.string.unit_length_in,
    ProgressFormat.signed(ProgressFormat.lengthIn(cm, unit)),
)

@Composable
internal fun percentText(percent: Double): String =
    stringResource(R.string.unit_percent, ProgressFormat.decimal(percent))

@Composable
internal fun lengthName(type: MeasurementType): String = stringResource(
    when (type) {
        MeasurementType.WAIST -> R.string.progress_waist
        MeasurementType.CHEST -> R.string.progress_chest
        MeasurementType.ARMS -> R.string.progress_arms
        else -> R.string.progress_thighs
    },
)

/** A weight already in [unit]: "94.1 kg". */
@Composable
internal fun shownWeightText(value: Double, unit: WeightUnit): String = stringResource(
    if (unit == WeightUnit.KG) R.string.unit_weight_kg else R.string.unit_weight_lb,
    ProgressFormat.decimal(value),
)

/** A change already in [unit], with its sign: "−3.2 kg". */
@Composable
internal fun signedShownWeightText(value: Double, unit: WeightUnit): String = stringResource(
    if (unit == WeightUnit.KG) R.string.unit_weight_kg else R.string.unit_weight_lb,
    ProgressFormat.signed(value),
)
