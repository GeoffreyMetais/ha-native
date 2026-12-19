package ha.homenative.core.network

import kotlinx.coroutines.channels.Channel
import java.io.IOException

class FakeHaSocket : HaSocket {
    private val incoming = Channel<String>(Channel.UNLIMITED)
    private var failure: Throwable? = null
    val sent = mutableListOf<String>()
    var onSend: suspend (String) -> Unit = {}

    override suspend fun send(text: String) {
        sent += text
        onSend(text)
    }

    override suspend fun receive(): String {
        failure?.let { throw it }
        return incoming.receiveCatching().getOrThrow()
    }

    override suspend fun close() {
        failure = IOException("Socket closed")
        incoming.close()
    }

    fun emit(text: String) {
        incoming.trySend(text).getOrThrow()
    }

    fun fail(throwable: Throwable) {
        failure = throwable
        incoming.close(throwable)
    }
}

class FakeHaSocketFactory(
    private val provider: (Int) -> FakeHaSocket,
) : HaSocketFactory {
    val urls = mutableListOf<String>()
    var openCount = 0
        private set

    override suspend fun open(url: String): HaSocket {
        openCount += 1
        urls += url
        return provider(openCount)
    }
}
