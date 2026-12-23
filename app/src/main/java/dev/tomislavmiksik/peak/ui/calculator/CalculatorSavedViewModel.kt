package dev.tomislavmiksik.peak.ui.calculator

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Undo for blocks saved in the calculator, on the screen it returned to. */
@HiltViewModel
class CalculatorSavedViewModel @Inject constructor(
    private val notices: CalculatorNotices,
    private val regimenRepository: RegimenRepository,
) : ViewModel() {
    val pending: StateFlow<SavedBlocks?> = notices.pending

    fun consume(saved: SavedBlocks) = notices.consume(saved)

    fun undo(undo: TargetsUndo, onFailed: () -> Unit) {
        viewModelScope.launch {
            try {
                withContext(NonCancellable) { regimenRepository.undoTargets(undo) }
            } catch (_: SQLException) {
                onFailed()
            }
        }
    }
}
