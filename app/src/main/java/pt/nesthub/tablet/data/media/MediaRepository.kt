package pt.nesthub.tablet.data.media

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pt.nesthub.tablet.domain.model.NowPlaying

interface MediaRepository {
    val nowPlaying: StateFlow<NowPlaying?>
    fun refreshActiveSession()
    fun togglePlayPause()
    fun skipNext()
    fun skipPrevious()
    fun isNotificationAccessGranted(): Boolean
}

class MediaSessionRepository(private val context: Context) : MediaRepository {
    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    override val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    private var activeController: MediaController? = null

    override fun refreshActiveSession() {
        if (!isNotificationAccessGranted()) {
            _nowPlaying.value = null
            return
        }
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val listenerComponent =
            ComponentName(context, MediaNotificationListener::class.java)
        runCatching {
            val sessions = manager.getActiveSessions(listenerComponent)
            val controller = sessions.firstOrNull()
            activeController = controller
            _nowPlaying.value =
                controller?.metadata?.let { meta ->
                    NowPlaying(
                        title = meta.getString(android.media.MediaMetadata.METADATA_KEY_TITLE) ?: "Desconhecido",
                        artist = meta.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST) ?: "",
                        isPlaying = controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING,
                        packageName = controller.packageName,
                    )
                }
        }.onFailure { _nowPlaying.value = null }
    }

    override fun togglePlayPause() {
        val state = activeController?.playbackState?.state
        if (state == android.media.session.PlaybackState.STATE_PLAYING) {
            activeController?.transportControls?.pause()
        } else {
            activeController?.transportControls?.play()
        }
        refreshActiveSession()
    }

    override fun skipNext() {
        activeController?.transportControls?.skipToNext()
        refreshActiveSession()
    }

    override fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
        refreshActiveSession()
    }

    override fun isNotificationAccessGranted(): Boolean {
        val enabled =
            Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            )
        val cn = ComponentName(context, MediaNotificationListener::class.java).flattenToString()
        return enabled?.contains(cn) == true
    }
}