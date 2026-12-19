package ha.homenative.core.domain

import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.HomeAssistantState
import ha.homenative.core.model.ServiceCall
import kotlinx.coroutines.flow.StateFlow

interface HomeAssistantRepository {
    val state: StateFlow<HomeAssistantState>

    suspend fun connect(credentials: ConnectionCredentials)

    suspend fun disconnect()

    suspend fun refresh()

    suspend fun setFavorite(
        entityId: String,
        favorite: Boolean,
    )

    suspend fun callService(call: ServiceCall)

    suspend fun updateLocalEntity(state: EntityState)
}
