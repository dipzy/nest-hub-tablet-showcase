package pt.nesthub.tablet.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.widget.Toast
import androidx.core.net.toUri

object ExternalIntents {
    fun launchSpotify(context: Context) {
        launchApp(
            context = context,
            packageCandidates = listOf("com.spotify.music"),
            webUrl = "https://open.spotify.com",
            label = "Spotify",
        )
    }

    fun launchYouTube(context: Context) {
        launchApp(
            context = context,
            packageCandidates = listOf("com.google.android.youtube"),
            webUrl = "https://www.youtube.com",
            label = "YouTube",
        )
    }

    fun launchYouTubeMusic(context: Context) {
        launchApp(
            context = context,
            packageCandidates = listOf("com.google.android.apps.youtube.music"),
            webUrl = "https://music.youtube.com",
            label = "YouTube Music",
        )
    }

    fun launchGoogleAssistant(context: Context) {
        val assist =
            Intent("android.intent.action.ASSIST").apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (tryStart(context, assist)) return

        val voice = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStart(context, voice)) return

        val webSearch =
            Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra("query", "")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (tryStart(context, webSearch)) return

        Toast.makeText(
            context,
            "Instala a app Google ou activa o Assistente nas definições do tablet.",
            Toast.LENGTH_LONG,
        ).show()
    }

    fun openClockTimers(context: Context) {
        val show =
            Intent(AlarmClock.ACTION_SHOW_TIMERS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStart(context, show)) return

        val setTimer =
            Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (tryStart(context, setTimer)) return

        launchApp(
            context,
            packageCandidates = listOf("com.google.android.deskclock", "com.android.deskclock"),
            webUrl = null,
            label = "Relógio",
        )
    }

    fun setSystemTimer(context: Context, lengthSeconds: Int, label: String) {
        val intent =
            Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, lengthSeconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (!tryStart(context, intent)) {
            openClockTimers(context)
        }
    }

    fun openCalendarApp(context: Context) {
        val intent =
            Intent(Intent.ACTION_VIEW).apply {
                data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (!tryStart(context, intent)) {
            launchApp(
                context,
                packageCandidates = listOf("com.google.android.calendar"),
                webUrl = "https://calendar.google.com",
                label = "Calendário",
            )
        }
    }

    fun insertCalendarEvent(context: Context, title: String, startMillis: Long, endMillis: Long, location: String?) {
        val intent =
            Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
                if (!location.isNullOrBlank()) {
                    putExtra(CalendarContract.Events.EVENT_LOCATION, location)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (!tryStart(context, intent)) {
            Toast.makeText(context, "Não encontrámos uma app de calendário.", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchApp(
        context: Context,
        packageCandidates: List<String>,
        webUrl: String?,
        label: String,
    ) {
        val pm = context.packageManager
        for (pkg in packageCandidates) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (tryStart(context, launch)) return
            }
        }
        if (webUrl != null) {
            val browser =
                Intent(Intent.ACTION_VIEW, webUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStart(context, browser)) return
            val market =
                Intent(Intent.ACTION_VIEW, "market://details?id=${packageCandidates.first()}".toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStart(context, market)) return
        }
        Toast.makeText(
            context,
            "«$label» não está instalado. Abre a Play Store e instala a app.",
            Toast.LENGTH_LONG,
        ).show()
    }

    private fun tryStart(context: Context, intent: Intent): Boolean =
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
}