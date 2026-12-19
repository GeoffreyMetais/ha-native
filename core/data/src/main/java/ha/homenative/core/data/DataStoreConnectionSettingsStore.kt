package ha.homenative.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import ha.homenative.core.domain.ConnectionSettingsStore
import ha.homenative.core.model.ConnectionSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreConnectionSettingsStore(
    private val dataStore: DataStore<Preferences>,
) : ConnectionSettingsStore {
    override val settings: Flow<ConnectionSettings> =
        dataStore.data.map { preferences ->
            ConnectionSettings(
                localUrl = preferences[LOCAL_URL_KEY],
                externalUrl = preferences[EXTERNAL_URL_KEY],
                localSsid = preferences[LOCAL_SSID_KEY],
            )
        }

    override suspend fun save(settings: ConnectionSettings) {
        dataStore.edit { preferences ->
            preferences.put(LOCAL_URL_KEY, settings.localUrl)
            preferences.put(EXTERNAL_URL_KEY, settings.externalUrl)
            preferences.put(LOCAL_SSID_KEY, settings.localSsid)
        }
    }

    private fun MutablePreferences.put(
        key: Preferences.Key<String>,
        value: String?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }

    private companion object {
        val LOCAL_URL_KEY = stringPreferencesKey("local_url")
        val EXTERNAL_URL_KEY = stringPreferencesKey("external_url")
        val LOCAL_SSID_KEY = stringPreferencesKey("local_ssid")
    }
}
