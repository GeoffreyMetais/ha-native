package ha.homenative.core.domain

import ha.homenative.core.model.ConnectionSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ConnectionSettingsRepository {
    val settings: StateFlow<ConnectionSettings>
    val selectedUrl: StateFlow<String?>

    suspend fun update(settings: ConnectionSettings)
}

interface ConnectionSettingsStore {
    val settings: Flow<ConnectionSettings>

    suspend fun save(settings: ConnectionSettings)
}

interface SsidProvider {
    val ssid: Flow<String?>
}

object ConnectionUrlSelector {
    fun select(
        settings: ConnectionSettings,
        currentSsid: String?,
    ): String? {
        val normalizedSsid = currentSsid?.trim()?.removeSurrounding("\"")
        val localMatches =
            !normalizedSsid.isNullOrBlank() &&
                !settings.localSsid.isNullOrBlank() &&
                normalizedSsid == settings.localSsid?.trim()?.removeSurrounding("\"")
        return if (localMatches) {
            settings.localUrl?.takeIf { it.isNotBlank() }
        } else {
            settings.externalUrl?.takeIf { it.isNotBlank() }
        }
    }
}
