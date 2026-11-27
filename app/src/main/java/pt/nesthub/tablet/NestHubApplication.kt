package pt.nesthub.tablet

import android.app.Application
import pt.nesthub.tablet.di.AppContainer
import pt.nesthub.tablet.notifications.NestNotifications

class NestHubApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NestNotifications.ensureChannels(this)
        container = AppContainer(this)
    }
}