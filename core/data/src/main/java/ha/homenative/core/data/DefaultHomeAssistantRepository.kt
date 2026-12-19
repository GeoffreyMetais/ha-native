package ha.homenative.core.data

import ha.homenative.core.domain.FavoriteStore
import ha.homenative.core.domain.HaEvent
import ha.homenative.core.domain.HaRealtimeGateway
import ha.homenative.core.domain.HomeAssistantRepository
import ha.homenative.core.domain.OnboardingRepository
import ha.homenative.core.domain.SessionStore
import ha.homenative.core.model.Area
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.ConnectionState
import ha.homenative.core.model.Device
import ha.homenative.core.model.EntityRegistryEntry
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.HomeAssistantState
import ha.homenative.core.model.ResolvedEntity
import ha.homenative.core.model.ServiceCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DefaultHomeAssistantRepository(
    private val gateway: HaRealtimeGateway,
    private val sessionStore: SessionStore,
    private val favoriteStore: FavoriteStore,
    private val scope: CoroutineScope,
) : HomeAssistantRepository, OnboardingRepository {
    private val mutableState = MutableStateFlow(HomeAssistantState())
    private val mutation = Mutex()
    private var entityStates = emptyMap<String, EntityState>()
    private var areaList = emptyList<Area>()
    private var deviceList = emptyList<Device>()
    private var registryEntries = emptyMap<String, EntityRegistryEntry>()

    @Volatile
    private var skipNextAuthenticated = false

    override val state: StateFlow<HomeAssistantState> = mutableState.asStateFlow()

    init {
        scope.launch {
            gateway.connectionState.collect { connection ->
                mutableState.update { it.copy(connection = connection) }
                if (connection == ConnectionState.Authenticated) {
                    if (skipNextAuthenticated) {
                        skipNextAuthenticated = false
                    } else {
                        scope.launch { refresh() }
                    }
                }
            }
        }
        scope.launch {
            gateway.events.collect { event ->
                if (event is HaEvent.StateChanged) {
                    val newState = event.newState
                    mutation.withLock {
                        if (newState == null) {
                            entityStates = entityStates - event.entityId
                        } else {
                            entityStates = entityStates + (event.entityId to newState)
                        }
                        publishLocked()
                    }
                }
            }
        }
        scope.launch {
            favoriteStore.favorites.collect { favorites ->
                mutableState.update { it.copy(favorites = favorites) }
            }
        }
    }

    override suspend fun connect(credentials: ConnectionCredentials) {
        skipNextAuthenticated = true
        try {
            gateway.connect(credentials)
            refresh()
            sessionStore.save(credentials)
        } catch (error: Throwable) {
            runCatching { gateway.disconnect() }
            throw error
        } finally {
            skipNextAuthenticated = false
        }
    }

    override suspend fun onboard(credentials: ConnectionCredentials) {
        connect(credentials)
    }

    override suspend fun disconnect() {
        gateway.disconnect()
    }

    override suspend fun refresh() {
        mutation.withLock {
            gateway.subscribeEvents("state_changed")
            val states = gateway.getStates()
            val areas = gateway.getAreas()
            val devices = gateway.getDevices()
            val registry = gateway.getEntityRegistry()
            entityStates = states.associateBy { it.entityId }
            areaList = areas
            deviceList = devices
            registryEntries = registry.associateBy { it.entityId }
            publishLocked()
        }
    }

    override suspend fun setFavorite(
        entityId: String,
        favorite: Boolean,
    ) {
        favoriteStore.setFavorite(entityId, favorite)
    }

    override suspend fun callService(call: ServiceCall) {
        gateway.callService(call)
    }

    override suspend fun updateLocalEntity(state: EntityState) {
        mutation.withLock {
            entityStates = entityStates + (state.entityId to state)
            publishLocked()
        }
    }

    private fun publishLocked() {
        val areas = areaList.associateBy { it.areaId }
        val devices = deviceList.associateBy { it.id }
        val resolved =
            entityStates.values.map { entity ->
                val registry = registryEntries[entity.entityId]
                val device = registry?.deviceId?.let { devices[it] }
                val areaId = registry?.areaId ?: device?.areaId
                val area = areaId?.let { areas[it] }
                ResolvedEntity(
                    state = entity,
                    areaId = areaId,
                    areaName = area?.name,
                    deviceId = device?.id,
                    name =
                        registry?.name
                            ?: registry?.originalName
                            ?: entity.friendlyName
                            ?: entity.entityId,
                )
            }.sortedBy { it.name }
        mutableState.update {
            it.copy(
                entities = resolved,
                areas = areaList,
            )
        }
    }
}
