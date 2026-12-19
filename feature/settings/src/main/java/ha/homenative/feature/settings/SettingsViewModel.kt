package ha.homenative.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ha.homenative.core.domain.ThemeRepository
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.HaThemeConfig
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val themeRepository: ThemeRepository,
) : ViewModel() {
    val config: StateFlow<HaThemeConfig?> = themeRepository.config
    val mode: StateFlow<AppThemeMode> = themeRepository.mode

    fun setMode(mode: AppThemeMode) {
        viewModelScope.launch {
            themeRepository.setMode(mode)
        }
    }

    fun refreshThemes() {
        viewModelScope.launch {
            themeRepository.refresh()
        }
    }
}
