package ha.homenative.core.data

import ha.homenative.core.domain.HaEvent
import ha.homenative.core.model.Area
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.ConnectionState
import ha.homenative.core.model.Device
import ha.homenative.core.model.EntityRegistryEntry
import ha.homenative.core.model.EntityState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultHomeAssistantRepositoryTest {
    private val credentials = ConnectionCredentials("http://ha.local:8123", "token")

    @Test
    fun `resolves entity area before device area`() =
        runTest {
            val gateway = fixtureGateway()
            val sessions = FakeSessionStore()
            val repository =
                DefaultHomeAssistantRepository(
                    gateway,
                    sessions,
                    FakeFavoriteStore(),
                    backgroundScope,
                )

            repository.connect(credentials)

            val entities = repository.state.value.entities.associateBy { it.entityId }
            assertEquals("salon", entities.getValue("light.salon_plafonnier").areaId)
            assertEquals("bureau", entities.getValue("cover.volet_salon").areaId)
            assertEquals("Volet (Override Bureau)", entities.getValue("cover.volet_salon").name)
            assertNull(entities.getValue("switch.prise_bureau").areaId)
            assertEquals(credentials, sessions.credentials.first())
            assertTrue(gateway.subscriptions.contains("state_changed"))
        }

    @Test
    fun `merges state events incrementally and removes deleted entities`() =
        runTest {
            val gateway = fixtureGateway()
            val repository =
                DefaultHomeAssistantRepository(
                    gateway,
                    FakeSessionStore(),
                    FakeFavoriteStore(),
                    backgroundScope,
                )
            repository.connect(credentials)
            yield()
            val initialAreas = repository.state.value.areas
            val updated = gateway.states.first().copy(state = "off")

            gateway.events.emit(
                HaEvent.StateChanged(updated.entityId, gateway.states.first(), updated),
            )
            awaitUntil {
                repository.state.value.entities.any { it.entityId == updated.entityId && it.state.state == "off" }
            }

            assertEquals(initialAreas, repository.state.value.areas)
            assertEquals(3, repository.state.value.entities.size)
            gateway.events.emit(HaEvent.StateChanged("switch.prise_bureau", null, null))
            awaitUntil {
                repository.state.value.entities.none { it.entityId == "switch.prise_bureau" }
            }
            assertEquals(2, repository.state.value.entities.size)
        }

    @Test
    fun `stores favorites in central state`() =
        runTest {
            val gateway = fixtureGateway()
            val repository =
                DefaultHomeAssistantRepository(
                    gateway,
                    FakeSessionStore(),
                    FakeFavoriteStore(),
                    backgroundScope,
                )
            repository.connect(credentials)

            repository.setFavorite("light.salon_plafonnier", true)
            awaitUntil { "light.salon_plafonnier" in repository.state.value.favorites }
            repository.setFavorite("light.salon_plafonnier", false)
            awaitUntil { repository.state.value.favorites.isEmpty() }
        }

    @Test
    fun `refreshes snapshot after automatic reconnection`() =
        runTest {
            val gateway = fixtureGateway()
            val repository =
                DefaultHomeAssistantRepository(
                    gateway,
                    FakeSessionStore(),
                    FakeFavoriteStore(),
                    backgroundScope,
                )
            repository.connect(credentials)
            val initialRequests = gateway.stateRequests
            gateway.states = listOf(gateway.states.first().copy(state = "off"))

            gateway.connectionState.value = ConnectionState.Error("lost")
            gateway.connectionState.value = ConnectionState.Connecting
            gateway.connectionState.value = ConnectionState.Authenticated

            awaitUntil { gateway.stateRequests > initialRequests }
            awaitUntil {
                repository.state.value.entities.singleOrNull()?.state?.state == "off"
            }
        }

    private fun fixtureGateway() =
        FakeGateway().apply {
            states =
                listOf(
                    EntityState(
                        "light.salon_plafonnier",
                        "on",
                        mapOf("friendly_name" to "Plafonnier Salon", "brightness" to 180),
                    ),
                    EntityState("cover.volet_salon", "open", mapOf("current_position" to 75)),
                    EntityState("switch.prise_bureau", "unavailable"),
                )
            areas = listOf(Area("salon", "Salon"), Area("bureau", "Bureau"))
            devices =
                listOf(
                    Device("dev_hue_01", "Plafonnier Hue", "salon"),
                    Device("dev_shutter_01", "Module Volet", "salon"),
                )
            registry =
                listOf(
                    EntityRegistryEntry(
                        "light.salon_plafonnier",
                        deviceId = "dev_hue_01",
                        originalName = "Plafonnier Salon",
                    ),
                    EntityRegistryEntry(
                        "cover.volet_salon",
                        deviceId = "dev_shutter_01",
                        areaId = "bureau",
                        name = "Volet (Override Bureau)",
                        originalName = "Volet Salon",
                    ),
                    EntityRegistryEntry("switch.prise_bureau", originalName = "Prise Bureau"),
                )
        }

    private suspend fun awaitUntil(condition: () -> Boolean) {
        withTimeout(2_000) {
            while (!condition()) {
                yield()
            }
        }
    }
}
