package ha.homenative.core.data

import ha.homenative.core.domain.FavoriteStore
import ha.homenative.core.domain.SessionStore
import ha.homenative.core.model.ConnectionCredentials
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSessionStore : SessionStore {
    private val mutableCredentials = MutableStateFlow<ConnectionCredentials?>(null)
    override val credentials: Flow<ConnectionCredentials?> = mutableCredentials

    override suspend fun save(credentials: ConnectionCredentials) {
        mutableCredentials.value = credentials
    }

    override suspend fun clear() {
        mutableCredentials.value = null
    }
}

class FakeFavoriteStore : FavoriteStore {
    private val mutableFavorites = MutableStateFlow<Set<String>>(emptySet())
    override val favorites: Flow<Set<String>> = mutableFavorites

    override suspend fun setFavorite(
        entityId: String,
        favorite: Boolean,
    ) {
        mutableFavorites.value =
            if (favorite) {
                mutableFavorites.value + entityId
            } else {
                mutableFavorites.value - entityId
            }
    }
}
