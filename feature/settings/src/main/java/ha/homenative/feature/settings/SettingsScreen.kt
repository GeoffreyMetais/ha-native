@file:OptIn(ExperimentalMaterial3Api::class)

package ha.homenative.feature.settings

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.ConnectionSettings
import ha.homenative.core.model.OAuth2Config

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val connectionSettings by viewModel.connectionSettings.collectAsStateWithLifecycle()
    val selectedUrl by viewModel.selectedConnectionUrl.collectAsStateWithLifecycle()
    val oauthState by viewModel.oauthState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var localUrl by rememberSaveable { mutableStateOf("") }
    var externalUrl by rememberSaveable { mutableStateOf("") }
    var localSsid by rememberSaveable { mutableStateOf("") }
    var oauthBaseUrl by rememberSaveable { mutableStateOf("") }
    var oauthClientId by rememberSaveable { mutableStateOf("ha-native-client") }
    var oauthRedirectUri by rememberSaveable { mutableStateOf("ha-native://oauth") }
    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { _ -> }

    LaunchedEffect(connectionSettings) {
        localUrl = connectionSettings.localUrl.orEmpty()
        externalUrl = connectionSettings.externalUrl.orEmpty()
        localSsid = connectionSettings.localSsid.orEmpty()
    }
    LaunchedEffect(selectedUrl) {
        if (oauthBaseUrl.isEmpty()) {
            oauthBaseUrl = selectedUrl.orEmpty()
        }
    }
    LaunchedEffect(oauthState.authorizationUrl) {
        val url = oauthState.authorizationUrl ?: return@LaunchedEffect
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
        viewModel.onAuthorizationLaunched()
    }
    val oauthConfig = OAuth2Config(oauthBaseUrl, oauthClientId, oauthRedirectUri)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paramètres") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
            )
        },
    ) { scaffoldPadding ->
        Column(
            modifier =
                Modifier
                    .padding(scaffoldPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
        ) {
            Text("Thème", style = MaterialTheme.typography.titleLarge)
            AppThemeMode.entries.forEach { option ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setMode(option) }
                            .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = mode == option,
                        onClick = { viewModel.setMode(option) },
                    )
                    Text(option.label())
                }
            }
            Button(onClick = viewModel::refreshThemes) {
                Text("Actualiser les thèmes")
            }
            if (config != null) {
                Text(
                    "Thèmes HA : ${config?.defaultTheme} / ${config?.defaultDarkTheme}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("URL locale / externe", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = localUrl,
                onValueChange = { localUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("URL locale") },
            )
            OutlinedTextField(
                value = externalUrl,
                onValueChange = { externalUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("URL externe") },
            )
            OutlinedTextField(
                value = localSsid,
                onValueChange = { localSsid = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("SSID du réseau local") },
            )
            Text("URL sélectionnée : ${selectedUrl ?: "aucune"}")
            Button(
                onClick = {
                    viewModel.saveConnectionSettings(ConnectionSettings(localUrl, externalUrl, localSsid))
                },
            ) {
                Text("Enregistrer les URL")
            }
            Button(
                onClick = {
                    val permissions =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
                        } else {
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    permissionLauncher.launch(permissions)
                },
            ) {
                Text("Autoriser l’accès au SSID")
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("OAuth2", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = oauthBaseUrl,
                onValueChange = { oauthBaseUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("URL Home Assistant OAuth2") },
            )
            OutlinedTextField(
                value = oauthClientId,
                onValueChange = { oauthClientId = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Client ID") },
            )
            OutlinedTextField(
                value = oauthRedirectUri,
                onValueChange = { oauthRedirectUri = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Redirect URI") },
            )
            Button(
                onClick = { viewModel.startOAuth(oauthConfig) },
                enabled = !oauthState.isLoading,
            ) {
                Text("Se connecter avec OAuth2")
            }
            Button(
                onClick = { viewModel.refreshOAuth(oauthConfig) },
                enabled = !oauthState.isLoading,
            ) {
                Text("Renouveler le jeton OAuth2")
            }
            if (oauthState.error != null) {
                Text("Erreur OAuth2 : ${oauthState.error}", color = MaterialTheme.colorScheme.error)
            }
            if (oauthState.success) {
                Text("Authentification OAuth2 réussie.")
            }
        }
    }
}

private fun AppThemeMode.label(): String =
    when (this) {
        AppThemeMode.SYSTEM -> "Material You (Système)"
        AppThemeMode.HA_LIGHT -> "Home Assistant (Light)"
        AppThemeMode.HA_DARK -> "Home Assistant (Dark)"
        AppThemeMode.HA_AUTO -> "Home Assistant (Auto)"
    }
