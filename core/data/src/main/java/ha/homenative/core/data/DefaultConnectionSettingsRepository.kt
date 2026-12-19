package ha.homenative.core.data

import ha.homenative.core.domain.ConnectionSettingsRepository
import ha.homenative.core.domain.ConnectionSettingsStore
import ha.homenative.core.domain.ConnectionUrlSelector
import ha.homenative.core.domain.SsidProvider
import ha.homenative.core.model.ConnectionSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DefaultConnectionSettingsRepository(
    private val store: ConnectionSettingsStore,
    ssidProvider: SsidProvider,
    scope: CoroutineScope,
) : ConnectionSettingsRepository {
    private val mutableSettings = MutableStateFlow(ConnectionSettings())
    private val mutableSelectedUrl = MutableStateFlow<String?>(null)

    override val settings: StateFlow<ConnectionSettings> = mutableSettings.asStateFlow()
    override val selectedUrl: StateFlow<String?> = mutableSelectedUrl.asStateFlow()

    init {
        scope.launch {
            combine(store.settings, ssidProvider.ssid) { settings, ssid -> settings to ssid }
                .collect { (settings, ssid) ->
                    mutableSettings.value = settings
                    mutableSelectedUrl.value = ConnectionUrlSelector.select(settings, ssid)
                }
        }
    }

    override suspend fun update(settings: ConnectionSettings) {
        store.save(settings)
    }
}
