package ha.homenative.feature.controls

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.ResolvedEntity

class TileStateProvider : PreviewParameterProvider<String> {
    override val values: Sequence<String> = sequenceOf("on", "off", "unavailable")
}

@Preview(name = "Light")
@Composable
fun LightTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("light", state)
}

@Preview(name = "Cover")
@Composable
fun CoverTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("cover", state)
}

@Preview(name = "Switch")
@Composable
fun SwitchTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("switch", state)
}

@Preview(name = "Input boolean")
@Composable
fun InputBooleanTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("input_boolean", state)
}

@Preview(name = "Button")
@Composable
fun ButtonTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("button", state)
}

@Preview(name = "Climate")
@Composable
fun ClimateTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("climate", state)
}

@Preview(name = "Sensor")
@Composable
fun SensorTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("sensor", state)
}

@Preview(name = "Binary sensor")
@Composable
fun BinarySensorTilePreview(
    @PreviewParameter(TileStateProvider::class) state: String,
) {
    TilePreview("binary_sensor", state)
}

@Composable
private fun TilePreview(
    domain: String,
    state: String,
) {
    val attributes =
        when (domain) {
            "light" ->
                mapOf(
                    "brightness" to 180,
                    "color_temp_kelvin" to 3_200,
                    "min_color_temp_kelvin" to 2_200,
                    "max_color_temp_kelvin" to 6_500,
                    "hs_color" to listOf(210.0, 75.0),
                )
            "cover" -> mapOf("current_position" to 75)
            "climate" ->
                mapOf(
                    "current_temperature" to 19.5,
                    "temperature" to 20.5,
                    "target_temp_step" to 0.5,
                    "hvac_modes" to listOf("off", "heat", "auto"),
                )
            "sensor" -> mapOf("unit_of_measurement" to "°C", "device_class" to "temperature")
            else -> emptyMap()
        }
    val entity =
        ResolvedEntity(
            state = EntityState("$domain.preview", state, attributes),
            areaId = "salon",
            areaName = "Salon",
            deviceId = null,
            name = "Entité de démonstration",
        )
    MaterialTheme {
        Surface {
            EntityTile(
                entity = entity,
                isFavorite = true,
                onToggleFavorite = {},
                onAction = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
