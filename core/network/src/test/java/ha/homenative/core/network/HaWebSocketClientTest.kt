package ha.homenative.core.network

import app.cash.turbine.test
import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HaEvent
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.ConnectionState
import ha.homenative.core.model.ServiceCall
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HaWebSocketClientTest {
    private val credentials = ConnectionCredentials("http://ha.local:8123", "token")

    @Test
    fun `authenticates and loads initial states`() =
        runTest {
            val socket = FakeHaSocket().apply { useFixtureResponses() }
            val client = HaWebSocketClient(FakeHaSocketFactory { socket }, backgroundScope)

            client.connect(credentials)
            val states = client.getStates()

            assertEquals(ConnectionState.Authenticated, client.connectionState.value)
            assertEquals(5, states.size)
            assertEquals("light.salon_plafonnier", states.first().entityId)
            assertEquals(180, states.first().intAttribute("brightness"))
            assertEquals("ws://ha.local:8123/api/websocket", client.socketUrl(credentials))
            client.disconnect()
        }

    @Test
    fun `rejects invalid credentials without retrying`() =
        runTest {
            val socket = FakeHaSocket().apply { useFixtureResponses() }
            val factory = FakeHaSocketFactory { socket }
            val client = HaWebSocketClient(factory, backgroundScope, reconnectDelay = { 0 })

            val error =
                expectFailure {
                    client.connect(credentials.copy(token = "bad"))
                }
            runCurrent()

            assertEquals(ConnectionError.Authentication, error.error)
            assertEquals(1, factory.openCount)
            assertTrue(client.connectionState.value is ConnectionState.Error)
        }

    @Test
    fun `correlates out of order responses by request id`() =
        runTest {
            val socket = FakeHaSocket()
            socket.emit(Fixtures.auth("auth_required"))
            socket.onSend = { text ->
                val message = Json.parseToJsonElement(text).jsonObject
                if (message.getValue("type").jsonPrimitive.content == "auth") {
                    socket.emit(Fixtures.auth("auth_ok"))
                }
            }
            val client = HaWebSocketClient(FakeHaSocketFactory { socket }, backgroundScope)
            client.connect(credentials)

            val states = async { client.getStates() }
            val areas = async { client.getAreas() }
            runCurrent()
            val commands =
                socket.sent.map { Json.parseToJsonElement(it).jsonObject }
                    .filter { it.containsKey("id") }
            val stateId =
                commands.single { it.getValue("type").jsonPrimitive.content == "get_states" }
                    .getValue("id").jsonPrimitive.content.toInt()
            val areaId =
                commands.single { it.getValue("type").jsonPrimitive.content == "config/area_registry/list" }
                    .getValue("id").jsonPrimitive.content.toInt()

            socket.emit(Fixtures.result("ws_registries.json", "areas", areaId))
            socket.emit(Fixtures.result("ws_get_states.json", id = stateId))

            assertEquals(2, areas.await().size)
            assertEquals(5, states.await().size)
            client.disconnect()
        }

    @Test
    fun `loads registries and sends targeted service data`() =
        runTest {
            val socket = FakeHaSocket().apply { useFixtureResponses() }
            val client = HaWebSocketClient(FakeHaSocketFactory { socket }, backgroundScope)
            client.connect(credentials)

            assertEquals(2, client.getAreas().size)
            assertEquals(2, client.getDevices().size)
            assertEquals(3, client.getEntityRegistry().size)
            client.callService(
                ServiceCall(
                    domain = "light",
                    service = "turn_on",
                    serviceData = mapOf("brightness" to 180),
                    target = mapOf("entity_id" to "light.salon_plafonnier"),
                ),
            )

            val call = Json.parseToJsonElement(socket.sent.last()).jsonObject
            assertEquals("call_service", call.getValue("type").jsonPrimitive.content)
            assertEquals("light", call.getValue("domain").jsonPrimitive.content)
            assertEquals("turn_on", call.getValue("service").jsonPrimitive.content)
            assertEquals(180, call.getValue("service_data").jsonObject.getValue("brightness").jsonPrimitive.content.toInt())
            assertEquals(
                "light.salon_plafonnier",
                call.getValue("target").jsonObject.getValue("entity_id").jsonPrimitive.content,
            )
            client.disconnect()
        }

    @Test
    fun `routes state changed events`() =
        runTest {
            val socket = FakeHaSocket().apply { useFixtureResponses() }
            val client = HaWebSocketClient(FakeHaSocketFactory { socket }, backgroundScope)
            client.connect(credentials)

            client.events.test {
                client.subscribeEvents("state_changed")
                socket.emit(Fixtures.stateChanged())
                val event = awaitItem() as HaEvent.StateChanged
                assertEquals("light.salon_plafonnier", event.entityId)
                assertEquals("on", event.oldState?.state)
                assertEquals("off", event.newState?.state)
                cancelAndIgnoreRemainingEvents()
            }
            client.disconnect()
        }

    @Test
    fun `reconnects and restores event subscriptions`() =
        runTest {
            val sockets = mutableListOf<FakeHaSocket>()
            val factory =
                FakeHaSocketFactory { _ ->
                    FakeHaSocket().apply { useFixtureResponses() }.also { sockets += it }
                }
            val client =
                HaWebSocketClient(
                    socketFactory = factory,
                    scope = backgroundScope,
                    reconnectDelay = { 0 },
                )
            client.connect(credentials)
            client.subscribeEvents("state_changed")

            sockets.first().fail(IOException("connection lost"))
            awaitUntil { sockets.size == 2 && sockets[1].sent.any { "subscribe_events" in it } }

            assertEquals(2, factory.openCount)
            assertEquals(ConnectionState.Authenticated, client.connectionState.value)
            client.disconnect()
        }

    @Test
    fun `loads themes and routes theme update events`() =
        runTest {
            val socket = FakeHaSocket().apply { useFixtureResponses() }
            val client = HaWebSocketClient(FakeHaSocketFactory { socket }, backgroundScope)
            client.connect(credentials)

            val config = client.getThemes()
            assertEquals("nord_custom", config.defaultTheme)
            assertEquals("var(--base-accent)", config.themes.getValue("nord_custom").variables["primary-color"])

            client.events.test {
                client.subscribeEvents("themes_updated")
                socket.emit(
                    """{"id":2,"type":"event","event":{"event_type":"themes_updated"}}""",
                )
                assertEquals(HaEvent.ThemesChanged, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            client.disconnect()
        }

    private suspend fun expectFailure(block: suspend () -> Unit): HomeAssistantException {
        try {
            block()
        } catch (error: HomeAssistantException) {
            return error
        }
        throw AssertionError("Expected HomeAssistantException")
    }

    private suspend fun awaitUntil(condition: () -> Boolean) {
        withTimeout(2_000) {
            while (!condition()) {
                yield()
            }
        }
    }
}
