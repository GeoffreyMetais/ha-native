package ha.homenative.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.domain.OnboardingRepository
import ha.homenative.core.model.ConnectionCredentials
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val url: String = "",
    val token: String = "",
    val isTesting: Boolean = false,
    val error: ConnectionError? = null,
    val success: Boolean = false,
)

class OnboardingViewModel(
    private val repository: OnboardingRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = mutableState.asStateFlow()

    fun onUrlChange(url: String) {
        mutableState.update { it.copy(url = url, error = null, success = false) }
    }

    fun onTokenChange(token: String) {
        mutableState.update { it.copy(token = token, error = null, success = false) }
    }

    fun testConnection() {
        if (mutableState.value.isTesting) return
        val url = mutableState.value.url.trim()
        val token = mutableState.value.token.trim()
        if (url.isEmpty()) {
            mutableState.update { it.copy(error = ConnectionError.InvalidUrl) }
            return
        }
        if (token.isEmpty()) {
            mutableState.update { it.copy(error = ConnectionError.Authentication) }
            return
        }
        mutableState.update { it.copy(isTesting = true, error = null, success = false) }
        viewModelScope.launch {
            try {
                repository.onboard(ConnectionCredentials(url, token))
                mutableState.update { it.copy(isTesting = false, success = true) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: HomeAssistantException) {
                mutableState.update { it.copy(isTesting = false, error = error.error) }
            } catch (error: Exception) {
                mutableState.update {
                    it.copy(isTesting = false, error = ConnectionError.Unknown)
                }
            }
        }
    }
}
