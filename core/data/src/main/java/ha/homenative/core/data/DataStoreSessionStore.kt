package ha.homenative.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import ha.homenative.core.domain.SessionStore
import ha.homenative.core.model.ConnectionCredentials
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreSessionStore(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher,
) : SessionStore {
    override val credentials: Flow<ConnectionCredentials?> =
        dataStore.data.map { preferences ->
            val url = preferences[URL_KEY]
            val encryptedToken = preferences[TOKEN_KEY]
            if (url == null || encryptedToken == null) {
                null
            } else {
                runCatching {
                    ConnectionCredentials(url, tokenCipher.decrypt(encryptedToken))
                }.getOrNull()
            }
        }

    override suspend fun save(credentials: ConnectionCredentials) {
        val encryptedToken = tokenCipher.encrypt(credentials.token)
        dataStore.edit { preferences ->
            preferences[URL_KEY] = credentials.url
            preferences[TOKEN_KEY] = encryptedToken
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val URL_KEY = stringPreferencesKey("url")
        val TOKEN_KEY = stringPreferencesKey("encrypted_token")
    }
}
