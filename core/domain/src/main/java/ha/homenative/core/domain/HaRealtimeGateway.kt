package ha.homenative.core.domain

import ha.homenative.core.model.Area
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.ConnectionState
import ha.homenative.core.model.Device
import ha.homenative.core.model.EntityRegistryEntry
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.HaThemeConfig
import ha.homenative.core.model.ServiceCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface HaRealtimeGateway {
    val connectionState: StateFlow<ConnectionState>
    val events: Flow<HaEvent>

    suspend fun connect(credentials: ConnectionCredentials)

    suspend fun disconnect()

    suspend fun testConnection(credentials: ConnectionCredentials)

    suspend fun getStates(): List<EntityState>

    suspend fun getAreas(): List<Area>

    suspend fun getDevices(): List<Device>

    suspend fun getEntityRegistry(): List<EntityRegistryEntry>

    suspend fun subscribeEvents(eventType: String)

    suspend fun callService(call: ServiceCall)

    suspend fun getThemes(): HaThemeConfig
}
