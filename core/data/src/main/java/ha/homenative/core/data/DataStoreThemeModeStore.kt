package ha.homenative.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import ha.homenative.core.domain.ThemeModeStore
import ha.homenative.core.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreThemeModeStore(
    private val dataStore: DataStore<Preferences>,
) : ThemeModeStore {
    override val mode: Flow<AppThemeMode> =
        dataStore.data.map { preferences ->
            preferences[MODE_KEY]?.let { value ->
                runCatching { AppThemeMode.valueOf(value) }.getOrNull()
            } ?: AppThemeMode.SYSTEM
        }

    override suspend fun setMode(mode: AppThemeMode) {
        dataStore.edit { preferences ->
            preferences[MODE_KEY] = mode.name
        }
    }

    private companion object {
        val MODE_KEY = stringPreferencesKey("theme_mode")
    }
}
