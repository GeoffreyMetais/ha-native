package ha.homenative.core.domain

import ha.homenative.core.model.EntityState
import ha.homenative.core.model.ResolvedEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityFilterTest {
    private val entities =
        listOf(
            entity("light.salon", "on", "Lampe", "salon", "Salon"),
            entity("cover.salon", "open", "Volet", "salon", "Salon"),
            entity("switch.bureau", "off", "Prise", "bureau", "Bureau"),
            entity("sensor.hall", "19.5", "Température", null, null),
        )

    @Test
    fun `filters by area domain and quick state`() {
        val salonLights =
            EntityFilter.filter(
                entities,
                emptySet(),
                EntityFilterCriteria(areaId = "salon", domain = "light", quickFilter = EntityQuickFilter.LIGHTS_ON),
            )
        val openCovers =
            EntityFilter.filter(
                entities,
                emptySet(),
                EntityFilterCriteria(quickFilter = EntityQuickFilter.COVERS_OPEN),
            )

        assertEquals(listOf("light.salon"), salonLights.map { it.entityId })
        assertEquals(listOf("cover.salon"), openCovers.map { it.entityId })
    }

    @Test
    fun `filters favorites and unassigned area`() {
        val favorites =
            EntityFilter.filter(
                entities,
                setOf("switch.bureau"),
                EntityFilterCriteria(favoritesOnly = true),
            )
        val unassigned =
            EntityFilter.filter(
                entities,
                emptySet(),
                EntityFilterCriteria(areaId = EntityFilter.UNASSIGNED_AREA_ID),
            )

        assertEquals(listOf("switch.bureau"), favorites.map { it.entityId })
        assertEquals(listOf("sensor.hall"), unassigned.map { it.entityId })
    }

    @Test
    fun `search matches name id and area`() {
        assertEquals(
            listOf("switch.bureau"),
            EntityFilter.filter(entities, emptySet(), EntityFilterCriteria(query = "prise")).map { it.entityId },
        )
        assertEquals(
            listOf("switch.bureau"),
            EntityFilter.filter(entities, emptySet(), EntityFilterCriteria(query = "bureau")).map { it.entityId },
        )
        assertEquals(
            listOf("light.salon"),
            EntityFilter.filter(entities, emptySet(), EntityFilterCriteria(query = "light.salon")).map { it.entityId },
        )
    }

    private fun entity(
        id: String,
        state: String,
        name: String,
        areaId: String?,
        areaName: String?,
    ) = ResolvedEntity(
        EntityState(id, state),
        areaId,
        areaName,
        null,
        name,
    )
}
