package ha.homenative.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import ha.homenative.core.domain.FavoriteStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreFavoriteStore(
    private val dataStore: DataStore<Preferences>,
) : FavoriteStore {
    override val favorites: Flow<Set<String>> =
        dataStore.data.map { preferences ->
            preferences[FAVORITES_KEY].orEmpty()
        }

    override suspend fun setFavorite(
        entityId: String,
        favorite: Boolean,
    ) {
        dataStore.edit { preferences ->
            val current = preferences[FAVORITES_KEY].orEmpty()
            preferences[FAVORITES_KEY] =
                if (favorite) current + entityId else current - entityId
        }
    }

    private companion object {
        val FAVORITES_KEY = stringSetPreferencesKey("favorite_entities")
    }
}
