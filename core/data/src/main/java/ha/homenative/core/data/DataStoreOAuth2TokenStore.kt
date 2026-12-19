package ha.homenative.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import ha.homenative.core.domain.OAuth2TokenStore
import ha.homenative.core.model.OAuth2Tokens
import kotlinx.coroutines.flow.first

class DataStoreOAuth2TokenStore(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher,
) : OAuth2TokenStore {
    override suspend fun save(tokens: OAuth2Tokens) {
        dataStore.edit { preferences ->
            val refreshToken = tokens.refreshToken
            if (refreshToken == null) {
                preferences.remove(REFRESH_TOKEN_KEY)
            } else {
                preferences[REFRESH_TOKEN_KEY] = tokenCipher.encrypt(refreshToken)
            }
        }
    }

    override suspend fun refreshToken(): String? {
        val encrypted = dataStore.data.first()[REFRESH_TOKEN_KEY] ?: return null
        return runCatching { tokenCipher.decrypt(encrypted) }.getOrNull()
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(REFRESH_TOKEN_KEY) }
    }

    private companion object {
        val REFRESH_TOKEN_KEY = stringPreferencesKey("oauth2_refresh_token")
    }
}
