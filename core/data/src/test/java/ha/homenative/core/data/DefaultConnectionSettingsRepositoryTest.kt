package ha.homenative.core.data

import ha.homenative.core.domain.ConnectionSettingsStore
import ha.homenative.core.domain.SsidProvider
import ha.homenative.core.model.ConnectionSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultConnectionSettingsRepositoryTest {
    @Test
    fun `selected URL follows SSID and settings changes`() =
        runTest {
            val store = FakeConnectionSettingsStore()
            val ssid = FakeSsidProvider()
            val repository = DefaultConnectionSettingsRepository(store, ssid, backgroundScope)
            awaitUntil { repository.selectedUrl.value == "http://ha.local:8123" }
            ssid.mutableSsid.value = "OtherWifi"
            awaitUntil { repository.selectedUrl.value == "https://ha.example.com" }
            repository.update(store.mutableSettings.value.copy(externalUrl = "https://other.example.com"))
            awaitUntil { repository.selectedUrl.value == "https://other.example.com" }

            assertEquals("https://other.example.com", repository.selectedUrl.value)
        }

    private suspend fun awaitUntil(condition: () -> Boolean) {
        withTimeout(2_000) {
            while (!condition()) {
                yield()
            }
        }
    }
}

private class FakeConnectionSettingsStore : ConnectionSettingsStore {
    val mutableSettings =
        MutableStateFlow(
            ConnectionSettings("http://ha.local:8123", "https://ha.example.com", "HomeWifi"),
        )
    override val settings: Flow<ConnectionSettings> = mutableSettings

    override suspend fun save(settings: ConnectionSettings) {
        mutableSettings.value = settings
    }
}

private class FakeSsidProvider : SsidProvider {
    val mutableSsid = MutableStateFlow<String?>("HomeWifi")
    override val ssid: Flow<String?> = mutableSsid
}
