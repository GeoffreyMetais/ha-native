package ha.homenative.core.network

interface HaSocket {
    suspend fun send(text: String)

    suspend fun receive(): String

    suspend fun close()
}

fun interface HaSocketFactory {
    suspend fun open(url: String): HaSocket
}
