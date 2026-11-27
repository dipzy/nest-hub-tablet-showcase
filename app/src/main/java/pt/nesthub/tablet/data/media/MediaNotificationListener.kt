package pt.nesthub.tablet.data.media

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MediaNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        (application as? pt.nesthub.tablet.NestHubApplication)?.container?.mediaRepository?.refreshActiveSession()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        (application as? pt.nesthub.tablet.NestHubApplication)?.container?.mediaRepository?.refreshActiveSession()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        (application as? pt.nesthub.tablet.NestHubApplication)?.container?.mediaRepository?.refreshActiveSession()
    }
}