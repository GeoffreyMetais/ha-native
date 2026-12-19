package ha.homenative.app

import android.app.Application
import androidx.glance.appwidget.GlanceAppWidgetManager
import ha.homenative.app.di.appModule
import ha.homenative.app.widget.FavoriteWidget
import ha.homenative.core.domain.HomeAssistantRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

@OptIn(FlowPreview::class)
class HaNativeApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@HaNativeApplication)
            modules(appModule)
        }
        scope.launch {
            val repository = GlobalContext.get().get<HomeAssistantRepository>()
            val manager = GlanceAppWidgetManager(this@HaNativeApplication)
            repository.state.debounce(500).collect {
                manager.getGlanceIds(FavoriteWidget::class.java).forEach { glanceId ->
                    FavoriteWidget().update(this@HaNativeApplication, glanceId)
                }
            }
        }
    }
}
