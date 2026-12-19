package ha.homenative.app.widget

import ha.homenative.core.model.EntityState
import ha.homenative.core.model.HomeAssistantState
import ha.homenative.core.model.ResolvedEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteWidgetMapperTest {
    @Test
    fun `maps only favorites sorted by name`() {
        val state =
            HomeAssistantState(
                entities =
                    listOf(
                        entity("cover.salon", "open", "Volet"),
                        entity("sensor.salon", "19.5", "Température"),
                        entity("light.salon", "on", "Lampe"),
                    ),
                favorites = setOf("cover.salon", "light.salon"),
            )

        val entries = FavoriteWidgetMapper.map(state)

        assertEquals(listOf("light.salon", "cover.salon"), entries.map { it.entityId })
        assertEquals(listOf("Lampe", "Volet"), entries.map { it.name })
        assertEquals(listOf("on", "open"), entries.map { it.state })
    }

    @Test
    fun `returns empty list without favorites`() {
        assertTrue(FavoriteWidgetMapper.map(HomeAssistantState()).isEmpty())
    }

    private fun entity(
        id: String,
        state: String,
        name: String,
    ) = ResolvedEntity(EntityState(id, state), null, null, null, name)
}
