package ha.homenative.core.domain

import ha.homenative.core.model.ResolvedEntity

enum class EntityQuickFilter {
    ALL,
    LIGHTS_ON,
    COVERS_OPEN,
}

data class EntityFilterCriteria(
    val query: String = "",
    val areaId: String? = null,
    val domain: String? = null,
    val quickFilter: EntityQuickFilter = EntityQuickFilter.ALL,
    val favoritesOnly: Boolean = false,
)

object EntityFilter {
    const val UNASSIGNED_AREA_ID = "__unassigned__"

    fun filter(
        entities: List<ResolvedEntity>,
        favorites: Set<String>,
        criteria: EntityFilterCriteria,
    ): List<ResolvedEntity> {
        val query = criteria.query.trim().lowercase()
        if (query.isNotEmpty()) {
            return entities.filter { entity ->
                entity.name.lowercase().contains(query) ||
                    entity.entityId.lowercase().contains(query) ||
                    entity.areaName?.lowercase()?.contains(query) == true
            }
        }
        return entities.filter { entity ->
            val areaMatches =
                when (criteria.areaId) {
                    null -> true
                    UNASSIGNED_AREA_ID -> entity.areaId == null
                    else -> entity.areaId == criteria.areaId
                }
            val domainMatches = criteria.domain == null || entity.domain == criteria.domain
            val quickFilterMatches =
                when (criteria.quickFilter) {
                    EntityQuickFilter.ALL -> true
                    EntityQuickFilter.LIGHTS_ON -> entity.domain == "light" && entity.state.state == "on"
                    EntityQuickFilter.COVERS_OPEN -> entity.domain == "cover" && entity.state.state == "open"
                }
            val favoriteMatches = !criteria.favoritesOnly || entity.entityId in favorites
            areaMatches && domainMatches && quickFilterMatches && favoriteMatches
        }
    }
}
