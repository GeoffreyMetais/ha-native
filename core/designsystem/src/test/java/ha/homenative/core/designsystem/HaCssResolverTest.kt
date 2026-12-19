package ha.homenative.core.designsystem

import ha.homenative.core.model.HaColor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class HaCssResolverTest {
    private val resolver = HaCssResolver()

    @Test
    fun `resolves nested variables recursively`() {
        val color =
            resolver.resolveColor(
                "var(--alias)",
                mapOf(
                    "--base-accent" to "#88c0d0",
                    "--primary-color" to "var(--base-accent)",
                    "--alias" to "var(--primary-color)",
                ),
            )

        assertEquals(0x88 / 255f, color?.red ?: 0f, 0.0001f)
        assertEquals(0xc0 / 255f, color?.green ?: 0f, 0.0001f)
        assertEquals(0xd0 / 255f, color?.blue ?: 0f, 0.0001f)
    }

    @Test
    fun `supports RGB RRGGBB and AARRGGBB hex formats`() {
        val short = resolver.resolveColor("#abc")
        val long = resolver.resolveColor("#112233")
        val alpha = resolver.resolveColor("#80112233")

        assertEquals(0xaa / 255f, short?.red ?: 0f, 0.0001f)
        assertEquals(0xbb / 255f, short?.green ?: 0f, 0.0001f)
        assertEquals(0xcc / 255f, short?.blue ?: 0f, 0.0001f)
        assertEquals(0x11 / 255f, long?.red ?: 0f, 0.0001f)
        assertEquals(0x80 / 255f, alpha?.alpha ?: 0f, 0.0001f)
        assertEquals(0x11 / 255f, alpha?.red ?: 0f, 0.0001f)
    }

    @Test
    fun `supports rgb and rgba functions`() {
        val rgb = resolver.resolveColor("rgb(129, 161, 193)")
        val rgba = resolver.resolveColor("rgba(46, 52, 64, 0.7)")

        assertEquals(129 / 255f, rgb?.red ?: 0f, 0.0001f)
        assertEquals(161 / 255f, rgb?.green ?: 0f, 0.0001f)
        assertEquals(193 / 255f, rgb?.blue ?: 0f, 0.0001f)
        assertEquals(0.7f, rgba?.alpha ?: 0f, 0.0001f)
        assertEquals(46 / 255f, rgba?.red ?: 0f, 0.0001f)
    }

    @Test
    fun `supports HSL function`() {
        val color = resolver.resolveColor("hsl(220, 16%, 22%)")

        assertEquals(0.1848f, color?.red ?: 0f, 0.001f)
        assertEquals(0.2083f, color?.green ?: 0f, 0.001f)
        assertEquals(0.2552f, color?.blue ?: 0f, 0.001f)
        assertEquals(1f, color?.alpha ?: 0f, 0.0001f)
    }

    @Test
    fun `cycles resolve to null and preserve fallback`() {
        val variables =
            mapOf(
                "--cyclic-a" to "var(--cyclic-b)",
                "--cyclic-b" to "var(--cyclic-a)",
            )
        val fallback = HaColor(1f, 0.1f, 0.2f, 0.3f)
        val resolved = resolver.resolve(variables, mapOf("cyclic-a" to fallback))

        assertNull(resolver.resolveColor("var(--cyclic-a)", variables))
        assertEquals(fallback, resolved.colors["cyclic-a"])
    }

    @Test
    fun `invalid values preserve fallback and missing variables support fallback`() {
        val fallback = HaColor(1f, 0.4f, 0.5f, 0.6f)
        val resolved =
            resolver.resolve(
                mapOf(
                    "primary-color" to "color-mix(in srgb, #88c0d0 50%, white)",
                    "accent-color" to "#GG0000",
                ),
                mapOf("primary-color" to fallback),
            )

        assertEquals(fallback, resolved.colors["primary-color"])
        assertFalse(resolved.colors.containsKey("accent-color"))
        assertEquals(1f, resolver.resolveColor("var(--missing, #fff)")?.red ?: 0f, 0.0001f)
    }

    @Test
    fun `resolves card radius and rejects invalid radius`() {
        assertEquals(16f, resolver.resolveRadius("16px") ?: 0f, 0.0001f)
        assertEquals(12f, resolver.resolveRadius("var(--radius)", mapOf("--radius" to "12dp")) ?: 0f, 0.0001f)
        assertNull(resolver.resolveRadius("large"))
    }

    @Test
    fun `resolves common Home Assistant theme fixture`() {
        val resolved = resolver.resolve(fixtureVariables("dark"))

        assertEquals(0x88 / 255f, resolved.colors["primary-color"]?.red ?: 0f, 0.0001f)
        assertEquals(0x3b / 255f, resolved.colors["card-background-color"]?.red ?: 0f, 0.0001f)
        assertEquals(16f, resolved.cardBorderRadiusDp ?: 0f, 0.0001f)
        assertFalse(resolved.colors.containsKey("unsupported-color"))
        assertFalse(resolved.colors.containsKey("cyclic-a"))
    }

    private fun fixtureVariables(mode: String): Map<String, String> {
        val text = requireNotNull(javaClass.getResource("/fixtures/ws_get_themes.json")).readText()
        val root = Json.parseToJsonElement(text).jsonObject
        val theme =
            root.getValue("result").jsonObject
                .getValue("themes").jsonObject
                .getValue("nord_custom").jsonObject
        val base =
            theme
                .filterKeys { it != "modes" }
                .mapValues { it.value.jsonPrimitive.content }
        val modeVariables =
            theme.getValue("modes").jsonObject
                .getValue(mode).jsonObject
                .mapValues { it.value.jsonPrimitive.content }
        return base + modeVariables
    }
}
