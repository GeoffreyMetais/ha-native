package ha.homenative.core.network

import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.model.Area
import ha.homenative.core.model.Device
import ha.homenative.core.model.EntityRegistryEntry
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.HaTheme
import ha.homenative.core.model.HaThemeConfig
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

internal fun JsonElement.toDomainValue(): Any? =
    when (this) {
        is JsonObject -> mapValues { it.value.toDomainValue() }
        is JsonArray -> map { it.toDomainValue() }
        is JsonPrimitive ->
            when {
                isString -> content
                booleanOrNull != null -> booleanOrNull
                longOrNull != null -> longOrNull
                doubleOrNull != null -> doubleOrNull
                else -> content
            }
        JsonNull -> null
    }

internal fun Any?.toJsonElement(): JsonElement =
    when (this) {
        null -> JsonNull
        is JsonElement -> this
        is String -> JsonPrimitive(this)
        is Number -> JsonPrimitive(this)
        is Boolean -> JsonPrimitive(this)
        is Map<*, *> -> JsonObject(entries.associate { (key, value) -> key.toString() to value.toJsonElement() })
        is Iterable<*> -> JsonArray(map { it.toJsonElement() })
        else -> JsonPrimitive(toString())
    }

internal fun JsonObject.toEntityState(): EntityState =
    EntityState(
        entityId = requiredString("entity_id"),
        state = requiredString("state"),
        attributes = (this["attributes"] as? JsonObject)?.mapValues { it.value.toDomainValue() } ?: emptyMap(),
        lastChanged = this["last_changed"]?.toDomainValue() as? String,
        lastUpdated = this["last_updated"]?.toDomainValue() as? String,
    )

internal fun JsonObject.toArea(): Area =
    Area(
        areaId = requiredString("area_id"),
        name = requiredString("name"),
        icon = this["icon"]?.toDomainValue() as? String,
        floorId = this["floor_id"]?.toDomainValue() as? String,
    )

internal fun JsonObject.toDevice(): Device =
    Device(
        id = requiredString("id"),
        name = this["name"]?.toDomainValue() as? String,
        areaId = this["area_id"]?.toDomainValue() as? String,
        manufacturer = this["manufacturer"]?.toDomainValue() as? String,
        model = this["model"]?.toDomainValue() as? String,
    )

internal fun JsonObject.toEntityRegistryEntry(): EntityRegistryEntry =
    EntityRegistryEntry(
        entityId = requiredString("entity_id"),
        deviceId = this["device_id"]?.toDomainValue() as? String,
        areaId = this["area_id"]?.toDomainValue() as? String,
        name = this["name"]?.toDomainValue() as? String,
        originalName = this["original_name"]?.toDomainValue() as? String,
        disabledBy = this["disabled_by"]?.toDomainValue() as? String,
        hiddenBy = this["hidden_by"]?.toDomainValue() as? String,
    )

internal fun JsonObject.toHaThemeConfig(): HaThemeConfig {
    val defaultTheme = requiredString("default_theme")
    val themes =
        this["themes"]?.jsonObject.orEmpty().mapValues { (_, value) ->
            val theme = value.jsonObject
            val variables =
                theme
                    .filterKeys { it != "modes" }
                    .mapValues { it.value.jsonPrimitive.content }
            val modes =
                theme["modes"]?.jsonObject.orEmpty().mapValues { (_, mode) ->
                    mode.jsonObject.mapValues { it.value.jsonPrimitive.content }
                }
            HaTheme(variables = variables, modes = modes)
        }
    return HaThemeConfig(
        defaultTheme = defaultTheme,
        defaultDarkTheme = this["default_dark_theme"]?.jsonPrimitive?.content ?: defaultTheme,
        themes = themes,
    )
}

private fun JsonObject.requiredString(key: String): String =
    this[key]?.toDomainValue() as? String
        ?: throw HomeAssistantException(ConnectionError.Protocol, "Missing $key")
