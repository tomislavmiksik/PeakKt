package dev.tomislavmiksik.peak.ui.calculator

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** Undo for blocks saved in the calculator, on the screen it returned to; from Profile also the goal and About you. */
@HiltViewModel
class CalculatorSavedViewModel @Inject constructor(
    private val notices: CalculatorNotices,
    private val regimenRepository: RegimenRepository,
    private val userRepository: UserRepository,
) : ViewModel() {
    val pending: StateFlow<SavedBlocks?> = notices.pending

    fun consume(saved: SavedBlocks) = notices.consume(saved)

    fun undo(undo: BlocksUndo, onFailed: () -> Unit) {
        viewModelScope.launch {
            try {
                withContext(NonCancellable) {
                    regimenRepository.undoTargets(undo.targets)
                    undo.profile?.let { userRepository.restore(it.user, it.units) }
                }
            } catch (_: SQLException) {
                onFailed()
            } catch (_: IOException) {
                onFailed()
            }
        }
    }
}
