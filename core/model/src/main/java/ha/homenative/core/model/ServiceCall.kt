package ha.homenative.core.model

data class ServiceCall(
    val domain: String,
    val service: String,
    val serviceData: Map<String, Any?> = emptyMap(),
    val target: Map<String, Any?> = emptyMap(),
)
