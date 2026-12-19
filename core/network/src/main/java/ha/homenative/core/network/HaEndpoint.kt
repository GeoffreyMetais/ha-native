package ha.homenative.core.network

object HaEndpoint {
    fun webSocketUrl(baseUrl: String): String {
        val normalized = baseUrl.trim().trimEnd('/')
        val scheme = normalized.substringBefore("://", "")
        val remainder = normalized.substringAfter("://", "")
        require(remainder.isNotBlank()) { "Home Assistant URL is missing a host" }
        val webSocketScheme =
            when (scheme.lowercase()) {
                "http", "ws" -> "ws"
                "https", "wss" -> "wss"
                else -> throw IllegalArgumentException("Unsupported Home Assistant URL scheme")
            }
        val endpoint =
            if (remainder.endsWith("/api/websocket")) {
                remainder
            } else {
                "$remainder/api/websocket"
            }
        return "$webSocketScheme://$endpoint"
    }

    fun httpUrl(
        baseUrl: String,
        path: String,
    ): String {
        val normalized = baseUrl.trim().trimEnd('/')
        val scheme = normalized.substringBefore("://", "")
        val remainder = normalized.substringAfter("://", "")
        require(scheme.equals("http", true) || scheme.equals("https", true)) {
            "Unsupported Home Assistant URL scheme"
        }
        require(remainder.isNotBlank()) { "Home Assistant URL is missing a host" }
        return "$scheme://$remainder/${path.trimStart('/')}"
    }
}
