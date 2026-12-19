package ha.homenative.core.data

import ha.homenative.core.domain.HaEvent
import ha.homenative.core.domain.HaRealtimeGateway
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.model.Area
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.ConnectionState
import ha.homenative.core.model.Device
import ha.homenative.core.model.EntityRegistryEntry
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.HaThemeConfig
import ha.homenative.core.model.ServiceCall
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGateway : HaRealtimeGateway {
    override val connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    override val events = MutableSharedFlow<HaEvent>(extraBufferCapacity = 16)
    var states = emptyList<EntityState>()
    var areas = emptyList<Area>()
    var devices = emptyList<Device>()
    var registry = emptyList<EntityRegistryEntry>()
    val subscriptions = mutableSetOf<String>()
    val serviceCalls = mutableListOf<ServiceCall>()
    var stateRequests = 0
    var themeRequests = 0
    var themeConfig = HaThemeConfig("nord_custom", "nord_custom", emptyMap())
    var connectError: HomeAssistantException? = null

    override suspend fun connect(credentials: ConnectionCredentials) {
        connectError?.let { throw it }
        connectionState.value = ConnectionState.Authenticated
    }

    override suspend fun disconnect() {
        connectionState.value = ConnectionState.Disconnected
    }

    override suspend fun testConnection(credentials: ConnectionCredentials) {
        connectError?.let { throw it }
    }

    override suspend fun getStates(): List<EntityState> {
        stateRequests += 1
        return states
    }

    override suspend fun getAreas(): List<Area> = areas

    override suspend fun getDevices(): List<Device> = devices

    override suspend fun getEntityRegistry(): List<EntityRegistryEntry> = registry

    override suspend fun subscribeEvents(eventType: String) {
        subscriptions += eventType
    }

    override suspend fun callService(call: ServiceCall) {
        serviceCalls += call
    }

    override suspend fun getThemes(): HaThemeConfig {
        themeRequests += 1
        return themeConfig
    }
}
