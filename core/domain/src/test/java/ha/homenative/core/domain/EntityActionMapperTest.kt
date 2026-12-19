package ha.homenative.core.domain

import ha.homenative.core.model.EntityAction
import ha.homenative.core.model.EntityState
import ha.homenative.core.model.ResolvedEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EntityActionMapperTest {
    @Test
    fun `toggle maps optimistic state and service`() {
        val mapped = EntityActionMapper.map(light("on"), EntityAction.Toggle)

        assertEquals("off", mapped.optimisticState?.state)
        assertEquals("light", mapped.serviceCall.domain)
        assertEquals("turn_off", mapped.serviceCall.service)
        assertEquals("light.salon", mapped.serviceCall.target["entity_id"])
    }

    @Test
    fun `brightness maps value and target`() {
        val mapped = EntityActionMapper.map(light("off"), EntityAction.SetBrightness(180))

        assertEquals("on", mapped.optimisticState?.state)
        assertEquals(180, mapped.optimisticState?.intAttribute("brightness"))
        assertEquals(180, mapped.serviceCall.serviceData["brightness"])
        assertEquals("turn_on", mapped.serviceCall.service)
    }

    @Test
    fun `cover position maps attributes and service data`() {
        val entity =
            ResolvedEntity(
                EntityState("cover.salon", "closed", mapOf("current_position" to 0)),
                "salon",
                "Salon",
                null,
                "Volet",
            )
        val mapped = EntityActionMapper.map(entity, EntityAction.SetCoverPosition(75))

        assertEquals("open", mapped.optimisticState?.state)
        assertEquals(75, mapped.optimisticState?.intAttribute("current_position"))
        assertEquals("set_cover_position", mapped.serviceCall.service)
        assertEquals(75, mapped.serviceCall.serviceData["position"])
    }

    @Test
    fun `climate maps setpoint and HVAC mode`() {
        val entity =
            ResolvedEntity(
                EntityState("climate.salon", "heat", mapOf("temperature" to 20.0)),
                "salon",
                "Salon",
                null,
                "Thermostat",
            )
        val temperature = EntityActionMapper.map(entity, EntityAction.SetTemperature(21.5))
        val mode = EntityActionMapper.map(entity, EntityAction.SetHvacMode("auto"))

        assertEquals(21.5, temperature.serviceCall.serviceData["temperature"])
        assertEquals(21.5, temperature.optimisticState?.doubleAttribute("temperature"))
        assertEquals("hvac_mode", mode.serviceCall.serviceData.keys.single())
        assertEquals("auto", mode.serviceCall.serviceData["hvac_mode"])
        assertEquals("auto", mode.optimisticState?.state)
    }

    @Test
    fun `button press has no optimistic state`() {
        val entity =
            ResolvedEntity(
                EntityState("button.restart", "unknown"),
                null,
                null,
                null,
                "Restart",
            )
        val mapped = EntityActionMapper.map(entity, EntityAction.Press)

        assertNull(mapped.optimisticState)
        assertEquals("press", mapped.serviceCall.service)
    }

    private fun light(state: String) =
        ResolvedEntity(
            EntityState("light.salon", state, mapOf("brightness" to 100)),
            "salon",
            "Salon",
            null,
            "Lampe",
        )
}
