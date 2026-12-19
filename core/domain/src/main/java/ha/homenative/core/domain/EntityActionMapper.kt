package ha.homenative.core.domain

import ha.homenative.core.model.EntityAction
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.ResolvedEntity
import ha.homenative.core.model.ServiceCall

data class MappedEntityAction(
    val optimisticState: EntityState?,
    val serviceCall: ServiceCall,
)

object EntityActionMapper {
    fun map(
        entity: ResolvedEntity,
        action: EntityAction,
    ): MappedEntityAction {
        val state = entity.state
        return when (action) {
            EntityAction.Toggle -> {
                val newState = if (state.state == "on") "off" else "on"
                result(
                    entity,
                    service = if (newState == "on") "turn_on" else "turn_off",
                    optimisticState = state.copy(state = newState),
                )
            }
            is EntityAction.SetBrightness -> {
                val brightness = action.brightness.coerceIn(0, 255)
                result(
                    entity,
                    service = if (brightness == 0) "turn_off" else "turn_on",
                    serviceData = if (brightness == 0) emptyMap() else mapOf("brightness" to brightness),
                    optimisticState =
                        state.copy(
                            state = if (brightness == 0) "off" else "on",
                            attributes = state.attributes + ("brightness" to brightness),
                        ),
                )
            }
            is EntityAction.SetColorTemperature -> {
                val minimum = state.intAttribute("min_color_temp_kelvin") ?: 2_200
                val maximum = state.intAttribute("max_color_temp_kelvin") ?: 6_500
                val kelvin = action.kelvin.coerceIn(minimum, maximum)
                result(
                    entity,
                    service = "turn_on",
                    serviceData = mapOf("color_temp_kelvin" to kelvin),
                    optimisticState =
                        state.copy(
                            state = "on",
                            attributes =
                                state.attributes +
                                    mapOf(
                                        "color_temp_kelvin" to kelvin,
                                        "color_mode" to "color_temp",
                                    ),
                        ),
                )
            }
            is EntityAction.SetColor -> {
                val hue = action.hue.coerceIn(0.0, 360.0)
                val saturation = action.saturation.coerceIn(0.0, 100.0)
                val color = listOf(hue, saturation)
                result(
                    entity,
                    service = "turn_on",
                    serviceData = mapOf("hs_color" to color),
                    optimisticState =
                        state.copy(
                            state = "on",
                            attributes =
                                state.attributes +
                                    mapOf(
                                        "hs_color" to color,
                                        "color_mode" to "hs",
                                    ),
                        ),
                )
            }
            EntityAction.OpenCover -> result(entity, "open_cover", optimisticState = state.copy(state = "open"))
            EntityAction.CloseCover -> result(entity, "close_cover", optimisticState = state.copy(state = "closed"))
            EntityAction.StopCover -> result(entity, "stop_cover")
            is EntityAction.SetCoverPosition -> {
                val position = action.position.coerceIn(0, 100)
                result(
                    entity,
                    service = "set_cover_position",
                    serviceData = mapOf("position" to position),
                    optimisticState =
                        state.copy(
                            state = if (position == 0) "closed" else "open",
                            attributes = state.attributes + ("current_position" to position),
                        ),
                )
            }
            EntityAction.Press -> result(entity, "press")
            is EntityAction.SetTemperature -> {
                val minimum = state.doubleAttribute("min_temp") ?: 7.0
                val maximum = state.doubleAttribute("max_temp") ?: 35.0
                val temperature = action.temperature.coerceIn(minimum, maximum)
                result(
                    entity,
                    service = "set_temperature",
                    serviceData = mapOf("temperature" to temperature),
                    optimisticState =
                        state.copy(
                            attributes = state.attributes + ("temperature" to temperature),
                        ),
                )
            }
            is EntityAction.SetHvacMode -> {
                val modes = state.stringListAttribute("hvac_modes")
                require(modes == null || action.mode in modes) { "Unsupported HVAC mode" }
                result(
                    entity,
                    service = "set_hvac_mode",
                    serviceData = mapOf("hvac_mode" to action.mode),
                    optimisticState = state.copy(state = action.mode),
                )
            }
        }
    }

    private fun result(
        entity: ResolvedEntity,
        service: String,
        serviceData: Map<String, Any?> = emptyMap(),
        optimisticState: EntityState? = null,
    ) = MappedEntityAction(
        optimisticState = optimisticState,
        serviceCall =
            ServiceCall(
                domain = entity.domain,
                service = service,
                serviceData = serviceData,
                target = mapOf("entity_id" to entity.entityId),
            ),
    )
}
