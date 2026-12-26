package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.db.BookmarkEntity
import com.example.data.db.PlaylistEntity
import com.example.data.model.AspectMode
import com.example.data.model.BexMediaItem
import com.example.data.model.EqPreset
import com.example.data.model.EqualizerState
import com.example.data.model.MediaKind
import com.example.data.model.PlayerUiState
import com.example.ui.components.BexEmptyState
import com.example.ui.components.BexWaveformVisualizer
import com.example.ui.formatDuration
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    exoPlayer: ExoPlayer,
    playerState: PlayerUiState,
    eqState: EqualizerState,
    isFavorite: Boolean,
    gestureControlsEnabled: Boolean,
    subtitleFontSizeSp: Float,
    bookmarks: List<BookmarkEntity>,
    playlists: List<PlaylistEntity>,
    isOverlayMode: Boolean,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleAspect: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onSetAbLoop: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onPickSubtitle: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onEnterPip: () -> Unit,
    onDownloadCurrent: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onAddBookmark: (String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetVirtualizer: (Int) -> Unit,
    onPickGallery: () -> Unit,
    onOpenMediaFile: () -> Unit,
    onOpenStreamDialog: () -> Unit,
    onOpenDownloadsTab: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = playerState.currentItem
    if (item == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.background)
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            BexEmptyState(
                icon = Icons.Rounded.PlayArrow,
                title = "Cinema Deck Ready",
                subtitle = "Play any local video or lossless track, open a stream URL, or download free movies & music from the Get tab.",
                action = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onPickGallery, modifier = Modifier.testTag("empty_player_gallery")) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery")
                            }
                            OutlinedButton(onClick = onOpenDownloadsTab, modifier = Modifier.testTag("empty_player_downloads")) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Get Media")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onOpenMediaFile) { Text("Open File") }
                            TextButton(onClick = onOpenStreamDialog) {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stream URL")
                            }
                        }
                    }
                },
            )
        }
        return
    }

    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    val isAudioView = item.kind == MediaKind.AUDIO || playerState.audioOnlyMode
    var showControls by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableLongStateOf(0L) }

    var showEqSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSubSyncSheet by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }

    var hudIconType by remember { mutableStateOf("brightness") } // brightness, volume, seek
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var localBrightness by remember {
        mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.6f)
    }
    var localVolumeRatio by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var horizontalSeekDeltaMs by remember { mutableLongStateOf(0L) }

    val mediaBookmarks = remember(bookmarks, item.uri) { bookmarks.filter { it.mediaUri == item.uri } }

    // Smooth auto-hide controls for cinema immersion during video playback
    LaunchedEffect(showControls, playerState.isPlaying, isAudioView, interactionTick) {
        if (!isAudioView && showControls && playerState.isPlaying && !playerState.controlsLocked) {
            delay(3800L)
            showControls = false
        }
    }

    val bumpInteraction = {
        interactionTick++
        showControls = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .let { if (isOverlayMode && !playerState.isInPipMode) it.windowInsetsPadding(WindowInsets.safeDrawing) else it },
    ) {
        if (isAudioView) {
            SleekAudioDeckSurface(
                item = item,
                isPlaying = playerState.isPlaying,
                isAudioOnlyVideo = playerState.audioOnlyMode && item.kind != MediaKind.AUDIO,
                onSwitchToVideo = onToggleAudioOnly,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val aspectModifier = when (playerState.aspectMode) {
                AspectMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f).align(Alignment.Center)
                AspectMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(4f / 3f).align(Alignment.Center)
                else -> Modifier.fillMaxSize()
            }
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        keepScreenOn = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                    view.resizeMode = when (playerState.aspectMode) {
                        AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = aspectModifier,
            )

            // Precision Gesture Surface (double-tap ±10s, vertical brightness/volume, horizontal scrub seek)
            if (!playerState.isInPipMode) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(gestureControlsEnabled, playerState.controlsLocked, playerState.durationMs) {
                            if (!gestureControlsEnabled || playerState.controlsLocked) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragStart = { horizontalSeekDeltaMs = 0L },
                                onDragEnd = {
                                    if (horizontalSeekDeltaMs != 0L) {
                                        onSeekBy(horizontalSeekDeltaMs)
                                    }
                                    horizontalSeekDeltaMs = 0L
                                    gestureHudText = null
                                },
                                onDragCancel = {
                                    horizontalSeekDeltaMs = 0L
                                    gestureHudText = null
                                },
                            ) { _, dragAmount ->
                                horizontalSeekDeltaMs += (dragAmount * 140L).toLong()
                                val target = (playerState.positionMs + horizontalSeekDeltaMs).coerceIn(0L, playerState.durationMs.coerceAtLeast(1L))
                                val sign = if (horizontalSeekDeltaMs >= 0) "+" else "−"
                                hudIconType = "seek"
                                gestureHudText = "$sign\${formatDuration(kotlin.math.abs(horizontalSeekDeltaMs))}  •  \${formatDuration(target)}"
                            }
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .pointerInput(gestureControlsEnabled, playerState.controlsLocked) {
                                detectTapGestures(
                                    onTap = {
                                        showControls = !showControls
                                        if (showControls) interactionTick++
                                    },
                                    onDoubleTap = {
                                        if (!playerState.controlsLocked) {
                                            onSeekBy(-10_000L)
                                            hudIconType = "seek"
                                            gestureHudText = "−10s"
                                        }
                                    },
                                )
                            }
                            .pointerInput(gestureControlsEnabled, playerState.controlsLocked) {
                                if (!gestureControlsEnabled || playerState.controlsLocked) return@pointerInput
                                detectVerticalDragGestures(
                                    onDragEnd = { gestureHudText = null },
                                    onDragCancel = { gestureHudText = null },
                                ) { _, dragAmount ->
                                    localBrightness = (localBrightness - dragAmount / 520f).coerceIn(0.05f, 1f)
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = localBrightness
                                        win.attributes = lp
                                    }
                                    hudIconType = "brightness"
                                    gestureHudText = "\${(localBrightness * 100).toInt()}%"
                                }
                            },
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .pointerInput(gestureControlsEnabled, playerState.controlsLocked) {
                                detectTapGestures(
                                    onTap = {
                                        showControls = !showControls
                                        if (showControls) interactionTick++
                                    },
                                    onDoubleTap = {
                                        if (!playerState.controlsLocked) {
                                            onSeekBy(10_000L)
                                            hudIconType = "seek"
                                            gestureHudText = "+10s"
                                        }
                                    },
                                )
                            }
                            .pointerInput(gestureControlsEnabled, playerState.controlsLocked) {
                                if (!gestureControlsEnabled || playerState.controlsLocked) return@pointerInput
                                detectVerticalDragGestures(
                                    onDragEnd = { gestureHudText = null },
                                    onDragCancel = { gestureHudText = null },
                                ) { _, dragAmount ->
                                    localVolumeRatio = (localVolumeRatio - dragAmount / 520f).coerceIn(0f, 1f)
                                    val vol = (localVolumeRatio * maxVolume).toInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0)
                                    hudIconType = "volume"
                                    gestureHudText = "\${(localVolumeRatio * 100).toInt()}%"
                                }
                            },
                    )
                }
            }
        }

        // Crisp Cinema Subtitles Overlay
        if (!playerState.activeSubtitleText.isNullOrBlank() && playerState.subtitlesEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = if (showControls && !playerState.isInPipMode) 232.dp else 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
