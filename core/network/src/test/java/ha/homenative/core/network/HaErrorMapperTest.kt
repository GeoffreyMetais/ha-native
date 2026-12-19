package ha.homenative.core.network

import ha.homenative.core.domain.ConnectionError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class HaErrorMapperTest {
    @Test
    fun `maps DNS failure`() {
        val error = HaErrorMapper.map(UnknownHostException("ha.local"))
        assertEquals(ConnectionError.Dns, error.error)
    }

    @Test
    fun `maps TLS failure`() {
        val error = HaErrorMapper.map(SSLException("certificate"))
        assertEquals(ConnectionError.Tls, error.error)
    }

    @Test
    fun `maps timeout`() {
        val error = HaErrorMapper.map(SocketTimeoutException("timeout"))
        assertEquals(ConnectionError.Timeout, error.error)
    }
}
