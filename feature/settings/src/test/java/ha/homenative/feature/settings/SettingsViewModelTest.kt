package ha.homenative.feature.settings

import ha.homenative.core.domain.ConnectionSettingsRepository
import ha.homenative.core.domain.OAuth2Repository
import ha.homenative.core.domain.ThemeRepository
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.ConnectionSettings
import ha.homenative.core.model.HaThemeConfig
import ha.homenative.core.model.OAuth2Authorization
import ha.homenative.core.model.OAuth2Config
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun `OAuth start and callback delegate with pending authorization`() =
        settingsTest {
            val oauth = FakeOAuth2Repository()
            val viewModel = SettingsViewModel(FakeThemeRepository(), oauth)
            val config = OAuth2Config("https://ha.example.com", "client", "ha-native://oauth")

            viewModel.startOAuth(config)
            runCurrent()
            assertEquals("https://authorize", viewModel.oauthState.value.authorizationUrl)
            viewModel.onAuthorizationLaunched()
            assertNull(viewModel.oauthState.value.authorizationUrl)
            viewModel.completeOAuth("code", "expected")
            runCurrent()

            assertEquals("code", oauth.completedCode)
            assertEquals("expected", oauth.callbackState)
            assertTrue(viewModel.oauthState.value.success)
        }

    @Test
    fun `connection settings are saved through repository`() =
        settingsTest {
            val connections = FakeConnectionSettingsRepository()
            val viewModel = SettingsViewModel(FakeThemeRepository(), null, connections)
            val settings = ConnectionSettings("http://local", "https://external", "HomeWifi")

            viewModel.saveConnectionSettings(settings)
            runCurrent()

            assertEquals(settings, connections.updated)
            assertEquals("https://external", viewModel.selectedConnectionUrl.value)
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

private class FakeOAuth2Repository : OAuth2Repository {
    var completedCode: String? = null
    var callbackState: String? = null

    override suspend fun start(config: OAuth2Config): OAuth2Authorization = OAuth2Authorization("https://authorize", "expected", "verifier")

    override suspend fun complete(
        config: OAuth2Config,
        authorization: OAuth2Authorization,
        code: String,
        callbackState: String,
    ) {
        completedCode = code
        this.callbackState = callbackState
    }

    override suspend fun refresh(config: OAuth2Config) = Unit
}

private class FakeConnectionSettingsRepository : ConnectionSettingsRepository {
    private val mutableSettings = MutableStateFlow(ConnectionSettings())
    private val mutableSelectedUrl = MutableStateFlow<String?>("https://external")
    override val settings: StateFlow<ConnectionSettings> = mutableSettings.asStateFlow()
    override val selectedUrl: StateFlow<String?> = mutableSelectedUrl.asStateFlow()
    var updated: ConnectionSettings? = null

    override suspend fun update(settings: ConnectionSettings) {
        updated = settings
        mutableSettings.value = settings
    }
}
