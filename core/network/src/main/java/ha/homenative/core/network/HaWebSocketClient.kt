package ha.homenative.core.network

import ha.homenative.core.domain.ConnectionError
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext
import kotlin.random.Random

class HaWebSocketClient(
    private val socketFactory: HaSocketFactory,
    private val scope: CoroutineScope,
    private val reconnectDelay: (Int) -> Long = ::defaultReconnectDelay,
    private val commandTimeoutMillis: Long = 30_000,
    private val connectTimeoutMillis: Long = 15_000,
) : HaRealtimeGateway {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutableConnectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    private val mutableEvents = MutableSharedFlow<HaEvent>(extraBufferCapacity = 64)
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<JsonElement>>()
    private val subscriptions = ConcurrentHashMap.newKeySet<String>()
    private val nextId = AtomicLong()
    private val lifecycleMutex = Mutex()

    @Volatile
    private var socket: HaSocket? = null

    @Volatile
    private var generation = 0L

    @Volatile
    private var initialWaiter: CompletableDeferred<Unit>? = null

    private var connectionJob: Job? = null

    override val connectionState: StateFlow<ConnectionState> = mutableConnectionState
    override val events: Flow<HaEvent> = mutableEvents

    override suspend fun connect(credentials: ConnectionCredentials) {
        lifecycleMutex.withLock {
            disconnectLocked()
            val currentGeneration = ++generation
            val waiter = CompletableDeferred<Unit>()
            initialWaiter = waiter
            connectionJob =
                scope.launch {
                    connectionLoop(credentials, currentGeneration)
                }
            try {
                val connected =
                    withTimeoutOrNull(connectTimeoutMillis) {
                        waiter.await()
                        true
                    }
                if (connected == null) {
                    val error = HomeAssistantException(ConnectionError.Timeout, "Connection timed out")
                    waiter.completeExceptionally(error)
                    connectionJob?.cancel()
                    mutableConnectionState.value = ConnectionState.Error(error.message)
                    throw error
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                throw HaErrorMapper.map(error)
            }
        }
    }

    override suspend fun disconnect() {
        lifecycleMutex.withLock {
            disconnectLocked()
        }
    }

    override suspend fun testConnection(credentials: ConnectionCredentials) {
        try {
            val authenticated =
                withTimeoutOrNull(connectTimeoutMillis) {
                    val newSocket = socketFactory.open(socketUrl(credentials))
                    try {
                        authenticate(newSocket, credentials.token)
                    } finally {
                        runCatching { newSocket.close() }
                    }
                    true
                }
            if (authenticated == null) {
                throw HomeAssistantException(ConnectionError.Timeout, "Connection timed out")
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            throw HaErrorMapper.map(error)
        }
    }

    override suspend fun getStates(): List<EntityState> = sendCommand("get_states").jsonArray.map { it.jsonObject.toEntityState() }

    override suspend fun getAreas(): List<Area> = sendCommand("config/area_registry/list").jsonArray.map { it.jsonObject.toArea() }

    override suspend fun getDevices(): List<Device> = sendCommand("config/device_registry/list").jsonArray.map { it.jsonObject.toDevice() }

    override suspend fun getEntityRegistry(): List<EntityRegistryEntry> =
        sendCommand("config/entity_registry/list").jsonArray.map { it.jsonObject.toEntityRegistryEntry() }

    override suspend fun subscribeEvents(eventType: String) {
        subscriptions += eventType
        try {
            sendCommand("subscribe_events", mapOf("event_type" to JsonPrimitive(eventType)))
        } catch (error: Throwable) {
            subscriptions -= eventType
            throw error
        }
    }

    override suspend fun callService(call: ServiceCall) {
        sendCommand(
            "call_service",
            mapOf(
                "domain" to call.domain.toJsonElement(),
                "service" to call.service.toJsonElement(),
                "service_data" to call.serviceData.toJsonElement(),
                "target" to call.target.toJsonElement(),
            ),
        )
    }

    override suspend fun getThemes(): HaThemeConfig = sendCommand("frontend/get_themes").jsonObject.toHaThemeConfig()

    fun socketUrl(credentials: ConnectionCredentials): String = HaEndpoint.webSocketUrl(credentials.url)

    private suspend fun disconnectLocked() {
        generation += 1
        connectionJob?.cancel()
        connectionJob = null
        runCatching { socket?.close() }
        socket = null
        initialWaiter?.completeExceptionally(
            HomeAssistantException(ConnectionError.Network, "Disconnected"),
        )
        initialWaiter = null
        subscriptions.clear()
        failPending(HomeAssistantException(ConnectionError.Network, "Disconnected"))
        mutableConnectionState.value = ConnectionState.Disconnected
    }

    private suspend fun connectionLoop(
        credentials: ConnectionCredentials,
        currentGeneration: Long,
    ) {
        var attempt = 0
        while (currentGeneration == generation && coroutineContext.isActive) {
            var openSocket: HaSocket? = null
            try {
                mutableConnectionState.value = ConnectionState.Connecting
                nextId.set(0)
                val activeSocket = socketFactory.open(socketUrl(credentials))
                openSocket = activeSocket
                socket = activeSocket
                authenticate(activeSocket, credentials.token)
                if (currentGeneration != generation) return
                attempt = 0
                mutableConnectionState.value = ConnectionState.Authenticated
                initialWaiter?.complete(Unit)
                kotlinx.coroutines.coroutineScope {
                    val reader = launch { readLoop(activeSocket, currentGeneration) }
                    try {
                        subscriptions.forEach { eventType ->
                            sendCommand(
                                "subscribe_events",
                                mapOf("event_type" to JsonPrimitive(eventType)),
                            )
                        }
                        reader.join()
                    } finally {
                        reader.cancel()
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                val mapped = HaErrorMapper.map(error)
                failPending(mapped)
                if (currentGeneration != generation) return
                mutableConnectionState.value = ConnectionState.Error(mapped.message)
                val waiter = initialWaiter
                if (waiter != null && !waiter.isCompleted) {
                    waiter.completeExceptionally(mapped)
                    return
                }
                if (mapped.error == ConnectionError.Authentication ||
                    mapped.error == ConnectionError.InvalidUrl ||
                    mapped.error == ConnectionError.Protocol
                ) {
                    return
                }
                attempt += 1
                delay(reconnectDelay(attempt))
            } finally {
                if (socket === openSocket) socket = null
                runCatching { openSocket?.close() }
            }
        }
    }

    private suspend fun authenticate(
        socket: HaSocket,
        token: String,
    ) {
        val required = json.parseToJsonElement(socket.receive()).jsonObject
        if (required["type"]?.jsonPrimitive?.content != "auth_required") {
            throw HomeAssistantException(ConnectionError.Protocol, "Expected auth_required")
        }
        socket.send(
            JsonObject(
                mapOf(
                    "type" to JsonPrimitive("auth"),
                    "access_token" to JsonPrimitive(token),
                ),
            ).toString(),
        )
        val response = json.parseToJsonElement(socket.receive()).jsonObject
        when (response["type"]?.jsonPrimitive?.content) {
            "auth_ok" -> Unit
            "auth_invalid" -> throw HomeAssistantException(
                ConnectionError.Authentication,
                response["message"]?.jsonPrimitive?.content ?: "Authentication failed",
            )
            else -> throw HomeAssistantException(ConnectionError.Protocol, "Expected auth_ok")
        }
    }

    private suspend fun readLoop(
        socket: HaSocket,
        currentGeneration: Long,
    ) {
        while (currentGeneration == generation && coroutineContext.isActive) {
            val message = json.parseToJsonElement(socket.receive()).jsonObject
            if (currentGeneration != generation) return
            when (message["type"]?.jsonPrimitive?.content) {
                "result" -> handleResult(message)
                "event" -> handleEvent(message)
                "auth_invalid" -> throw HomeAssistantException(
                    ConnectionError.Authentication,
                    "Authentication expired",
                )
            }
        }
    }

    private fun handleResult(message: JsonObject) {
        val id = message["id"]?.jsonPrimitive?.intOrNull ?: return
        val deferred = pending.remove(id) ?: return
        val success = message["success"]?.jsonPrimitive?.booleanOrNull == true
        if (success) {
            deferred.complete(message["result"] ?: JsonNull)
        } else {
            val errorMessage =
                message["error"]
                    ?.jsonObject
                    ?.get("message")
                    ?.jsonPrimitive
                    ?.content ?: "Home Assistant command failed"
            deferred.completeExceptionally(
                HomeAssistantException(ConnectionError.Protocol, errorMessage),
            )
        }
    }

    private suspend fun handleEvent(message: JsonObject) {
        val event = message["event"]?.jsonObject ?: return
        when (event["event_type"]?.jsonPrimitive?.content) {
            "state_changed" -> {
                val data = event["data"]?.jsonObject ?: return
                val entityId = data["entity_id"]?.jsonPrimitive?.content ?: return
                val oldState =
                    data["old_state"]
                        ?.takeUnless { it == JsonNull }
                        ?.jsonObject
                        ?.toEntityState()
                val newState =
                    data["new_state"]
                        ?.takeUnless { it == JsonNull }
                        ?.jsonObject
                        ?.toEntityState()
                mutableEvents.emit(HaEvent.StateChanged(entityId, oldState, newState))
            }
            "themes_updated" -> mutableEvents.emit(HaEvent.ThemesChanged)
        }
    }

    private suspend fun sendCommand(
        type: String,
        payload: Map<String, JsonElement> = emptyMap(),
    ): JsonElement {
        val activeSocket =
            socket
                ?: throw HomeAssistantException(ConnectionError.Network, "Not connected")
        val id = nextId.incrementAndGet().toInt()
        val deferred = CompletableDeferred<JsonElement>()
        pending[id] = deferred
        val message =
            JsonObject(
                payload +
                    mapOf(
                        "id" to JsonPrimitive(id),
                        "type" to JsonPrimitive(type),
                    ),
            )
        try {
            activeSocket.send(message.toString())
            val result = withTimeoutOrNull(commandTimeoutMillis) { deferred.await() }
            if (result == null) {
                throw HomeAssistantException(ConnectionError.Timeout, "Command $type timed out")
            }
            return result
        } catch (error: CancellationException) {
            pending.remove(id)
            throw error
        } catch (error: Throwable) {
            pending.remove(id)
            throw HaErrorMapper.map(error)
        }
    }

    private fun failPending(error: HomeAssistantException) {
        pending.values.forEach { it.completeExceptionally(error) }
        pending.clear()
    }

    private companion object {
        fun defaultReconnectDelay(attempt: Int): Long {
            val exponent = (attempt - 1).coerceIn(0, 6)
            val backoff = 1_000L * (1L shl exponent)
            return (backoff + Random.Default.nextLong(0, 500)).coerceAtMost(60_000L)
        }
    }
}
