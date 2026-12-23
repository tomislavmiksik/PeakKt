package dev.tomislavmiksik.peak.ui.calculator

import android.database.SQLException
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.onboarding.DayInputs
import dev.tomislavmiksik.peak.ui.onboarding.toTargets
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * After a new goal is saved from Profile, offers blocks that fit it (TOM-125). The goal is already
 * saved; keeping the current blocks changes nothing more.
 */
@HiltViewModel
class BlockOfferViewModel @Inject constructor(
    private val regimenRepository: RegimenRepository,
    private val userRepository: UserRepository,
    private val preferences: PeakPreferencesDataSource,
    private val notices: CalculatorNotices,
) : BaseViewModel<BlockOffer?, BlockOfferEvent, BlockOfferAction>(initialState = null) {

    init {
        viewModelScope.launch {
            notices.goal.filterNotNull().collect { saved ->
                notices.consume(saved)
                loadOffer(saved)
            }
        }
    }

    override fun handleAction(action: BlockOfferAction) {
        when (action) {
            BlockOfferAction.Keep -> if (state?.isSaving != true) mutableStateFlow.value = null
            BlockOfferAction.Update -> updateBlocks()
            is BlockOfferAction.Internal.Loaded -> mutableStateFlow.value = action.offer
            BlockOfferAction.Internal.Saved -> mutableStateFlow.value = null
            BlockOfferAction.Internal.SaveFailed ->
                mutableStateFlow.value = state?.copy(isSaving = false, saveFailed = true)
        }
    }

    private suspend fun loadOffer(saved: SavedGoal) {
        try {
            val user = userRepository.user.first()
            val offer = user.goalKcal?.let { kcal ->
                BlockOffer.of(
                    goalKcal = kcal,
                    isOwnKcal = user.goalKcalIsOwn,
                    sizes = regimenRepository.blockSizes.first(),
                    stored = regimenRepository.dayTargets.first(),
                    inGrams = preferences.trackingFlow.first() == NutritionTracking.Macros,
                    before = saved.before,
                )
            }
            sendAction(BlockOfferAction.Internal.Loaded(offer))
        } catch (_: SQLException) {
            sendEvent(BlockOfferEvent.ShowLoadFailed)
        } catch (_: IOException) {
            sendEvent(BlockOfferEvent.ShowLoadFailed)
        }
    }

    private fun updateBlocks() {
        val offer = state ?: return
        if (offer.isSaving) return
        mutableStateFlow.value = offer.copy(isSaving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                withContext(NonCancellable) {
                    val undo = regimenRepository.saveTargets(offer.days.map { it.suggested })
                    notices.post(SavedBlocks(undo?.let { BlocksUndo(it, offer.before) }, offer.inGrams))
                }
                sendAction(BlockOfferAction.Internal.Saved)
            } catch (_: SQLException) {
                sendAction(BlockOfferAction.Internal.SaveFailed)
            }
        }
    }
}

/** One day type in the offer; [now] is null when it has no blocks yet. */
data class OfferedDay(val day: BuiltInDayType, val now: DayTargets?, val suggested: DayTargets)

/** The offer sheet: blocks that fit the new goal next to the current ones. */
data class BlockOffer(
    val goalKcal: Int,
    val isOwnKcal: Boolean,
    val sizes: BlockSizes,
    val days: List<OfferedDay>,
    val inGrams: Boolean,
    val before: ProfileBefore,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    companion object {
        /**
         * The offer for [goalKcal], or null when both day types already have the suggested blocks. In
         * Calories and macros, days count down from their saved calories, so those have to match too.
         */
        @Suppress("LongParameterList") // What the sheet shows, read by the ViewModel.
        fun of(
            goalKcal: Int,
            isOwnKcal: Boolean,
            sizes: BlockSizes,
            stored: List<DayTargets>,
            inGrams: Boolean,
            before: ProfileBefore,
        ): BlockOffer? {
            val days = BuiltInDayType.entries.map { day ->
                OfferedDay(
                    day = day,
                    now = stored.firstOrNull { it.dayTypeId == day.id },
                    suggested = DayInputs(kcal = goalKcal.toString()).toTargets(day, sizes),
                )
            }
            val fits = days.all { (_, now, suggested) ->
                now != null && now.hasSameBlocksAs(suggested) &&
                    (!inGrams || now.kcal(sizes) == suggested.kcal(sizes))
            }
            return BlockOffer(goalKcal, isOwnKcal, sizes, days, inGrams, before).takeUnless { fits }
        }
    }
}

sealed interface BlockOfferEvent {
    data object ShowLoadFailed : BlockOfferEvent
}

sealed interface BlockOfferAction {
    data object Update : BlockOfferAction

    /** Keep current blocks, or the sheet closed. */
    data object Keep : BlockOfferAction

    sealed interface Internal : BlockOfferAction {
        data class Loaded(val offer: BlockOffer?) : Internal
        data object Saved : Internal
        data object SaveFailed : Internal
    }
}
