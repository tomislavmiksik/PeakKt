package dev.tomislavmiksik.peak.ui.onboarding

import android.database.SQLException
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * What About you starts from: the profile's answers, the newest weight and body fat from Health
 * Connect or Peak, and Health Connect's height when Peak has none (TOM-140). Used by onboarding and by
 * the calculator opened from Profile (TOM-125).
 */
class AboutYouPrefill @Inject constructor(
    private val healthConnectRepository: HealthConnectRepository,
    private val measurementRepository: MeasurementRepository,
    private val clock: Clock,
) {

    /**
     * [current] with its empty answers filled in. Without Health Connect, Peak's own copies are used.
     * A failed read of Peak's data leaves the answer empty, or throws with [failOnErrors].
     */
    suspend fun read(current: AboutYouInputs, user: User?, failOnErrors: Boolean): AboutYouInputs {
        val connected = syncHealthConnect(waitAtMost = SYNC_TIMEOUT_MS.takeIf { failOnErrors })
        val latestWeight = latest(MeasurementType.WEIGHT, failOnErrors)
        val latestBodyFat = latest(MeasurementType.BODY_FAT, failOnErrors)
        val weight = latestWeight?.value?.toDouble()
        val age = user?.birthDate?.let { LocalDate.now(clock).year - it.year }?.takeIf { it in AboutYouValidation.AGE }
        val bodyFat = latestBodyFat?.value?.toDouble() ?: user?.bodyFatPercent
        val healthHeight = if (user?.height == null) healthConnectHeight() else null
        return current.copy(
            sex = current.sex ?: user?.gender,
            age = current.age.ifBlank { age?.toString().orEmpty() },
            height = current.height.ifBlank { user?.height?.toFieldText() ?: healthHeight.orEmpty() },
            weight = current.weight.ifBlank { weight?.toFieldText().orEmpty() },
            bodyFat = current.bodyFat.ifBlank { bodyFat?.toFieldText().orEmpty() },
            activity = current.activity ?: user?.activityLevel,
            hasHealthConnect = connected,
            // Another app's record is marked "From Health Connect".
            heightFromHealthConnect = healthHeight,
            weightFromHealthConnect = latestWeight.fromOtherApp(),
            bodyFatFromHealthConnect = latestBodyFat.fromOtherApp(),
            prefilledWeightKg = weight?.let { AboutYouValidation.parse(it.toFieldText()) },
        )
    }

    /**
     * Copies Health Connect's weight and body fat into Peak (TOM-104's sync), and says whether Peak is
     * connected. It never fails: Peak's own copies are still there.
     */
    @Suppress("TooGenericExceptionCaught") // Health Connect throws a mix of exception types.
    private suspend fun syncHealthConnect(waitAtMost: Long?): Boolean {
        val connected = try {
            healthConnectRepository.getStatus() == HealthConnectStatus.Connected
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (connected) {
            try {
                if (waitAtMost == null) {
                    measurementRepository.sync()
                } else {
                    withTimeoutOrNull(waitAtMost) { measurementRepository.sync() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // About you starts from Peak's copies.
            }
        }
        return connected
    }

    /**
     * Peak's newest weigh-in or body fat entry, its own or copied from Health Connect, by Progress's
     * rule: the latest wins, and Health Connect wins a tie.
     */
    private suspend fun latest(type: MeasurementType, failOnErrors: Boolean): Measurement? = try {
        WeightTrend.latest(measurementRepository.getMeasurementData(type), type)
    } catch (e: SQLException) {
        if (failOnErrors) throw e
        null
    }

    /** Health Connect's height as About you shows it, if it is in the field's range. */
    private suspend fun healthConnectHeight(): String? =
        withTimeoutOrNull(SYNC_TIMEOUT_MS) { healthConnectRepository.latestHeightCm() }
            ?.toFieldText()?.takeIf { AboutYouValidation.heightCm(it) != null }

    private fun Measurement?.fromOtherApp(): String? =
        this?.takeIf { it.sourceApp != null }?.value?.toDouble()?.toFieldText()

    private companion object {
        /** A slow Health Connect doesn't keep the calculator from opening. */
        const val SYNC_TIMEOUT_MS = 5_000L
    }
}
