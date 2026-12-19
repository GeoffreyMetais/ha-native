package ha.homenative.core.model

data class EntityState(
    val entityId: String,
    val state: String,
    val attributes: Map<String, Any?> = emptyMap(),
    val lastChanged: String? = null,
    val lastUpdated: String? = null,
) {
    val domain: String
        get() = entityId.substringBefore('.')

    val friendlyName: String?
        get() = stringAttribute("friendly_name")

    fun stringAttribute(name: String): String? = attributes[name] as? String

    fun intAttribute(name: String): Int? = (attributes[name] as? Number)?.toInt()

    fun doubleAttribute(name: String): Double? = (attributes[name] as? Number)?.toDouble()

    fun booleanAttribute(name: String): Boolean? = attributes[name] as? Boolean

    fun stringListAttribute(name: String): List<String>? = (attributes[name] as? List<*>)?.filterIsInstance<String>()

    fun numberListAttribute(name: String): List<Double>? = (attributes[name] as? List<*>)?.mapNotNull { (it as? Number)?.toDouble() }
}
