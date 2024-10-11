package ru.relabs.shippingagent.root

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.jakewharton.threetenabp.AndroidThreeTen
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import ru.relabs.shippingagent.di.Modules
import ru.relabs.shippingagent.service.LoginWatcher
import timber.log.Timber

@Suppress("unused")
class Application : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        Timber.plant(Timber.DebugTree())
        AndroidThreeTen.init(this)
        startKoin {
            androidContext(this@Application)
            loadKoinModules(
                listOf(
                    Modules.data,
                    Modules.routers,
                    Modules.viewModels,
                    Modules.support,
                    Modules.useCases,
                    Modules.services
                )
            )
        }
        val loginWatcher: LoginWatcher by inject()
        registerActivityLifecycleCallbacks(loginWatcher)
        loginWatcher.start()
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "YOUR_NOTIFICATION_CHANNEL_ID"
    }


    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(NOTIFICATION_CHANNEL_ID, "Test Service Channel", NotificationManager.IMPORTANCE_DEFAULT)
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(serviceChannel)
        }
    }

}