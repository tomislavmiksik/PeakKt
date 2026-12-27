package dev.tomislavmiksik.peak.ui.licenses

import android.util.Log
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.domain.model.AppVersion
import dev.tomislavmiksik.peak.core.domain.model.OpenSourceLibrary
import dev.tomislavmiksik.peak.core.domain.repository.OpenSourceLibraryRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/** Data sources and licenses, the list of libraries and one library's license (TOM-139). */
@HiltViewModel
class LicensesViewModel @Inject constructor(
    private val repository: OpenSourceLibraryRepository,
    version: AppVersion,
) : BaseViewModel<LicensesState, Unit, LicensesAction>(LicensesState(version)) {
    private var loadJob: Job? = null

    init {
        load()
    }

    override fun handleAction(action: LicensesAction) {
        when (action) {
            LicensesAction.Retry -> load()
            is LicensesAction.Loaded -> mutableStateFlow.value = state.copy(libraries = action.libraries)
            LicensesAction.LoadFailed -> mutableStateFlow.value = state.copy(isError = true)
        }
    }

    private fun load() {
        loadJob?.cancel()
        mutableStateFlow.value = state.copy(libraries = null, isError = false)
        loadJob = viewModelScope.launch {
            sendAction(
                try {
                    LicensesAction.Loaded(repository.libraries())
                } catch (e: IOException) {
                    Log.w("Licenses", "Reading the list of libraries failed", e)
                    LicensesAction.LoadFailed
                },
            )
        }
    }
}

/** [libraries] is null until the list is read. */
data class LicensesState(
    val version: AppVersion,
    val libraries: List<OpenSourceLibrary>? = null,
    val isError: Boolean = false,
)

sealed interface LicensesAction {
    data object Retry : LicensesAction
    data class Loaded(val libraries: List<OpenSourceLibrary>) : LicensesAction
    data object LoadFailed : LicensesAction
}
