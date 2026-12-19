package ha.homenative.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.ConnectionSettingsRepository
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.domain.OAuth2Repository
import ha.homenative.core.domain.ThemeRepository
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.ConnectionSettings
import ha.homenative.core.model.HaThemeConfig
import ha.homenative.core.model.OAuth2Authorization
import ha.homenative.core.model.OAuth2Config
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OAuth2UiState(
    val authorizationUrl: String? = null,
    val isLoading: Boolean = false,
    val error: ConnectionError? = null,
    val success: Boolean = false,
)

class SettingsViewModel(
    private val themeRepository: ThemeRepository,
    private val oauth2Repository: OAuth2Repository? = null,
    private val connectionSettingsRepository: ConnectionSettingsRepository? = null,
) : ViewModel() {
    val config: StateFlow<HaThemeConfig?> = themeRepository.config
    val mode: StateFlow<AppThemeMode> = themeRepository.mode
    val connectionSettings: StateFlow<ConnectionSettings> =
        connectionSettingsRepository?.settings ?: MutableStateFlow(ConnectionSettings()).asStateFlow()
    val selectedConnectionUrl: StateFlow<String?> =
        connectionSettingsRepository?.selectedUrl ?: MutableStateFlow<String?>(null).asStateFlow()
    private val mutableOauthState = MutableStateFlow(OAuth2UiState())
    val oauthState: StateFlow<OAuth2UiState> = mutableOauthState.asStateFlow()
    private var pendingOAuth: Pair<OAuth2Config, OAuth2Authorization>? = null

    fun setMode(mode: AppThemeMode) {
        viewModelScope.launch {
            themeRepository.setMode(mode)
        }
    }

    fun refreshThemes() {
        viewModelScope.launch {
            themeRepository.refresh()
        }
    }

    fun startOAuth(config: OAuth2Config) {
        val repository = oauth2Repository ?: return
        mutableOauthState.update { it.copy(isLoading = true, error = null, success = false) }
        viewModelScope.launch {
            try {
                val authorization = repository.start(config)
                pendingOAuth = config to authorization
                mutableOauthState.update {
                    it.copy(authorizationUrl = authorization.url, isLoading = false)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableOauthState.update { it.copy(isLoading = false, error = error.oauthError()) }
            }
        }
    }

    fun onAuthorizationLaunched() {
        mutableOauthState.update { it.copy(authorizationUrl = null) }
    }

    fun completeOAuth(
        code: String,
        callbackState: String,
    ) {
        val repository = oauth2Repository ?: return
        val pending = pendingOAuth
        if (pending == null) {
            mutableOauthState.update { it.copy(error = ConnectionError.Authentication) }
            return
        }
        mutableOauthState.update { it.copy(isLoading = true, error = null, success = false) }
        viewModelScope.launch {
            try {
                repository.complete(pending.first, pending.second, code, callbackState)
                pendingOAuth = null
                mutableOauthState.update { it.copy(isLoading = false, success = true) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableOauthState.update { it.copy(isLoading = false, error = error.oauthError()) }
            }
        }
    }

    fun refreshOAuth(config: OAuth2Config) {
        val repository = oauth2Repository ?: return
        mutableOauthState.update { it.copy(isLoading = true, error = null, success = false) }
        viewModelScope.launch {
            try {
                repository.refresh(config)
                mutableOauthState.update { it.copy(isLoading = false, success = true) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableOauthState.update { it.copy(isLoading = false, error = error.oauthError()) }
            }
        }
    }

    fun saveConnectionSettings(settings: ConnectionSettings) {
        val repository = connectionSettingsRepository ?: return
        viewModelScope.launch {
            repository.update(settings)
        }
    }

    private fun Exception.oauthError(): ConnectionError = if (this is HomeAssistantException) error else ConnectionError.Unknown
}
