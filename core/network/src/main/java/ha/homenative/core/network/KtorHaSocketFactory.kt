package ha.homenative.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import java.io.IOException

class KtorHaSocketFactory(
    private val client: HttpClient,
) : HaSocketFactory {
    override suspend fun open(url: String): HaSocket = KtorHaSocket(client.webSocketSession(url))
}

private class KtorHaSocket(
    private val session: DefaultClientWebSocketSession,
) : HaSocket {
    override suspend fun send(text: String) {
        session.send(Frame.Text(text))
    }

    override suspend fun receive(): String {
        while (true) {
            when (val frame = session.incoming.receive()) {
                is Frame.Text -> return frame.readText()
                is Frame.Close -> throw IOException("WebSocket closed")
                else -> Unit
            }
        }
    }

    override suspend fun close() {
        session.close()
    }
}
