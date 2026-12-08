package dev.tomislavmiksik.peak.ui.onboarding

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val healthConnectRepository: HealthConnectRepository,
    private val preferencesDataSource: PeakPreferencesDataSource,
) : BaseViewModel<OnboardingState, OnboardingEvent, OnboardingAction>(
    initialState = OnboardingState()
) {

    init {
        checkHealthConnectAvailability()
    }

    override fun handleAction(action: OnboardingAction) {
        when (action) {
            is OnboardingAction.RequestPermissions -> handleRequestPermissions()
            // Whatever was granted, Home takes it from here: it shows the climb or asks again.
            is OnboardingAction.PermissionsResult -> completeOnboarding()
            is OnboardingAction.Internal.HealthConnectAvailable -> handleHealthConnectAvailable(
                action.available
            )
        }
    }

    private fun checkHealthConnectAvailability() {
        viewModelScope.launch {
            val isAvailable = healthConnectRepository.isAvailable()
            sendAction(OnboardingAction.Internal.HealthConnectAvailable(isAvailable))
        }
    }

    private fun handleHealthConnectAvailable(available: Boolean) {
        mutableStateFlow.update {
            it.copy(
                isLoading = false,
                isHealthConnectAvailable = available
            )
        }
    }

    private fun handleRequestPermissions() {
        if (state.isHealthConnectAvailable) {
            sendEvent(OnboardingEvent.LaunchPermissionRequest(healthConnectRepository.getRequiredPermissions()))
        } else {
            // Without Health Connect there's nothing to ask; Home offers to install it.
            completeOnboarding()
        }
    }

    private fun completeOnboarding() {
        viewModelScope.launch {
            preferencesDataSource.setOnboardingCompleted(true)
            sendEvent(OnboardingEvent.NavigateToDashboard)
        }
    }
}

data class OnboardingState(
    val isLoading: Boolean = true,
    val isHealthConnectAvailable: Boolean = false,
    val isPermissionGranted: Boolean = false,
)

sealed class OnboardingEvent {
    data class LaunchPermissionRequest(val permissions: Set<String>) : OnboardingEvent()
    data object NavigateToDashboard : OnboardingEvent()
}

sealed class OnboardingAction {
    data object RequestPermissions : OnboardingAction()
    data class PermissionsResult(val granted: Set<String>) : OnboardingAction()

    sealed class Internal : OnboardingAction() {
        data class HealthConnectAvailable(val available: Boolean) : Internal()
    }
}
