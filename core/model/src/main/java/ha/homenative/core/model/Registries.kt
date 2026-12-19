package ha.homenative.core.model

data class Area(
    val areaId: String,
    val name: String,
    val icon: String? = null,
    val floorId: String? = null,
)

data class Device(
    val id: String,
    val name: String?,
    val areaId: String? = null,
    val manufacturer: String? = null,
    val model: String? = null,
)

data class EntityRegistryEntry(
    val entityId: String,
    val deviceId: String? = null,
    val areaId: String? = null,
    val name: String? = null,
    val originalName: String? = null,
    val disabledBy: String? = null,
    val hiddenBy: String? = null,
)

data class ResolvedEntity(
    val state: EntityState,
    val areaId: String?,
    val areaName: String?,
    val deviceId: String?,
    val name: String,
) {
    val entityId: String
        get() = state.entityId

    val domain: String
        get() = state.domain
}
