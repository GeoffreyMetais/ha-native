package ha.homenative.core.domain

enum class ConnectionError {
    InvalidUrl,
    Authentication,
    Dns,
    Tls,
    Timeout,
    Network,
    Protocol,
    Http,
    Unknown,
}

class HomeAssistantException(
    val error: ConnectionError,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
