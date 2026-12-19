@file:OptIn(ExperimentalMaterial3Api::class)

package ha.homenative.feature.controls

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import ha.homenative.core.model.EntityAction
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.ResolvedEntity
import kotlin.math.roundToInt
import kotlin.ranges.ClosedFloatingPointRange

@Composable
fun EntityTile(
    entity: ResolvedEntity,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAction: (EntityAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val enabled = entity.state.state != "unavailable"
    val performAction: (EntityAction) -> Unit = { action ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onAction(action)
    }
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = domainIcon(entity.domain),
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entity.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${entity.areaName ?: entity.entityId} · ${entity.state.state}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleFavorite()
                    },
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            when (entity.domain) {
                "light" -> LightControls(entity.state, enabled, performAction)
                "cover" -> CoverControls(entity.state, enabled, performAction)
                "switch", "input_boolean" -> SwitchControls(entity.state, enabled, performAction)
                "button" -> ButtonControl(enabled, performAction)
                "climate" -> ClimateControls(entity.state, enabled, performAction)
                "sensor", "binary_sensor" -> SensorContent(entity.state)
                else -> Text(entity.state.state)
            }
        }
    }
}

@Composable
private fun LightControls(
    state: EntityState,
    enabled: Boolean,
    onAction: (EntityAction) -> Unit,
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onAction(EntityAction.Toggle) }, enabled = enabled) {
            Icon(Icons.Default.Lightbulb, contentDescription = "Allumer ou éteindre")
        }
        Text(state.state, modifier = Modifier.weight(1f))
        TextButton(onClick = { showSettings = true }, enabled = enabled) {
            Text("Réglages")
        }
    }
    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }) {
            LightSettings(state, onAction)
        }
    }
}

@Composable
private fun LightSettings(
    state: EntityState,
    onAction: (EntityAction) -> Unit,
) {
    val color = state.numberListAttribute("hs_color").orEmpty()
    var brightness by remember(state) {
        mutableFloatStateOf(state.intAttribute("brightness")?.toFloat() ?: 0f)
    }
    var kelvin by remember(state) {
        mutableFloatStateOf(state.intAttribute("color_temp_kelvin")?.toFloat() ?: 3_200f)
    }
    var hue by remember(state) {
        mutableFloatStateOf(color.getOrNull(0)?.toFloat() ?: 0f)
    }
    var saturation by remember(state) {
        mutableFloatStateOf(color.getOrNull(1)?.toFloat() ?: 100f)
    }
    val minimumKelvin = state.intAttribute("min_color_temp_kelvin") ?: 2_200
    val maximumKelvin = state.intAttribute("max_color_temp_kelvin") ?: 6_500
    Column(
        modifier =
            Modifier
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Lumière", style = MaterialTheme.typography.titleLarge)
        LabeledSlider(
            label = "Luminosité",
            value = brightness,
            valueRange = 0f..255f,
            onValueChange = { brightness = it },
            onValueChangeFinished = { onAction(EntityAction.SetBrightness(brightness.roundToInt())) },
        )
        LabeledSlider(
            label = "Température de couleur (K)",
            value = kelvin,
            valueRange = minimumKelvin.toFloat()..maximumKelvin.toFloat(),
            onValueChange = { kelvin = it },
            onValueChangeFinished = { onAction(EntityAction.SetColorTemperature(kelvin.roundToInt())) },
        )
        LabeledSlider(
            label = "Teinte",
            value = hue,
            valueRange = 0f..360f,
            onValueChange = { hue = it },
            onValueChangeFinished = {
                onAction(EntityAction.SetColor(hue.toDouble(), saturation.toDouble()))
            },
        )
        LabeledSlider(
            label = "Saturation",
            value = saturation,
            valueRange = 0f..100f,
            onValueChange = { saturation = it },
            onValueChangeFinished = {
                onAction(EntityAction.SetColor(hue.toDouble(), saturation.toDouble()))
            },
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Text("$label : ${value.roundToInt()}")
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}

@Composable
private fun CoverControls(
    state: EntityState,
    enabled: Boolean,
    onAction: (EntityAction) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = { onAction(EntityAction.OpenCover) }, enabled = enabled) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Ouvrir")
        }
        IconButton(onClick = { onAction(EntityAction.StopCover) }, enabled = enabled) {
            Icon(Icons.Default.Stop, contentDescription = "Arrêter")
        }
        IconButton(onClick = { onAction(EntityAction.CloseCover) }, enabled = enabled) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Fermer")
        }
    }
    val position = state.intAttribute("current_position")
    if (position != null) {
        var sliderPosition by remember(state) { mutableFloatStateOf(position.toFloat()) }
        Text("Position : ${sliderPosition.roundToInt()} %")
        Slider(
            value = sliderPosition,
            onValueChange = { sliderPosition = it },
            valueRange = 0f..100f,
            onValueChangeFinished = { onAction(EntityAction.SetCoverPosition(sliderPosition.roundToInt())) },
            enabled = enabled,
        )
    }
}

@Composable
private fun SwitchControls(
    state: EntityState,
    enabled: Boolean,
    onAction: (EntityAction) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(state.state, modifier = Modifier.weight(1f))
        Switch(
            checked = state.state == "on",
            onCheckedChange = { onAction(EntityAction.Toggle) },
            enabled = enabled,
        )
    }
}

@Composable
private fun ButtonControl(
    enabled: Boolean,
    onAction: (EntityAction) -> Unit,
) {
    Button(onClick = { onAction(EntityAction.Press) }, enabled = enabled) {
        Text("Appuyer")
    }
}

@Composable
private fun ClimateControls(
    state: EntityState,
    enabled: Boolean,
    onAction: (EntityAction) -> Unit,
) {
    val current = state.doubleAttribute("current_temperature")
    val target = state.doubleAttribute("temperature") ?: 20.0
    val step = state.doubleAttribute("target_temp_step") ?: 0.5
    Text("Actuelle : ${current ?: "—"} ; consigne : $target")
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = { onAction(EntityAction.SetTemperature(target - step)) },
            enabled = enabled,
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Diminuer la consigne")
        }
        Text("$target", modifier = Modifier.weight(1f))
        IconButton(
            onClick = { onAction(EntityAction.SetTemperature(target + step)) },
            enabled = enabled,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Augmenter la consigne")
        }
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.stringListAttribute("hvac_modes").orEmpty().forEach { mode ->
            FilterChip(
                selected = state.state == mode,
                onClick = { onAction(EntityAction.SetHvacMode(mode)) },
                label = { Text(mode) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun SensorContent(state: EntityState) {
    val unit = state.stringAttribute("unit_of_measurement")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Info, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("${state.state}${if (unit != null) " $unit" else ""}")
    }
}

private fun domainIcon(domain: String): ImageVector =
    when (domain) {
        "light" -> Icons.Default.Lightbulb
        "climate" -> Icons.Default.Thermostat
        "sensor", "binary_sensor" -> Icons.Default.Info
        "cover" -> Icons.Default.KeyboardArrowUp
        else -> Icons.Default.PowerSettingsNew
    }
