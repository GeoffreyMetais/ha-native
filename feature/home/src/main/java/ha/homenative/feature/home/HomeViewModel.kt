package ha.homenative.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ha.homenative.core.domain.EntityActionMapper
import ha.homenative.core.domain.EntityFilter
import ha.homenative.core.domain.EntityFilterCriteria
import ha.homenative.core.domain.EntityQuickFilter
import ha.homenative.core.domain.HomeAssistantRepository
import ha.homenative.core.model.EntityAction
import ha.homenative.core.model.HomeAssistantState
import ha.homenative.core.model.ResolvedEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: HomeAssistantRepository,
) : ViewModel() {
    val state: StateFlow<HomeAssistantState> = repository.state
    private val mutableCriteria = MutableStateFlow(EntityFilterCriteria())
    val criteria: StateFlow<EntityFilterCriteria> = mutableCriteria.asStateFlow()
    val visibleEntities: StateFlow<List<ResolvedEntity>> =
        combine(repository.state, mutableCriteria) { state, criteria ->
            EntityFilter.filter(state.entities, state.favorites, criteria)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val actionVersions = mutableMapOf<String, Long>()

    fun onQueryChange(query: String) {
        mutableCriteria.update { it.copy(query = query) }
    }

    fun onAreaSelected(areaId: String?) {
        mutableCriteria.update { it.copy(areaId = areaId) }
    }

    fun onDomainSelected(domain: String?) {
        mutableCriteria.update { it.copy(domain = domain) }
    }

    fun onQuickFilterChange(filter: EntityQuickFilter) {
        mutableCriteria.update { it.copy(quickFilter = filter) }
    }

    fun onFavoritesOnlyChange(favoritesOnly: Boolean) {
        mutableCriteria.update { it.copy(favoritesOnly = favoritesOnly) }
    }

    fun toggleFavorite(entityId: String) {
        val favorite = entityId !in repository.state.value.favorites
        viewModelScope.launch {
            repository.setFavorite(entityId, favorite)
        }
    }

    fun onEntityAction(
        entity: ResolvedEntity,
        action: EntityAction,
    ) {
        viewModelScope.launch {
            val version = (actionVersions[entity.entityId] ?: 0L) + 1L
            actionVersions[entity.entityId] = version
            val mapped = EntityActionMapper.map(entity, action)
            val optimisticState = mapped.optimisticState
            if (optimisticState != null) {
                repository.updateLocalEntity(optimisticState)
            }
            try {
                repository.callService(mapped.serviceCall)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (optimisticState != null && actionVersions[entity.entityId] == version) {
                    val current =
                        repository.state.value.entities
                            .firstOrNull { it.entityId == entity.entityId }
                            ?.state
                    if (current == optimisticState) {
                        repository.updateLocalEntity(entity.state)
                    }
                }
            }
        }
    }
}
