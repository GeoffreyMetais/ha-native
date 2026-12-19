package ha.homenative.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object Fixtures {
    private val json = Json

    fun text(name: String): String = requireNotNull(Fixtures::class.java.getResource("/fixtures/$name")).readText()

    fun auth(type: String): String {
        val root = json.parseToJsonElement(text("ws_auth_messages.json")).jsonObject
        return root.getValue(type).toString()
    }

    fun result(
        fixture: String,
        key: String? = null,
        id: Int,
    ): String {
        val root = json.parseToJsonElement(text(fixture)).jsonObject
        val message = if (key == null) root else root.getValue(key).jsonObject
        return JsonObject(message + ("id" to JsonPrimitive(id))).toString()
    }

    fun stateChanged(): String = text("ws_event_state_change.json")

    fun success(
        id: Int,
        result: kotlinx.serialization.json.JsonElement = JsonNull,
    ): String =
        JsonObject(
            mapOf(
                "id" to JsonPrimitive(id),
                "type" to JsonPrimitive("result"),
                "success" to JsonPrimitive(true),
                "result" to result,
            ),
        ).toString()
}

fun FakeHaSocket.useFixtureResponses() {
    emit(Fixtures.auth("auth_required"))
    onSend = { text ->
        val message = Json.parseToJsonElement(text).jsonObject
        val type = message.getValue("type").jsonPrimitive.content
        val id = message["id"]?.jsonPrimitive?.intOrNull
        when (type) {
            "auth" -> {
                val token = message.getValue("access_token").jsonPrimitive.content
                emit(Fixtures.auth(if (token == "bad") "auth_invalid" else "auth_ok"))
            }
            "get_states" -> emit(Fixtures.result("ws_get_states.json", id = requireNotNull(id)))
            "config/area_registry/list" ->
                emit(Fixtures.result("ws_registries.json", "areas", requireNotNull(id)))
            "config/device_registry/list" ->
                emit(Fixtures.result("ws_registries.json", "devices", requireNotNull(id)))
            "config/entity_registry/list" ->
                emit(Fixtures.result("ws_registries.json", "entities", requireNotNull(id)))
            "frontend/get_themes" -> emit(Fixtures.result("ws_get_themes.json", id = requireNotNull(id)))
            "subscribe_events", "call_service" -> emit(Fixtures.success(requireNotNull(id)))
        }
    }
}
