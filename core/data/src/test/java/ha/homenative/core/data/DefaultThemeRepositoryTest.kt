package ha.homenative.core.data

import ha.homenative.core.domain.HaEvent
import ha.homenative.core.domain.ThemeModeStore
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.HaThemeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultThemeRepositoryTest {
    @Test
    fun `loads themes subscribes and persists mode`() =
        runTest {
            val gateway = FakeGateway()
            val store = FakeThemeModeStore()
            val repository = DefaultThemeRepository(gateway, store, backgroundScope)

            repository.refresh()
            assertEquals(gateway.themeConfig, repository.config.value)
            assertTrue(gateway.subscriptions.contains("themes_updated"))
            repository.setMode(AppThemeMode.HA_DARK)
            yield()

            assertEquals(AppThemeMode.HA_DARK, store.mutableMode.value)
            assertEquals(AppThemeMode.HA_DARK, repository.mode.value)
        }

    @Test
    fun `theme event refreshes current configuration`() =
        runTest {
            val gateway = FakeGateway()
            val repository = DefaultThemeRepository(gateway, FakeThemeModeStore(), backgroundScope)
            repository.refresh()
            yield()
            val updated = HaThemeConfig("other", "other", emptyMap())
            gateway.themeConfig = updated

            gateway.events.emit(HaEvent.ThemesChanged)

            awaitUntil { gateway.themeRequests >= 2 }
            assertEquals(updated, repository.config.value)
        }

    private suspend fun awaitUntil(condition: () -> Boolean) {
        withTimeout(2_000) {
            while (!condition()) {
                yield()
            }
        }
    }
}

private class FakeThemeModeStore : ThemeModeStore {
    val mutableMode = MutableStateFlow(AppThemeMode.SYSTEM)
    override val mode: Flow<AppThemeMode> = mutableMode

    override suspend fun setMode(mode: AppThemeMode) {
        mutableMode.value = mode
    }
}
