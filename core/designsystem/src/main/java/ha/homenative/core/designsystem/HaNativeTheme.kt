package ha.homenative.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.HaColor
import ha.homenative.core.model.HaThemeConfig

data class HaThemeValues(
    val cardBorderRadius: Dp = 12.dp,
    val colors: Map<String, HaColor> = emptyMap(),
)

val LocalHaTheme = staticCompositionLocalOf { HaThemeValues() }

@Composable
fun HaNativeTheme(
    config: HaThemeConfig?,
    mode: AppThemeMode,
    systemInDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (mode) {
            AppThemeMode.HA_LIGHT -> false
            AppThemeMode.HA_DARK -> true
            AppThemeMode.SYSTEM, AppThemeMode.HA_AUTO -> systemInDarkTheme
        }
    val context = LocalContext.current
    val baseScheme =
        when {
            mode == AppThemeMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            darkTheme -> darkColorScheme()
            else -> lightColorScheme()
        }
    val resolver = remember { HaCssResolver() }
    val resolved =
        remember(config, mode, darkTheme) {
            val themeName =
                when (mode) {
                    AppThemeMode.SYSTEM -> null
                    AppThemeMode.HA_LIGHT -> config?.defaultTheme
                    AppThemeMode.HA_DARK -> config?.defaultDarkTheme
                    AppThemeMode.HA_AUTO ->
                        if (darkTheme) config?.defaultDarkTheme else config?.defaultTheme
                }
            val theme = themeName?.let { config?.themes?.get(it) }
            val modeVariables = theme?.modes?.get(if (darkTheme) "dark" else "light").orEmpty()
            val variables = theme?.variables.orEmpty() + modeVariables
            resolver.resolve(variables)
        }
    val colorScheme =
        remember(resolved, baseScheme) {
            HaThemeMapper.colorScheme(resolved, baseScheme)
        }
    val values =
        remember(resolved) {
            HaThemeValues(
                cardBorderRadius = resolved.cardBorderRadiusDp?.dp ?: 12.dp,
                colors = resolved.colors,
            )
        }
    CompositionLocalProvider(LocalHaTheme provides values) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
