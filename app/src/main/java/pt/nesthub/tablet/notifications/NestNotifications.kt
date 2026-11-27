package pt.nesthub.tablet.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import pt.nesthub.tablet.R

object NestNotifications {
    const val CHANNEL_REMINDERS = "lembretes"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val reminders =
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Lembretes",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Avisos de lembretes agendados no painel"
            }
        manager.createNotificationChannel(reminders)
    }

    fun showReminder(context: Context, notificationId: Int, title: String) {
        ensureChannels(context)
        val notification =
            NotificationCompat.Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Lembrete")
                .setContentText(title)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}