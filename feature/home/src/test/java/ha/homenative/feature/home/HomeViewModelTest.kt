package ha.homenative.feature.home

import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.EntityQuickFilter
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.domain.HomeAssistantRepository
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.EntityAction
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.HomeAssistantState
import ha.homenative.core.model.ResolvedEntity
import ha.homenative.core.model.ServiceCall
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @Test
    fun `toggle applies optimistic state and calls service`() =
        viewModelTest {
            val repository = FakeHomeRepository(light("on"))
            val viewModel = HomeViewModel(repository)
            val entity = repository.state.value.entities.first()

            viewModel.onEntityAction(entity, EntityAction.Toggle)
            runCurrent()

            assertEquals("off", repository.state.value.entities.first().state.state)
            assertEquals("turn_off", repository.serviceCalls.single().service)
        }

    @Test
    fun `failed service rolls optimistic state back`() =
        viewModelTest {
            val repository =
                FakeHomeRepository(light("on")).apply {
                    serviceHandler = {
                        throw HomeAssistantException(ConnectionError.Network, "failed")
                    }
                }
            val viewModel = HomeViewModel(repository)
            val entity = repository.state.value.entities.first()

            viewModel.onEntityAction(entity, EntityAction.Toggle)
            runCurrent()

            assertEquals("on", repository.state.value.entities.first().state.state)
            assertEquals(1, repository.serviceCalls.size)
        }

    @Test
    fun `stale failure does not roll back a newer action`() =
        viewModelTest {
            val firstStarted = CompletableDeferred<Unit>()
            val failFirst = CompletableDeferred<Unit>()
            val repository =
                FakeHomeRepository(light("off")).apply {
                    serviceHandler = { call ->
                        if (call.service == "turn_on") {
                            firstStarted.complete(Unit)
                            failFirst.await()
                            throw HomeAssistantException(ConnectionError.Network, "first failed")
                        }
                    }
                }
            val viewModel = HomeViewModel(repository)
            viewModel.onEntityAction(repository.state.value.entities.first(), EntityAction.Toggle)
            firstStarted.await()
            assertEquals("on", repository.state.value.entities.first().state.state)

            viewModel.onEntityAction(repository.state.value.entities.first(), EntityAction.Toggle)
            runCurrent()
            assertEquals("off", repository.state.value.entities.first().state.state)
            failFirst.complete(Unit)
            runCurrent()

            assertEquals("off", repository.state.value.entities.first().state.state)
            assertEquals(listOf("turn_on", "turn_off"), repository.serviceCalls.map { it.service })
        }

    @Test
    fun `area domain quick and favorite filters update visible entities`() =
        viewModelTest {
            val repository =
                FakeHomeRepository(
                    light("on"),
                    entity("cover.salon", "open", "Volet", "salon", "Salon"),
                    entity("switch.bureau", "off", "Prise", "bureau", "Bureau"),
                )
            repository.mutableState.update { it.copy(favorites = setOf("light.salon")) }
            val viewModel = HomeViewModel(repository)
            runCurrent()

            viewModel.onAreaSelected("salon")
            runCurrent()
            assertEquals(2, viewModel.visibleEntities.value.size)
            viewModel.onDomainSelected("light")
            viewModel.onQuickFilterChange(EntityQuickFilter.LIGHTS_ON)
            runCurrent()
            assertEquals(listOf("light.salon"), viewModel.visibleEntities.value.map { it.entityId })
            viewModel.onAreaSelected(null)
            viewModel.onDomainSelected(null)
            viewModel.onQuickFilterChange(EntityQuickFilter.ALL)
            viewModel.onFavoritesOnlyChange(true)
            runCurrent()
            assertEquals(listOf("light.salon"), viewModel.visibleEntities.value.map { it.entityId })
        }

    @Test
    fun `global search matches area and favorite toggle updates repository`() =
        viewModelTest {
            val repository =
                FakeHomeRepository(
                    light("on"),
                    entity("switch.bureau", "off", "Prise", "bureau", "Bureau"),
                )
            val viewModel = HomeViewModel(repository)
            runCurrent()

            viewModel.onAreaSelected("salon")
            viewModel.onQueryChange("bureau")
            runCurrent()
            assertEquals(listOf("switch.bureau"), viewModel.visibleEntities.value.map { it.entityId })
            viewModel.toggleFavorite("switch.bureau")
            runCurrent()
            assertTrue("switch.bureau" in repository.state.value.favorites)
        }

    private fun viewModelTest(block: suspend TestScope.() -> Unit) =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                block()
            } finally {
                Dispatchers.resetMain()
            }
        }

    private fun light(state: String) = entity("light.salon", state, "Lampe", "salon", "Salon")

    private fun entity(
        id: String,
        state: String,
        name: String,
        areaId: String?,
        areaName: String?,
    ) = ResolvedEntity(EntityState(id, state), areaId, areaName, null, name)
}

private class FakeHomeRepository(
    vararg entities: ResolvedEntity,
) : HomeAssistantRepository {
    val mutableState = MutableStateFlow(HomeAssistantState(entities = entities.toList()))
    override val state: StateFlow<HomeAssistantState> = mutableState.asStateFlow()
    val serviceCalls = mutableListOf<ServiceCall>()
    var serviceHandler: suspend (ServiceCall) -> Unit = {}

    override suspend fun connect(credentials: ConnectionCredentials) = Unit

    override suspend fun disconnect() = Unit

    override suspend fun refresh() = Unit

    override suspend fun setFavorite(
        entityId: String,
        favorite: Boolean,
    ) {
        mutableState.update {
            it.copy(favorites = if (favorite) it.favorites + entityId else it.favorites - entityId)
        }
    }

    override suspend fun callService(call: ServiceCall) {
        serviceCalls += call
        serviceHandler(call)
    }

    override suspend fun updateLocalEntity(state: EntityState) {
        mutableState.update { current ->
            current.copy(
                entities =
                    current.entities.map { entity ->
                        if (entity.entityId == state.entityId) entity.copy(state = state) else entity
                    },
            )
        }
    }
}
