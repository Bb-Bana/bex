package com.example

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MediaKind
import com.example.ui.BexApp
import com.example.ui.BexViewModel
import com.example.ui.theme.BexTheme

class MainActivity : ComponentActivity() {
    private val viewModel: BexViewModel by viewModels()

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_PLAY_PAUSE -> viewModel.playerController.togglePlayPause()
                ACTION_PIP_REWIND -> viewModel.playerController.seekBy(-10_000L)
                ACTION_PIP_FORWARD -> viewModel.playerController.seekBy(10_000L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_PLAY_PAUSE)
            addAction(ACTION_PIP_REWIND)
            addAction(ACTION_PIP_FORWARD)
        }
        ContextCompat.registerReceiver(this, pipReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val playerState by viewModel.playerState.collectAsStateWithLifecycle()

            LaunchedEffect(playerState.isPlaying, playerState.currentItem, playerState.videoWidth, playerState.videoHeight) {
                updatePipParams(
                    isVideoPlaying = playerState.isPlaying && playerState.currentItem?.kind != MediaKind.AUDIO && !playerState.audioOnlyMode,
                    isPlaying = playerState.isPlaying,
                    width = playerState.videoWidth,
                    height = playerState.videoHeight,
                )
            }

            BexTheme(darkTheme = settings.darkTheme) {
                BexApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipReceiver) }
        super.onDestroy()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.playerController.setInPipMode(isInPictureInPictureMode)
    }

    private fun updatePipParams(isVideoPlaying: Boolean, isPlaying: Boolean, width: Int, height: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val w = width.takeIf { it > 0 } ?: 16
        val h = height.takeIf { it > 0 } ?: 9
        val ratio = Rational(w.coerceIn(1, 239), h.coerceIn(1, 239))

        val actions = listOf(
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_rew),
                "Back 10s",
                "Rewind 10 seconds",
                PendingIntent.getBroadcast(
                    this, 101, Intent(ACTION_PIP_REWIND).setPackage(packageName),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            ),
            RemoteAction(
                Icon.createWithResource(
                    this,
                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                ),
                if (isPlaying) "Pause" else "Play",
                if (isPlaying) "Pause playback" else "Resume playback",
                PendingIntent.getBroadcast(
                    this, 102, Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            ),
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_ff),
                "Forward 10s",
                "Forward 10 seconds",
                PendingIntent.getBroadcast(
                    this, 103, Intent(ACTION_PIP_FORWARD).setPackage(packageName),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            ),
        )

        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(ratio)
            .setActions(actions)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(isVideoPlaying)
            builder.setSeamlessResizeEnabled(true)
        }
        runCatching { setPictureInPictureParams(builder.build()) }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                viewModel.handlePickedMediaUris(listOf(uri))
            }
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                    viewModel.setPrefilledDownloadUrl(sharedText)
                }
            }
        }
    }

    companion object {
        private const val ACTION_PIP_PLAY_PAUSE = "com.example.bex.PIP_PLAY_PAUSE"
        private const val ACTION_PIP_REWIND = "com.example.bex.PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "com.example.bex.PIP_FORWARD"
    }
}
