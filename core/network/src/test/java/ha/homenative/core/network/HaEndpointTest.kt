package ha.homenative.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HaEndpointTest {
    @Test
    fun `converts local HTTP URL to WebSocket endpoint`() {
        assertEquals(
            "ws://ha.local:8123/api/websocket",
            HaEndpoint.webSocketUrl("http://ha.local:8123/"),
        )
    }

    @Test
    fun `converts HTTPS URL to secure WebSocket endpoint`() {
        assertEquals(
            "wss://ha.example.com/api/websocket",
            HaEndpoint.webSocketUrl("https://ha.example.com"),
        )
    }

    @Test
    fun `rejects unsupported URL scheme`() {
        assertThrows(IllegalArgumentException::class.java) {
            HaEndpoint.webSocketUrl("ftp://ha.local")
        }
    }
}
