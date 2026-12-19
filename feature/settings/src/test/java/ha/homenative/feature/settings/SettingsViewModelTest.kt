package ha.homenative.feature.settings

import ha.homenative.core.domain.ThemeRepository
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.HaThemeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @Test
    fun `mode selection and refresh delegate to repository`() =
        settingsTest {
            val repository = FakeThemeRepository()
            val viewModel = SettingsViewModel(repository)

            viewModel.setMode(AppThemeMode.HA_AUTO)
            viewModel.refreshThemes()
            runCurrent()

            assertEquals(AppThemeMode.HA_AUTO, repository.mutableMode.value)
            assertEquals(1, repository.refreshCount)
        }

    private fun settingsTest(block: suspend TestScope.() -> Unit) =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                block()
            } finally {
                Dispatchers.resetMain()
            }
        }
}

private class FakeThemeRepository : ThemeRepository {
    val mutableConfig = MutableStateFlow<HaThemeConfig?>(null)
    val mutableMode = MutableStateFlow(AppThemeMode.SYSTEM)
    override val config: StateFlow<HaThemeConfig?> = mutableConfig.asStateFlow()
    override val mode: StateFlow<AppThemeMode> = mutableMode.asStateFlow()
    var refreshCount = 0

    override suspend fun refresh() {
        refreshCount += 1
    }

    override suspend fun setMode(mode: AppThemeMode) {
        mutableMode.value = mode
    }
}
