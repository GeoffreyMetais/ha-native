package ha.homenative.core.model

data class ConnectionCredentials(
    val url: String,
    val token: String,
)

sealed interface ConnectionState {
    data object Disconnected : ConnectionState

    data object Connecting : ConnectionState

    data object Authenticated : ConnectionState

    data class Error(val message: String) : ConnectionState
}

data class HomeAssistantState(
    val connection: ConnectionState = ConnectionState.Disconnected,
    val entities: List<ResolvedEntity> = emptyList(),
    val areas: List<Area> = emptyList(),
    val favorites: Set<String> = emptySet(),
)
