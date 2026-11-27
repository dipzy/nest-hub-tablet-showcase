package pt.nesthub.tablet.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.widget.Toast
import kotlinx.coroutines.runBlocking
import pt.nesthub.tablet.NestHubApplication
import pt.nesthub.tablet.notifications.NestNotifications

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_REMINDER_ID, -1L) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Lembrete" }
        showNow(context, id, title)
        runBlocking {
            val repo = (context.applicationContext as NestHubApplication).container.reminderRepository
            repo.markNotified(id)
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_TITLE = "reminder_title"

        fun showNow(context: Context, reminderId: Long, title: String) {
            NestNotifications.showReminder(context, reminderId.toInt(), title)
            Toast.makeText(context, title, Toast.LENGTH_LONG).show()
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            }
        }
    }
}