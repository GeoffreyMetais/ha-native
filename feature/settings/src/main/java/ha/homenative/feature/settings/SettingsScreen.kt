@file:OptIn(ExperimentalMaterial3Api::class)

package ha.homenative.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ha.homenative.core.model.AppThemeMode

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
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
