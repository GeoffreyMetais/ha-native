package ha.homenative.core.domain

import ha.homenative.core.model.EntityState

sealed interface HaEvent {
    data class StateChanged(
        val entityId: String,
        val oldState: EntityState?,
        val newState: EntityState?,
    ) : HaEvent

    data object ThemesChanged : HaEvent
}
