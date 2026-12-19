package ha.homenative.app.widget

import ha.homenative.core.model.HomeAssistantState

data class FavoriteWidgetEntry(
    val entityId: String,
    val name: String,
    val state: String,
)

object FavoriteWidgetMapper {
    fun map(state: HomeAssistantState): List<FavoriteWidgetEntry> =
        state.entities
            .filter { it.entityId in state.favorites }
            .sortedBy { it.name }
            .map { FavoriteWidgetEntry(it.entityId, it.name, it.state.state) }
}
