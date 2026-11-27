package pt.nesthub.tablet.data.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import pt.nesthub.tablet.receiver.ReminderReceiver

object ReminderScheduler {
    private const val REQUEST_CODE_OFFSET = 100_000

    fun schedule(context: Context, reminderId: Long, title: String, dueAtMillis: Long) {
        val now = System.currentTimeMillis()
        if (dueAtMillis <= now + 500) {
            ReminderReceiver.showNow(context, reminderId, title)
            return
        }
        val intent =
            Intent(context, ReminderReceiver::class.java)
                .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
                .putExtra(ReminderReceiver.EXTRA_TITLE, title)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val requestCode = REQUEST_CODE_OFFSET + reminderId.toInt()
        val pending = PendingIntent.getBroadcast(context, requestCode, intent, flags)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueAtMillis, pending)
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, dueAtMillis, pending)
        }
    }

    fun cancel(context: Context, reminderId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val requestCode = REQUEST_CODE_OFFSET + reminderId.toInt()
        val pending =
            PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending)
    }
}