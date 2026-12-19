package ha.homenative.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ha.homenative.core.designsystem.HaNativeTheme
import ha.homenative.core.domain.HomeAssistantRepository
import ha.homenative.core.domain.SessionStore
import ha.homenative.core.domain.ThemeRepository
import ha.homenative.core.model.ConnectionState
import ha.homenative.feature.home.HomeScreen
import ha.homenative.feature.home.HomeViewModel
import ha.homenative.feature.onboarding.OnboardingScreen
import ha.homenative.feature.onboarding.OnboardingViewModel
import ha.homenative.feature.settings.SettingsScreen
import ha.homenative.feature.settings.SettingsViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun HaNativeApp() {
    val repository = koinInject<HomeAssistantRepository>()
    val sessionStore = koinInject<SessionStore>()
    val themeRepository = koinInject<ThemeRepository>()
    val onboardingViewModel = koinViewModel<OnboardingViewModel>()
    val homeViewModel = koinViewModel<HomeViewModel>()
    val settingsViewModel = koinViewModel<SettingsViewModel>()
    val state by repository.state.collectAsStateWithLifecycle()
    val savedCredentials by sessionStore.credentials.collectAsStateWithLifecycle(initialValue = null)
    val themeConfig by themeRepository.config.collectAsStateWithLifecycle()
    val themeMode by themeRepository.mode.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(savedCredentials) {
        val credentials = savedCredentials ?: return@LaunchedEffect
        if (repository.state.value.connection != ConnectionState.Authenticated &&
            repository.state.value.entities.isEmpty()
        ) {
            runCatching { repository.connect(credentials) }
        }
    }
    LaunchedEffect(state.connection) {
        if (state.connection == ConnectionState.Authenticated) {
            runCatching { themeRepository.refresh() }
        }
    }

    HaNativeTheme(config = themeConfig, mode = themeMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            when {
                showSettings -> SettingsScreen(settingsViewModel) { showSettings = false }
                state.connection == ConnectionState.Authenticated || state.entities.isNotEmpty() ->
                    HomeScreen(homeViewModel) { showSettings = true }
                savedCredentials != null && state.connection == ConnectionState.Connecting ->
                    LoadingPlaceholder()
                else -> OnboardingScreen(onboardingViewModel)
            }
        }
    }
}

@Composable
private fun LoadingPlaceholder() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
    }
}
