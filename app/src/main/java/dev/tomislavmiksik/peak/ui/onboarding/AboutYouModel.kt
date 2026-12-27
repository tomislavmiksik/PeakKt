package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.energy.BodyProfile
import dev.tomislavmiksik.peak.core.domain.energy.EnergyCalculator
import dev.tomislavmiksik.peak.core.domain.energy.EnergyResult
import dev.tomislavmiksik.peak.core.domain.energy.MaintenanceHistory
import dev.tomislavmiksik.peak.core.domain.energy.Sex
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal

/** A field on About you that can be out of range. */
enum class AboutYouField { Age, Height, Weight, BodyFat }

/**
 * About you's ranges (TOM-122): age 16–100, height 120–230 cm, weight 35–300 kg, body fat
 * 3–60 %. Values are typed as text with a dot or a comma.
 */
object AboutYouValidation {
    val AGE = 16..100
    val HEIGHT_CM = 120.0..230.0
    val WEIGHT_KG = 35.0..300.0
    val BODY_FAT_PERCENT = 3.0..60.0

    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

    fun age(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in AGE }
    fun heightCm(text: String): Double? = parse(text)?.takeIf { it in HEIGHT_CM }
    fun weightKg(text: String): Double? = parse(text)?.takeIf { it in WEIGHT_KG }
    fun bodyFat(text: String): Double? = parse(text)?.takeIf { it in BODY_FAT_PERCENT }

    /** True when [text] is typed but out of range or not a number: the field shows its message. */
    fun isError(field: AboutYouField, text: String): Boolean {
        if (text.isBlank()) return false
        return when (field) {
            AboutYouField.Age -> age(text) == null
            AboutYouField.Height -> heightCm(text) == null
            AboutYouField.Weight -> weightKg(text) == null
            AboutYouField.BodyFat -> bodyFat(text) == null
        }
    }
}

/**
 * About you's answers as typed. [heightFromHealthConnect], [weightFromHealthConnect] and
 * [bodyFatFromHealthConnect] are the values Health Connect gave, so the "From Health Connect"
 * note shows while the field still holds them; [prefilledWeightKg] is what the field started with
 * (Health Connect or Peak's latest weigh-in), so an unchanged weight isn't saved again as a weigh-in.
 */
data class AboutYouInputs(
    val sex: Gender? = null,
    val age: String = "",
    val height: String = "",
    val weight: String = "",
    val bodyFat: String = "",
    val activity: ActivityLevel? = null,
    val isBodyFatOpen: Boolean = false,
    val hasHealthConnect: Boolean = false,
    val heightFromHealthConnect: String? = null,
    val weightFromHealthConnect: String? = null,
    val bodyFatFromHealthConnect: String? = null,
    val prefilledWeightKg: Double? = null,
) {
    fun isError(field: AboutYouField): Boolean = AboutYouValidation.isError(field, text(field))

    fun text(field: AboutYouField): String = when (field) {
        AboutYouField.Age -> age
        AboutYouField.Height -> height
        AboutYouField.Weight -> weight
        AboutYouField.BodyFat -> bodyFat
    }

    val isHeightFromHealthConnect: Boolean get() = heightFromHealthConnect != null && height == heightFromHealthConnect
    val isWeightFromHealthConnect: Boolean get() = weightFromHealthConnect != null && weight == weightFromHealthConnect
    val isBodyFatFromHealthConnect: Boolean
        get() = bodyFatFromHealthConnect != null && bodyFat == bodyFatFromHealthConnect

    /** The engine's inputs, or null until sex, age, height, weight and activity are valid. */
    val profile: BodyProfile?
        get() {
            val sex = when (sex) {
                Gender.MALE -> Sex.MALE
                Gender.FEMALE -> Sex.FEMALE
                Gender.OTHER -> Sex.OTHER
                null -> return null
            }
            val bodyFat = if (bodyFat.isBlank()) null else AboutYouValidation.bodyFat(bodyFat) ?: return null
            return BodyProfile(
                sex = sex,
                age = AboutYouValidation.age(age) ?: return null,
                heightCm = AboutYouValidation.heightCm(height) ?: return null,
                weightKg = AboutYouValidation.weightKg(weight) ?: return null,
                activity = activity ?: return null,
                bodyFatPercent = bodyFat,
            )
        }

    val canGoOn: Boolean get() = profile != null

    /** These answers, with the empty ones taken from [prefill], and [prefill]'s sources. */
    fun withPrefill(prefill: AboutYouInputs) = copy(
        sex = sex ?: prefill.sex,
        age = age.ifBlank { prefill.age },
        height = height.ifBlank { prefill.height },
        weight = weight.ifBlank { prefill.weight },
        bodyFat = bodyFat.ifBlank { prefill.bodyFat },
        activity = activity ?: prefill.activity,
        hasHealthConnect = prefill.hasHealthConnect,
        heightFromHealthConnect = prefill.heightFromHealthConnect,
        weightFromHealthConnect = prefill.weightFromHealthConnect,
        bodyFatFromHealthConnect = prefill.bodyFatFromHealthConnect,
        prefilledWeightKg = prefill.prefilledWeightKg,
    )
}

/**
 * Your goal: the goal picked (none at first), each goal's pace, the "Why" sheet, and the
 * person's own daily kcal as typed ([ownKcal] null: Peak's estimate, change 0022).
 */
data class GoalInputs(
    val goal: WeightGoal? = null,
    val paces: Map<WeightGoal, GoalPace> = mapOf(
        WeightGoal.LOSE to GoalPace.KG_0_5,
        WeightGoal.GAIN to GoalPace.KG_0_25,
    ),
    val isWhyOpen: Boolean = false,
    val ownKcal: String? = null,
) {
    fun pace(goal: WeightGoal): GoalPace? = paces[goal]

    val isOwn: Boolean get() = ownKcal != null

    /** The own number's problem, if any: empty or above [OWN_KCAL_MAX]. */
    val ownKcalError: OwnKcalError?
        get() {
            val text = ownKcal ?: return null
            val kcal = text.toIntOrNull() ?: return OwnKcalError.Empty
            return if (kcal > OWN_KCAL_MAX) OwnKcalError.TooHigh else null
        }

    /** The own number when it can be used; below the floor the engine raises it. */
    val ownKcalValue: Int? get() = ownKcal?.toIntOrNull()?.takeIf { it <= OWN_KCAL_MAX }

    companion object {
        const val OWN_KCAL_MAX = 6000

        /** The goal, pace and own number saved for [user]; onboarding's start without one (TOM-125). */
        fun of(user: User): GoalInputs {
            val goal = user.weightGoal ?: return GoalInputs()
            val pace = user.weightGoalPace
            val paces = GoalInputs().paces
            return GoalInputs(
                goal = goal,
                paces = if (pace == null) paces else paces + (goal to pace),
                ownKcal = user.goalKcal?.takeIf { user.goalKcalIsOwn }?.toString(),
            )
        }
    }
}

enum class OwnKcalError { Empty, TooHigh }

/**
 * Each goal's result for [profile] at its chosen pace: the three cards' numbers. [history] is what
 * maintenance can be measured from; onboarding has none (TOM-157).
 */
fun resultsFor(
    profile: BodyProfile,
    goals: GoalInputs,
    history: MaintenanceHistory? = null,
): Map<WeightGoal, EnergyResult> =
    WeightGoal.entries.associateWith { EnergyCalculator.calculate(profile, it, goals.pace(it), history) }

/** Shows a stored number without a trailing ".0": 94.1 stays "94.1", 186.0 becomes "186". */
internal fun Double.toFieldText(): String {
    val rounded = Math.round(this * 10) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}
