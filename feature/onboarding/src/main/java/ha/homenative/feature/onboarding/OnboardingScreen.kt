package ha.homenative.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ha.homenative.core.domain.ConnectionError

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OnboardingContent(
        state = state,
        onUrlChange = viewModel::onUrlChange,
        onTokenChange = viewModel::onTokenChange,
        onTestConnection = viewModel::testConnection,
        modifier = modifier,
    )
}

@Composable
internal fun OnboardingContent(
    state: OnboardingUiState,
    onUrlChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onTestConnection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 480.dp)) {
            Text("HA Native", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedTextField(
                value = state.url,
                onValueChange = onUrlChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("URL Home Assistant") },
                placeholder = { Text("https://ha.local:8123") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = state.token,
                onValueChange = onTokenChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Jeton d’accès longue durée") },
                visualTransformation = PasswordVisualTransformation(),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onTestConnection,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isTesting,
            ) {
                if (state.isTesting) {
                    CircularProgressIndicator()
                } else {
                    Text("Tester la connexion")
                }
            }
            if (state.error != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.error.message(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (state.success) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Connexion réussie.")
            }
        }
    }
}

private fun ConnectionError.message(): String =
    when (this) {
        ConnectionError.InvalidUrl -> "URL invalide."
        ConnectionError.Authentication -> "Authentification refusée. Vérifiez le jeton."
        ConnectionError.Dns -> "Serveur introuvable. Vérifiez l’URL et le DNS."
        ConnectionError.Tls -> "Erreur TLS. Vérifiez le certificat."
        ConnectionError.Timeout -> "La connexion a expiré."
        ConnectionError.Network -> "Erreur réseau."
        ConnectionError.Protocol -> "Réponse Home Assistant invalide."
        ConnectionError.Http -> "Erreur HTTP."
        ConnectionError.Unknown -> "Erreur de connexion inconnue."
    }
