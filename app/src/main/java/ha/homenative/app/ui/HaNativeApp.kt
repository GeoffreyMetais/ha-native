package ha.homenative.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ha.homenative.core.domain.HomeAssistantRepository
import ha.homenative.core.domain.SessionStore
import ha.homenative.core.model.ConnectionState
import ha.homenative.feature.onboarding.OnboardingScreen
import ha.homenative.feature.onboarding.OnboardingViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun HaNativeApp() {
    val repository = koinInject<HomeAssistantRepository>()
    val sessionStore = koinInject<SessionStore>()
    val onboardingViewModel = koinViewModel<OnboardingViewModel>()
    val state by repository.state.collectAsStateWithLifecycle()
    val savedCredentials by sessionStore.credentials.collectAsStateWithLifecycle(initialValue = null)

    LaunchedEffect(savedCredentials) {
        val credentials = savedCredentials ?: return@LaunchedEffect
        if (repository.state.value.connection != ConnectionState.Authenticated &&
            repository.state.value.entities.isEmpty()
        ) {
            runCatching { repository.connect(credentials) }
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            when {
                state.connection == ConnectionState.Authenticated || state.entities.isNotEmpty() ->
                    ConnectedPlaceholder(state)
                savedCredentials != null && state.connection == ConnectionState.Connecting ->
                    LoadingPlaceholder()
                else -> OnboardingScreen(onboardingViewModel)
            }
        }
    }
}

@Composable
private fun ConnectedPlaceholder(state: ha.homenative.core.model.HomeAssistantState) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Home Assistant")
        Text("${state.entities.size} entités disponibles")
        if (state.connection is ConnectionState.Error) {
            Text("Connexion perdue ; reconnexion…")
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
