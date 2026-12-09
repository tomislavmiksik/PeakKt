package dev.tomislavmiksik.peak.ui.platform.rootnav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.ui.placeholder.PlaceholderKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootNavViewModel @Inject constructor(
    private val preferencesDataSource: PeakPreferencesDataSource
) : ViewModel() {

    private val _rootNavState = MutableStateFlow<RootNavState>(RootNavState.Loading)
    val rootNavState: StateFlow<RootNavState> = _rootNavState.asStateFlow()

    init {
        observeOnboardingState()
    }

    private fun observeOnboardingState() {
        viewModelScope.launch {
            preferencesDataSource.onboardingCompletedFlow.collect { completed ->
                _rootNavState.value = if (completed) {
                    RootNavState.Main
                } else {
                    RootNavState.Onboarding
                }
            }
        }
    }

    private val _openOnStart = MutableStateFlow<PlaceholderKind?>(null)

    /** A screen to open on top of Home once, right after onboarding (Manual opens My regimen). */
    val openOnStart: StateFlow<PlaceholderKind?> = _openOnStart.asStateFlow()

    fun onOnboardingComplete(openOnStart: PlaceholderKind? = null) {
        _openOnStart.value = openOnStart
        _rootNavState.value = RootNavState.Main
    }

    fun onOpenedOnStart() {
        _openOnStart.value = null
    }
}
