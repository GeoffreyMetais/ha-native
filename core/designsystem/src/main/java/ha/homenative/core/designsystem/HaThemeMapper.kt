package ha.homenative.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import ha.homenative.core.model.HaColor
import ha.homenative.core.model.ResolvedHaTheme

object HaThemeMapper {
    fun colorScheme(
        resolved: ResolvedHaTheme,
        fallback: ColorScheme,
    ): ColorScheme {
        fun color(name: String): Color? = resolved.colors[name]?.toComposeColor()
        val primaryText = color("primary-text-color")
        return fallback.copy(
            primary = color("primary-color") ?: fallback.primary,
            secondary = color("accent-color") ?: fallback.secondary,
            background = color("primary-background-color") ?: fallback.background,
            surface = color("card-background-color") ?: fallback.surface,
            onBackground = primaryText ?: fallback.onBackground,
            onSurface = primaryText ?: fallback.onSurface,
            onSurfaceVariant = color("secondary-text-color") ?: fallback.onSurfaceVariant,
        )
    }
}

fun HaColor.toComposeColor(): Color = Color(red, green, blue, alpha)
