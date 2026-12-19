package ha.homenative.core.network

import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HomeAssistantException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

object HaErrorMapper {
    fun map(throwable: Throwable): HomeAssistantException {
        if (throwable is HomeAssistantException) return throwable
        val error =
            when (throwable) {
                is UnknownHostException -> ConnectionError.Dns
                is SSLException -> ConnectionError.Tls
                is SocketTimeoutException, is TimeoutCancellationException -> ConnectionError.Timeout
                is IllegalArgumentException -> ConnectionError.InvalidUrl
                is IOException -> ConnectionError.Network
                else -> ConnectionError.Unknown
            }
        return HomeAssistantException(
            error = error,
            message = throwable.message ?: throwable.javaClass.simpleName,
            cause = throwable,
        )
    }
}
