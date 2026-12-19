package ha.homenative.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import ha.homenative.core.model.HaColor
import ha.homenative.core.model.ResolvedHaTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class HaThemeMapperTest {
    @Test
    fun `maps HA roles and preserves Material fallback`() {
        val fallback = darkColorScheme()
        val resolved =
            ResolvedHaTheme(
                colors =
                    mapOf(
                        "primary-color" to HaColor(1f, 0.1f, 0.2f, 0.3f),
                        "primary-background-color" to HaColor(1f, 0.4f, 0.5f, 0.6f),
                        "primary-text-color" to HaColor(1f, 0.7f, 0.8f, 0.9f),
                    ),
            )

        val scheme = HaThemeMapper.colorScheme(resolved, fallback)

        assertEquals(Color(0.1f, 0.2f, 0.3f, 1f), scheme.primary)
        assertEquals(Color(0.4f, 0.5f, 0.6f, 1f), scheme.background)
        assertEquals(Color(0.7f, 0.8f, 0.9f, 1f), scheme.onSurface)
        assertEquals(fallback.secondary, scheme.secondary)
        assertEquals(fallback.tertiary, scheme.tertiary)
    }
}
