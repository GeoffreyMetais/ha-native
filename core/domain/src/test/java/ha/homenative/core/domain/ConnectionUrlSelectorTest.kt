package ha.homenative.core.domain

import ha.homenative.core.model.ConnectionSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionUrlSelectorTest {
    private val settings =
        ConnectionSettings(
            localUrl = "http://ha.local:8123",
            externalUrl = "https://ha.example.com",
            localSsid = "HomeWifi",
        )

    @Test
    fun `uses local URL only for matching SSID`() {
        assertEquals(
            "http://ha.local:8123",
            ConnectionUrlSelector.select(settings, "\"HomeWifi\""),
        )
    }

    @Test
    fun `uses external URL for other or unknown SSID`() {
        assertEquals("https://ha.example.com", ConnectionUrlSelector.select(settings, "OtherWifi"))
        assertEquals("https://ha.example.com", ConnectionUrlSelector.select(settings, null))
    }

    @Test
    fun `blank SSID never selects local URL`() {
        assertEquals(
            "https://ha.example.com",
            ConnectionUrlSelector.select(settings.copy(localSsid = ""), ""),
        )
    }

    @Test
    fun `does not fall back to local URL when external is missing`() {
        assertNull(ConnectionUrlSelector.select(settings.copy(externalUrl = null), "OtherWifi"))
        assertNull(ConnectionUrlSelector.select(settings.copy(externalUrl = null), null))
    }
}
