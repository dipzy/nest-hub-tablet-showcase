package pt.nesthub.tablet.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.runBlocking
import pt.nesthub.tablet.NestHubApplication

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as NestHubApplication
        runBlocking {
            app.container.alarmsRepository.rescheduleAllEnabled()
            app.container.reminderRepository.rescheduleAllPending()
        }
    }
}