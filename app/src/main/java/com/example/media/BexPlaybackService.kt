package com.example.media

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import android.os.Handler
import android.os.Looper
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * The single owner of Bex playback. The app UI connects through MediaController,
 * so notification, lock-screen, headset and in-app controls all target this player.
 */
class BexPlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val fadeHandler = Handler(Looper.getMainLooper())
    private var trackFadeEnabled = false
    private var fadeInRunnable: Runnable? = null
    private val fadeTick = object : Runnable {
        override fun run() {
            val active = player ?: return
            if (!trackFadeEnabled) return
            if (active.isPlaying && active.duration > 0L) {
                if (active.hasNextMediaItem()) {
                    val remaining = active.duration - active.currentPosition
                    active.volume = if (remaining in 1L..3500L) {
                        (remaining.toFloat() / 3500f).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                } else {
                    active.volume = 1f
                }
            }
            if (trackFadeEnabled) fadeHandler.postDelayed(this, 100L)
        }
    }

    private fun setTrackFade(enabled: Boolean) {
        trackFadeEnabled = enabled
        fadeHandler.removeCallbacks(fadeTick)
        if (enabled) {
            fadeHandler.post(fadeTick)
        } else {
            fadeInRunnable?.let(fadeHandler::removeCallbacks)
            fadeInRunnable = null
            player?.volume = 1f
        }
    }

    companion object {
        @Volatile private var activeService: BexPlaybackService? = null

        fun configureTrackFade(enabled: Boolean) {
            activeService?.setTrackFade(enabled)
        }

        @Volatile
        var audioSessionId: Int = 0
            private set
    }

    override fun onCreate() {
        super.onCreate()
        activeService = this
        val playbackPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player = playbackPlayer
        playbackPlayer.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                if (!trackFadeEnabled) return
                fadeInRunnable?.let(fadeHandler::removeCallbacks)
                playbackPlayer.volume = 0f
                val startedAt = System.currentTimeMillis()
                val fadeIn = object : Runnable {
                    override fun run() {
                        if (player !== playbackPlayer || !trackFadeEnabled) return
                        val fraction = ((System.currentTimeMillis() - startedAt).toFloat() / 3500f).coerceIn(0f, 1f)
                        playbackPlayer.volume = fraction
                        if (fraction < 1f) {
                            fadeHandler.postDelayed(this, 50L)
                        } else {
                            fadeInRunnable = null
                        }
                    }
                }
                fadeInRunnable = fadeIn
                fadeHandler.post(fadeIn)
            }
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                Companion.audioSessionId = audioSessionId
            }
        })
        mediaSession = MediaSession.Builder(this, playbackPlayer).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        fadeHandler.removeCallbacksAndMessages(null)
        fadeInRunnable = null
        activeService = null
        player?.release()
        mediaSession?.release()
        player = null
        mediaSession = null
        audioSessionId = 0
        super.onDestroy()
    }
}
