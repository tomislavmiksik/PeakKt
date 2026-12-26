package dev.tomislavmiksik.peak.ui.progress

import androidx.compose.runtime.Immutable
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.MeasurementValues
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.units.UnitConverter
import dev.tomislavmiksik.peak.ui.progress.photos.PhotoProblem
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

/** The fields of the New measurement sheet, top to bottom. */
enum class MeasurementField(val type: MeasurementType) {
    Weight(MeasurementType.WEIGHT),
    BodyFat(MeasurementType.BODY_FAT),
    Waist(MeasurementType.WAIST),
    Chest(MeasurementType.CHEST),
    Arm(MeasurementType.ARMS),
    Thigh(MeasurementType.THIGHS),
}

/** The open New measurement sheet: what was typed, in the person's units. */
@Immutable
data class MeasurementDraft(
    val units: Units,
    val texts: Map<MeasurementField, String> = emptyMap(),
    /** The latest weigh-in, for the hint and the stepper's start. */
    val lastWeightKg: Double? = null,
    val lastBodyFatPercent: Double? = null,
    val lastLengthsCm: Map<MeasurementType, Double> = emptyMap(),
    /** The field the sheet focuses first: weight, or waist from Add measurements. */
    val focus: MeasurementField = MeasurementField.Weight,
    val isSaving: Boolean = false,
    /** The day New measurement saves to; null while a history changes one entry. */
    val date: LocalDate? = null,
    /** The day New measurement opened on. */
    val openedOn: LocalDate? = null,
    /** Photos to save on [date] with the numbers, each a draft in Peak's storage (TOM-166). */
    val photos: Map<PhotoAngle, File> = emptyMap(),
    /** Why the last photo isn't there. */
    val photoProblem: PhotoProblem? = null,
) {
    fun text(field: MeasurementField): String = texts[field].orEmpty()

    val errors: Set<MeasurementField> get() = MeasurementForm.errors(this)

    private val hasEntries: Boolean get() = photos.isNotEmpty() || texts.values.any { it.isNotBlank() }

    val canSave: Boolean get() = !isSaving && errors.isEmpty() && hasEntries

    /** Whether New measurement, which opens empty, would lose something by closing. The hints don't count. */
    val isChanged: Boolean get() = hasEntries || date != openedOn

    /** What the sheet needs to come back after Android ended Peak: the hints are worked out again. */
    fun saved(): String = Json.encodeToString(
        SavedDraft(
            texts = texts,
            focus = focus,
            date = date?.toString(),
            openedOn = openedOn?.toString(),
            photos = photos.mapValues { it.value.path },
            weight = units.weight,
            length = units.length,
        ),
    )

    companion object {
        fun restored(json: String): MeasurementDraft = Json.decodeFromString<SavedDraft>(json).run {
            MeasurementDraft(
                units = Units(weight, length),
                texts = texts,
                focus = focus,
                date = date?.let(LocalDate::parse),
                openedOn = openedOn?.let(LocalDate::parse),
                photos = photos.mapValues { File(it.value) },
            )
        }
    }
}

@Serializable
private data class SavedDraft(
    val texts: Map<MeasurementField, String>,
    val focus: MeasurementField,
    val date: String?,
    /** Not in a sheet saved by a version before change 0060. */
    val openedOn: String? = date,
    val photos: Map<PhotoAngle, String>,
    val weight: WeightUnit,
    val length: LengthUnit,
)

/** Ranges, parsing and the weight stepper of the New measurement sheet (TOM-104). */
object MeasurementForm {
    private val WEIGHT_KG = 30.0..300.0
    private val WEIGHT_LB = 66.0..661.0
    private val BODY_FAT = 3.0..60.0
    private val LENGTH_CM = 10.0..250.0
    private val LENGTH_IN = 4.0..98.0
    private const val STEP_KG = 0.1
    private const val STEP_LB = 0.2
    private const val START_KG = 70.0

    /** A typed number, with a decimal point or comma; null when it isn't one. */
    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

    /** The accepted range of [field] in the unit it is typed in. */
    fun range(field: MeasurementField, units: Units): ClosedFloatingPointRange<Double> = when (field) {
        MeasurementField.Weight -> if (units.weight == WeightUnit.KG) WEIGHT_KG else WEIGHT_LB
        MeasurementField.BodyFat -> BODY_FAT
        else -> if (units.length == LengthUnit.CM) LENGTH_CM else LENGTH_IN
    }

    /** Fields with text that isn't a number in range; empty fields are left out, not errors. */
    fun errors(draft: MeasurementDraft): Set<MeasurementField> =
        draft.texts.filter { (field, text) ->
            text.isNotBlank() && parse(text)?.let { it in range(field, draft.units) } != true
        }.keys

    /** The filled-in fields in metric (kg, %, cm), ready to store. */
    fun values(draft: MeasurementDraft): MeasurementValues =
        draft.texts.mapNotNull { (field, text) ->
            val value = parse(text) ?: return@mapNotNull null
            field.type to when (field) {
                MeasurementField.Weight -> UnitConverter.weightToKg(value, draft.units.weight)
                MeasurementField.BodyFat -> value
                else -> if (draft.units.length == LengthUnit.CM) value else UnitConverter.inToCm(value)
            }
        }.toMap()

    /**
     * The weight after a − ([direction] −1) or + (+1) tap: from what is typed, or, when nothing
     * is, the latest weigh-in (else 70 kg) without a step, so the first tap fills the field.
     */
    fun adjustWeight(draft: MeasurementDraft, direction: Int, locale: Locale = Locale.getDefault()): String {
        val unit = draft.units.weight
        val step = if (unit == WeightUnit.KG) STEP_KG else STEP_LB
        val typed = parse(draft.text(MeasurementField.Weight))
        val next = if (typed == null) {
            UnitConverter.weightFromKg(draft.lastWeightKg ?: START_KG, unit)
        } else {
            typed + direction * step
        }
        val range = range(MeasurementField.Weight, draft.units)
        return format(next.coerceIn(range.start, range.endInclusive), locale)
    }

    /** One decimal, no grouping, in [locale]'s decimal separator. */
    fun format(value: Double, locale: Locale = Locale.getDefault()): String =
        NumberFormat.getNumberInstance(locale).apply {
            isGroupingUsed = false
            minimumFractionDigits = 1
            maximumFractionDigits = 1
            roundingMode = RoundingMode.HALF_UP
        }.format(value)
}
