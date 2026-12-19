package ha.homenative.core.domain

import ha.homenative.core.model.ConnectionCredentials
import kotlinx.coroutines.flow.Flow

interface SessionStore {
    val credentials: Flow<ConnectionCredentials?>

    suspend fun save(credentials: ConnectionCredentials)

    suspend fun clear()
}

interface FavoriteStore {
    val favorites: Flow<Set<String>>

    suspend fun setFavorite(
        entityId: String,
        favorite: Boolean,
    )
}
