package ha.homenative.app

import android.app.Application
import ha.homenative.app.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class HaNativeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@HaNativeApplication)
            modules(appModule)
        }
    }
}
