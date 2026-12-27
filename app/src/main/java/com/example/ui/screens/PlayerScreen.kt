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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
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
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import coil.compose.AsyncImage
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
    exoPlayer: Player?,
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
    onLoadLyrics: () -> Unit,
    onImportM3u: () -> Unit,
    onExportM3u: () -> Unit,
    onToggleTrackFade: () -> Unit,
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
    var showLyricsSheet by remember { mutableStateOf(false) }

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
                                gestureHudText = "$sign${formatDuration(kotlin.math.abs(horizontalSeekDeltaMs))}  •  ${formatDuration(target)}"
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
                                    gestureHudText = "${(localBrightness * 100).toInt()}%"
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
                                    gestureHudText = "${(localVolumeRatio * 100).toInt()}%"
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
            ) {
                Text(
                    text = playerState.activeSubtitleText,
                    color = Color.White,
                    fontSize = subtitleFontSizeSp.sp,
                    lineHeight = (subtitleFontSizeSp * 1.32f).sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (isAudioView && !playerState.activeLyricText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 28.dp, vertical = 118.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Text(
                    text = playerState.activeLyricText.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Minimal Buffering Ring
        if (playerState.isBuffering && !playerState.isInPipMode) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(46.dp).align(Alignment.Center),
            )
        }

        // Frosted Gesture HUD Capsule
        AnimatedVisibility(
            visible = gestureHudText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = when (hudIconType) {
                            "brightness" -> Icons.Rounded.WbSunny
                            "volume" -> Icons.Rounded.VolumeUp
                            else -> Icons.Rounded.FastForward
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(gestureHudText.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Error Card
        playerState.errorMessage?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(err, color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = onDismissError) { Text("Dismiss", color = Color.White) }
                }
            }
        }

        // Sleek Glassmorphic Overlay Controls
        if (!playerState.isInPipMode) {
            AnimatedVisibility(
                visible = showControls || isAudioView,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(240)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isAudioView) {
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.18f),
                                    0.6f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.48f),
                                )
                            } else {
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.56f),
                                    0.24f to Color.Transparent,
                                    0.58f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.72f),
                                )
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Floating Top Chrome
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isOverlayMode) {
                            GlassIconButton(
                                onClick = onCollapse,
                                modifier = Modifier.testTag("player_collapse_button"),
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAudioView) "NOW PLAYING" else item.title,
                                color = Color.White,
                                style = if (isAudioView) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isAudioView) "BEX • IMMERSIVE AUDIO" else buildString {
                                    append(item.subtitle.ifBlank { item.kind.name })
                                    if (playerState.videoWidth > 0) {
                                        append(" • ${playerState.videoWidth}×${playerState.videoHeight}")
                                    }
                                },
                                color = Color.White.copy(alpha = 0.70f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (item.isRemoteStream && item.uri.startsWith("http")) {
                            GlassIconButton(
                                onClick = {
                                    bumpInteraction()
                                    onDownloadCurrent()
                                },
                                modifier = Modifier.testTag("player_download_button"),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "Download stream", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        GlassIconButton(
                            onClick = {
                                bumpInteraction()
                                onToggleFavorite()
                            },
                            modifier = Modifier.testTag("player_favorite_button"),
                        ) {
                            Icon(
                                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (!isAudioView) {
                            Spacer(modifier = Modifier.width(6.dp))
                            GlassIconButton(
                                onClick = onEnterPip,
                                modifier = Modifier.testTag("player_pip_button"),
                            ) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in picture", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassIconButton(
                            onClick = {
                                bumpInteraction()
                                onToggleLock()
                            },
                            modifier = Modifier.testTag("player_lock_button"),
                        ) {
                            Icon(
                                if (playerState.controlsLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "Lock controls",
                                tint = if (playerState.controlsLocked) MaterialTheme.colorScheme.secondary else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (playerState.controlsLocked) {
                        LockedPlayerAmbientPanel(
                            item = item,
                            isPlaying = playerState.isPlaying,
                            positionMs = playerState.positionMs,
                            durationMs = playerState.durationMs,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }

                    // Bottom Frosted Console Deck
                    if (!playerState.controlsLocked) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (isOverlayMode) 10.dp else 72.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Precision Custom Canvas Scrubber
                            PrecisionScrubberBar(
                                positionMs = playerState.positionMs,
                                bufferedPositionMs = playerState.bufferedPositionMs,
                                durationMs = playerState.durationMs,
                                loopStartMs = playerState.loopStartMs,
                                loopEndMs = playerState.loopEndMs,
                                onSeekTo = {
                                    bumpInteraction()
                                    onSeekTo(it)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("player_seek_slider"),
                            )

                            // Transport Orb Row
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = Color.White.copy(alpha = 0.055f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(28.dp)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    TransportButton(
                                        icon = Icons.Rounded.Replay10,
                                        label = "−10s",
                                        onClick = { bumpInteraction(); onSeekBy(-10_000L) },
                                    )
                                    TransportButton(
                                        icon = Icons.Rounded.SkipPrevious,
                                        label = "Previous",
                                        onClick = { bumpInteraction(); onPrevious() },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                                )
                                            )
                                            .clickable {
                                                bumpInteraction()
                                                onTogglePlay()
                                            }
                                            .testTag("player_play_pause_button"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
                                    TransportButton(
                                        icon = Icons.Rounded.SkipNext,
                                        label = "Next",
                                        onClick = { bumpInteraction(); onNext() },
                                    )
                                    TransportButton(
                                        icon = Icons.Rounded.Forward10,
                                        label = "+10s",
                                        onClick = { bumpInteraction(); onSeekBy(10_000L) },
                                    )
                                }
                            }

                            // Time, speed, repeat and shuffle row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${formatDuration(playerState.positionMs)} / ${formatDuration(playerState.durationMs)}",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassTextChip(
                                        text = "${playerState.playbackSpeed}×",
                                        onClick = { showSpeedSheet = true; bumpInteraction() },
                                        icon = Icons.Rounded.Speed,
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    GlassIconButton(onClick = { bumpInteraction(); onCycleRepeat() }) {
                                        Icon(
                                            if (playerState.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                            contentDescription = "Repeat mode",
                                            tint = if (playerState.repeatMode > 0) MaterialTheme.colorScheme.secondary else Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    GlassIconButton(onClick = { bumpInteraction(); onToggleShuffle() }) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = "Shuffle",
                                            tint = if (playerState.shuffleEnabled) MaterialTheme.colorScheme.secondary else Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            // Secondary tools row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayerToolChip("Queue", Icons.Rounded.QueueMusic) { showQueueSheet = true; bumpInteraction() }
                                PlayerToolChip("Equalizer", Icons.Rounded.Equalizer) { showEqSheet = true; bumpInteraction() }
                                PlayerToolChip("Subtitles", Icons.Rounded.Subtitles) {
                                    bumpInteraction()
                                    onPickSubtitle()
                                }
                                PlayerToolChip("A-B Loop", Icons.Rounded.Sync) { bumpInteraction(); onSetAbLoop() }
                                PlayerToolChip("Sleep", Icons.Rounded.Bedtime) { showSleepSheet = true; bumpInteraction() }
                                PlayerToolChip("Bookmark", Icons.Rounded.BookmarkAdd) { showBookmarkDialog = true; bumpInteraction() }
                                PlayerToolChip("Playlist", Icons.Rounded.PlaylistAdd) { showPlaylistSheet = true; bumpInteraction() }
                                PlayerToolChip("Lyrics", Icons.Rounded.Subtitles) {
                                    onLoadLyrics()
                                    showLyricsSheet = true
                                    bumpInteraction()
                                }
                                PlayerToolChip(if (playerState.trackFadeEnabled) "Track Fade On" else "Track Fade Off", Icons.Rounded.Headphones) {
                                    onToggleTrackFade()
                                    bumpInteraction()
                                }
                                PlayerToolChip("Import M3U", Icons.Rounded.PlaylistAdd) { onImportM3u(); bumpInteraction() }
                                PlayerToolChip("Export M3U", Icons.Rounded.Download) { onExportM3u(); bumpInteraction() }
                                PlayerToolChip(
                                    text = if (playerState.audioOnlyMode) "Video" else "Audio",
                                    icon = if (playerState.audioOnlyMode) Icons.Rounded.Videocam else Icons.Rounded.Headphones,
                                    onClick = { bumpInteraction(); onToggleAudioOnly() },
                                )
                                if (!isAudioView) {
                                    PlayerToolChip("Aspect", Icons.Rounded.AspectRatio) { bumpInteraction(); onCycleAspect() }
                                }
                                if (playerState.subtitleName != null) {
                                    PlayerToolChip(
                                        "Sync",
                                        Icons.Rounded.Subtitles,
                                    ) {
                                        showSubSyncSheet = true
                                        bumpInteraction()
                                    }
                                    PlayerToolChip(
                                        if (playerState.subtitlesEnabled) "Subs On" else "Subs Off",
                                        Icons.Rounded.Subtitles,
                                    ) {
                                        bumpInteraction()
                                        onToggleSubtitles()
                                    }
                                }
                            }
                        }
                    } else {
                        // Locked controls: tiny unlock affordance only
                        GlassIconButton(
                            onClick = onToggleLock,
                            modifier = Modifier.align(Alignment.End).testTag("player_unlock_button"),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Unlock controls", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }

    // Bottom sheets
    if (showQueueSheet) {
        QueueBottomSheet(
            queue = playerState.queue,
            currentIndex = playerState.currentIndex,
            onPlay = {
                onPlayQueueIndex(it)
                showQueueSheet = false
            },
            onRemove = onRemoveQueueIndex,
            onDismiss = { showQueueSheet = false },
        )
    }

    if (showEqSheet) {
        EqualizerBottomSheet(
            state = eqState,
            onSetEnabled = onSetEqEnabled,
            onSetBand = onSetEqBand,
            onApplyPreset = onApplyEqPreset,
            onSetBassBoost = onSetBassBoost,
            onSetVirtualizer = onSetVirtualizer,
            onDismiss = { showEqSheet = false },
        )
    }

    if (showSpeedSheet) {
        SpeedBottomSheet(
            currentSpeed = playerState.playbackSpeed,
            onSelectSpeed = {
                onSetSpeed(it)
                showSpeedSheet = false
            },
            onDismiss = { showSpeedSheet = false },
        )
    }

    if (showSleepSheet) {
        SleepTimerBottomSheet(
            remainingSeconds = playerState.sleepTimerRemainingSec,
            onSetMinutes = onSetSleepTimer,
            onDismiss = { showSleepSheet = false },
        )
    }
    if (showSubSyncSheet) {
        SubtitleSyncBottomSheet(
            offsetMs = playerState.subtitleOffsetMs,
            onAdjustOffset = onAdjustSubtitleOffset,
            onReset = onResetSubtitleOffset,
            onDismiss = { showSubSyncSheet = false },
        )
    }

    if (showBookmarkDialog) {
        com.example.ui.screens.TextInputDialog(
            title = "Save Playback Moment",
            label = "Optional note (e.g. Best scene)",
            initialValue = "Saved moment",
            confirmText = "Save Bookmark",
            onConfirm = {
                onAddBookmark(it)
                showBookmarkDialog = false
            },
            onDismiss = { showBookmarkDialog = false },
        )
    }

    if (showLyricsSheet) {
        LyricsBottomSheet(
            lines = playerState.lyrics,
            activeText = playerState.activeLyricText,
            loading = playerState.lyricsLoading,
            message = playerState.lyricsMessage,
            onDismiss = { showLyricsSheet = false },
        )
    }

    if (showPlaylistSheet) {
        PlaylistBottomSheet(
            playlists = playlists,
            onAddToPlaylist = {
                onAddToPlaylist(it)
                showPlaylistSheet = false
            },
            onCreatePlaylist = {
                onCreatePlaylist(it)
                showPlaylistSheet = false
            },
            onDismiss = { showPlaylistSheet = false },
        )
    }
}

@Composable
private fun LockedPlayerAmbientPanel(
    item: BexMediaItem,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val motion = rememberInfiniteTransition(label = "locked_now_playing")
    val pulse by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "lock_glow_pulse",
    )
    val orbit by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "lock_orbit",
    )
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * (0.30f + pulse * 0.035f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF55D6FF).copy(alpha = 0.12f + pulse * 0.08f),
                        Color(0xFF8B5CF6).copy(alpha = 0.07f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius * 1.65f,
                ),
                radius = radius * 1.65f,
                center = center,
            )
            for (ring in 0..2) {
                drawCircle(
                    color = if (ring % 2 == 0) Color(0xFF8BE9FF) else Color(0xFFB69CFF),
                    radius = radius * (0.82f + ring * 0.16f),
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                    alpha = 0.10f + pulse * 0.10f,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .scale(0.985f + pulse * 0.015f)
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.13f),
                            Color(0xFF8B5CF6).copy(alpha = 0.075f),
                            Color.White.copy(alpha = 0.045f),
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color(0xFF7DD3FC).copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.08f),
                        )
                    ),
                    RoundedCornerShape(30.dp),
                )
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .rotate(orbit * 0.035f)
                    .scale(1f + pulse * 0.025f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (!item.artworkUri.isNullOrBlank()) {
                    AsyncImage(
                        model = item.artworkUri,
                        contentDescription = "${item.title} artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF38BDF8), Color(0xFF4F46E5), Color(0xFF111827))
                            ),
                            radius = size.minDimension * 0.72f,
                        )
                        for (i in 0..5) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.10f),
                                radius = size.minDimension * (0.18f + i * 0.10f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }
                    Icon(
                        Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(48.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(9.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = "Player locked",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = item.title,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = item.subtitle.ifBlank { "BEX • NOW PLAYING" },
                color = Color.White.copy(alpha = 0.64f),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(22.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                val count = 42
                val gap = 3.dp.toPx()
                val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
                for (i in 0 until count) {
                    val wave = (kotlin.math.abs(kotlin.math.sin(i * 0.47f + pulse * 3.2f)) * 0.72f + 0.18f)
                    val height = if (isPlaying) size.height * wave else size.height * 0.16f
                    val left = i * (barWidth + gap)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF8BE9FF).copy(alpha = 0.92f), Color(0xFF9B8CFF).copy(alpha = 0.72f))
                        ),
                        topLeft = Offset(left, (size.height - height) / 2f),
                        size = Size(barWidth, height),
                        cornerRadius = CornerRadius(barWidth),
                        alpha = 0.45f + pulse * 0.45f,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF67E8F9), Color(0xFFA78BFA))
                            )
                        ),
                )
            }
            Spacer(modifier = Modifier.height(17.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) Color(0xFF67E8F9) else Color.White.copy(alpha = 0.45f))
                )
                Text(
                    text = if (isPlaying) "PLAYING • CONTROLS LOCKED" else "PAUSED • CONTROLS LOCKED",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun SleekAudioDeckSurface(
    item: BexMediaItem,
    isPlaying: Boolean,
    isAudioOnlyVideo: Boolean,
    onSwitchToVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "phoenix_inspired_audio_scene")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "artwork_breathe",
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(42000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambient_orbit",
    )

    Box(
        modifier = modifier
            .background(Color(0xFF090812)),
        contentAlignment = Alignment.Center,
    ) {
        // Phoenix-inspired artwork atmosphere: blurred cover art, slow color movement and a deep contrast veil.
        if (!item.artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = item.artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.18f)
                    .blur(34.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF43308A), Color(0xFF17142B), Color(0xFF07070D))
                        )
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF090812).copy(alpha = 0.42f),
                        0.48f to Color(0xFF090812).copy(alpha = 0.60f),
                        1f to Color(0xFF05050A).copy(alpha = 0.92f),
                    )
                ),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.43f)
            val radius = size.minDimension * 0.34f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF8B5CF6).copy(alpha = 0.18f),
                        Color(0xFF22D3EE).copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius * 1.9f,
                ),
                radius = radius * 1.9f,
                center = center,
            )
            for (i in 0..3) {
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFFB7A3FF) else Color(0xFF8BE9FF),
                    radius = radius * (0.82f + i * 0.14f),
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                    alpha = 0.055f + (pulse - 0.96f) * 0.30f,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp)
                .padding(top = 44.dp, bottom = if (isAudioOnlyVideo) 104.dp else 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .scale(if (isPlaying) pulse else 1f)
                    .rotate(if (isPlaying) orbit * 0.008f else 0f)
                    .clip(RoundedCornerShape(34.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF31245D), Color(0xFF171528), Color(0xFF0D1726))
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.58f),
                                Color(0xFFB7A3FF).copy(alpha = 0.38f),
                                Color(0xFF67E8F9).copy(alpha = 0.30f),
                            )
                        ),
                        RoundedCornerShape(34.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (!item.artworkUri.isNullOrBlank()) {
                    AsyncImage(
                        model = item.artworkUri,
                        contentDescription = "${item.title} album artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(7.dp)
                            .clip(RoundedCornerShape(24.dp)),
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF6D4AFF), Color(0xFF172554), Color(0xFF0891B2))
                            )
                        )
                        for (ring in 1..8) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.09f),
                                radius = size.minDimension * ring / 18f,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }
                    Icon(
                        Icons.Rounded.Headphones,
                        contentDescription = "Audio",
                        tint = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.size(62.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(17.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Equalizer,
                        contentDescription = "Audio visualizer",
                        tint = Color(0xFF9DEBFF),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = item.subtitle.ifBlank { "Your music, your atmosphere" },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(25.dp))
            Surface(
                color = Color.White.copy(alpha = 0.075f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                BexWaveformVisualizer(
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    barCount = 46,
                )
            }
            if (isAudioOnlyVideo) {
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedButton(onClick = onSwitchToVideo) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Return to Video")
                }
            }
        }
    }
}

@Composable
private fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.065f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun GlassTextChip(
    text: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.065f),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.86f), modifier = Modifier.size(25.dp))
        Text(label, color = Color.White.copy(alpha = 0.63f), style = MaterialTheme.typography.labelSmall)
    }
}
@Composable
private fun PlayerToolChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.065f),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PrecisionScrubberBar(
    positionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    loopStartMs: Long?,
    loopEndMs: Long?,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    val actualProgress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val bufferedProgress = if (durationMs > 0L) {
        (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progress = if (isDragging) dragProgress else actualProgress
    val loopColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.72f)
    val progressBrush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L) {
                            onSeekTo(((offset.x / size.width).coerceIn(0f, 1f) * durationMs.toFloat()).toLong())
                        }
                    }
                }
                .pointerInput(durationMs) {
                    var totalWidth = size.width.toFloat().coerceAtLeast(1f)
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragProgress = (offset.x / totalWidth).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            if (durationMs > 0L) onSeekTo((dragProgress * durationMs).toLong())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false },
                    ) { change, _ ->
                        dragProgress = (change.position.x / totalWidth).coerceIn(0f, 1f)
                    }
                },
        ) {
            val centerY = size.height / 2f
            val barHeight = 5.dp.toPx()
            val radius = barHeight / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(0f, centerY - barHeight / 2f),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(radius),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.40f),
                topLeft = Offset(0f, centerY - barHeight / 2f),
                size = Size(size.width * bufferedProgress, barHeight),
                cornerRadius = CornerRadius(radius),
            )

            if (loopStartMs != null && durationMs > 0L) {
                val startX = loopStartMs.toFloat() / durationMs.toFloat() * size.width
                val endX = (loopEndMs ?: durationMs).toFloat() / durationMs.toFloat() * size.width
                drawRoundRect(
                    color = loopColor,
                    topLeft = Offset(startX, centerY - barHeight),
                    size = Size((endX - startX).coerceAtLeast(0f), barHeight * 2f),
                    cornerRadius = CornerRadius(radius),
                )
            }

            val playedWidth = size.width * progress
            drawRoundRect(
                brush = progressBrush,
                topLeft = Offset(0f, centerY - barHeight / 2f),
                size = Size(playedWidth, barHeight),
                cornerRadius = CornerRadius(radius),
            )
            drawCircle(
                color = Color.White,
                radius = if (isDragging) 7.dp.toPx() else 5.dp.toPx(),
                center = Offset(playedWidth.coerceIn(0f, size.width), centerY),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatDuration(positionMs), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
            Text(formatDuration(durationMs), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueBottomSheet(
    queue: List<BexMediaItem>,
    currentIndex: Int,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text("Playback Queue", style = MaterialTheme.typography.headlineMedium)
            Text("${queue.size} tracks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            if (queue.isEmpty()) {
                Text("Queue is empty.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(390.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(queue) { index, item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (index == currentIndex) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().clickable { onPlay(index) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                IconButton(onClick = { onRemove(index) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from queue")
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeedBottomSheet(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text("Playback Speed", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            speeds.chunked(5).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { speed ->
                        FilterChip(
                            selected = currentSpeed == speed,
                            onClick = { onSelectSpeed(speed) },
                            label = { Text("${speed}×") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimerBottomSheet(
    remainingSeconds: Int?,
    onSetMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(5, 10, 15, 20, 30, 45, 60, 90)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text("Sleep Timer", style = MaterialTheme.typography.headlineMedium)
            Text(
                remainingSeconds?.let { "Stops playback in ${it / 60}:${(it % 60).toString().padStart(2, '0')}" } ?: "Pause playback automatically after",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { mins ->
                    FilterChip(
                        selected = false,
                        onClick = { onSetMinutes(mins); onDismiss() },
                        label = { Text("${mins}m") },
                    )
                }
            }
            OutlinedButton(
                onClick = { onSetMinutes(null); onDismiss() },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) {
                Text("Cancel Timer")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubtitleSyncBottomSheet(
    offsetMs: Long,
    onAdjustOffset: (Long) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text("Subtitle Synchronization", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Shift subtitle timing forward or backward to match the spoken dialogue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (offsetMs >= 0L) "+${offsetMs} ms" else "−${kotlin.math.abs(offsetMs)} ms",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                OutlinedButton(onClick = { onAdjustOffset(-500L) }) { Text("−0.5s") }
                OutlinedButton(onClick = { onAdjustOffset(-100L) }) { Text("−0.1s") }
                OutlinedButton(onClick = { onAdjustOffset(100L) }) { Text("+0.1s") }
                OutlinedButton(onClick = { onAdjustOffset(500L) }) { Text("+0.5s") }
            }
            Button(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) {
                Text("Reset Sync")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistBottomSheet(
    playlists: List<PlaylistEntity>,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var showNew by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text("Add to Playlist", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(10.dp))
            if (playlists.isEmpty()) {
                Text(
                    "Create a playlist to organize your favorite videos, music, and podcasts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                playlists.forEach { playlist ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onAddToPlaylist(playlist.id) },
                    ) {
                        Text(
                            playlist.name,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { showNew = true },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
                Text("Create New Playlist")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
    if (showNew) {
        com.example.ui.screens.TextInputDialog(
            title = "Create Playlist",
            label = "Playlist name",
            confirmText = "Create",
            onConfirm = {
                onCreatePlaylist(it)
                showNew = false
            },
            onDismiss = { showNew = false },
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EqualizerBottomSheet(
    state: EqualizerState,
    onSetEnabled: (Boolean) -> Unit,
    onSetBand: (Int, Int) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetVirtualizer: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Audio Equalizer", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                Switch(checked = state.enabled, onCheckedChange = onSetEnabled)
            }
            Text(
                if (state.hardwareAvailable) "System audio effects connected" else "Hardware effects unavailable on this device — controls may not apply",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EqPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = state.preset == preset,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.displayName) },
                    )
                }
            }
            state.bands.forEach { band ->
                var sliderValue by remember(band.index, band.levelMb) { mutableFloatStateOf(band.levelMb.toFloat()) }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(band.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (band.levelMb >= 0) "+${band.levelMb} mB" else "${band.levelMb} mB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            sliderValue = it
                            onSetBand(band.index, it.toInt())
                        },
                        valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                        enabled = state.enabled,
                    )
                }
            }

            var bass by remember(state.bassBoostStrength) { mutableFloatStateOf(state.bassBoostStrength.toFloat()) }
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bass Boost", style = MaterialTheme.typography.titleSmall)
                    Text("${bass.toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = bass,
                    onValueChange = { bass = it; onSetBassBoost(it.toInt() * 10) },
                    valueRange = 0f..100f,
                    enabled = state.enabled,
                )
            }

            var virtual by remember(state.virtualizerStrength) { mutableFloatStateOf(state.virtualizerStrength.toFloat()) }
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Virtual Surround", style = MaterialTheme.typography.titleSmall)
                    Text("${virtual.toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = virtual,
                    onValueChange = { virtual = it; onSetVirtualizer(it.toInt() * 10) },
                    valueRange = 0f..100f,
                    enabled = state.enabled,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsBottomSheet(
    lines: List<com.example.data.model.TimedLyricLine>,
    activeText: String?,
    loading: Boolean,
    message: String?,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Synchronized lyrics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            if (loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(message ?: "Finding lyrics…", style = MaterialTheme.typography.bodyMedium)
                }
            } else if (lines.isEmpty()) {
                Text(message ?: "No synchronized lyrics are available for this track.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(message ?: "Lyrics", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                LazyColumn(modifier = Modifier.fillMaxWidth().height(360.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(lines) { _, line ->
                        Text(
                            text = line.text,
                            style = if (line.text == activeText) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                            color = if (line.text == activeText) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (line.text == activeText) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
