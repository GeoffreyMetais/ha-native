package ha.homenative.core.data

import ha.homenative.core.domain.HaEvent
import ha.homenative.core.domain.HaRealtimeGateway
import ha.homenative.core.domain.ThemeModeStore
import ha.homenative.core.domain.ThemeRepository
import ha.homenative.core.model.AppThemeMode
import ha.homenative.core.model.HaThemeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DefaultThemeRepository(
    private val gateway: HaRealtimeGateway,
    private val modeStore: ThemeModeStore,
    private val scope: CoroutineScope,
) : ThemeRepository {
    private val mutableConfig = MutableStateFlow<HaThemeConfig?>(null)
    private val mutableMode = MutableStateFlow(AppThemeMode.SYSTEM)
    private val refreshMutex = Mutex()

    override val config: StateFlow<HaThemeConfig?> = mutableConfig.asStateFlow()
    override val mode: StateFlow<AppThemeMode> = mutableMode.asStateFlow()

    init {
        scope.launch {
            modeStore.mode.collect { mutableMode.value = it }
        }
        scope.launch {
            gateway.events.collect { event ->
                if (event == HaEvent.ThemesChanged) {
                    refresh()
                }
            }
        }
    }

    override suspend fun refresh() {
        refreshMutex.withLock {
            gateway.subscribeEvents("themes_updated")
            mutableConfig.value = gateway.getThemes()
        }
    }

    override suspend fun setMode(mode: AppThemeMode) {
        modeStore.setMode(mode)
    }
}
