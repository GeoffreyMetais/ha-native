package ha.homenative.core.domain

import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.HaThemeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ThemeRepository {
    val config: StateFlow<HaThemeConfig?>
    val mode: StateFlow<AppThemeMode>

    suspend fun refresh()

    suspend fun setMode(mode: AppThemeMode)
}

interface ThemeModeStore {
    val mode: Flow<AppThemeMode>

    suspend fun setMode(mode: AppThemeMode)
}
