package ha.homenative.core.model

data class HaColor(
    val alpha: Float,
    val red: Float,
    val green: Float,
    val blue: Float,
)

data class ResolvedHaTheme(
    val colors: Map<String, HaColor>,
    val cardBorderRadiusDp: Float? = null,
)

data class HaTheme(
    val variables: Map<String, String>,
    val modes: Map<String, Map<String, String>> = emptyMap(),
)

data class HaThemeConfig(
    val defaultTheme: String,
    val defaultDarkTheme: String,
    val themes: Map<String, HaTheme>,
)

enum class AppThemeMode {
    SYSTEM,
    HA_LIGHT,
    HA_DARK,
    HA_AUTO,
}
