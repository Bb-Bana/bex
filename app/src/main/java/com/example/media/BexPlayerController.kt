package com.example.media

import android.content.ComponentName
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.AspectMode
import com.example.data.model.BexMediaItem
import com.example.data.model.EqPreset
import com.example.data.model.EqualizerState
import com.example.data.model.PlayerUiState
import com.example.data.model.SubtitleCue
import com.example.data.repository.BexMediaRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class BexPlayerController(
    private val context: Context,
    private val mediaRepository: BexMediaRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioEffects = BexAudioEffects()

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _eqState = MutableStateFlow(EqualizerState())
    val eqState: StateFlow<EqualizerState> = _eqState.asStateFlow()

    private var subtitleCues: List<SubtitleCue> = emptyList()
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastSavedAtMs: Long = 0L
    private var lyricsJob: Job? = null
    private var preHeadphoneEqState: EqualizerState? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val outputCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = updateOutputProfile()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = updateOutputProfile()
    }

    // The foreground playback service owns the only ExoPlayer and MediaSession.
    // The UI talks to that player through MediaController.
    private var mediaController: MediaController? = null
    private val controllerFuture = MediaController.Builder(
        context,
        SessionToken(context, ComponentName(context, BexPlaybackService::class.java)),
    ).buildAsync()
    private val controllerReady = CompletableDeferred<MediaController>()

    private val _connectedPlayer = MutableStateFlow<Player?>(null)
    val connectedPlayer: StateFlow<Player?> = _connectedPlayer.asStateFlow()

    private val player: Player
        get() = checkNotNull(mediaController) { "Bex playback service is not connected yet" }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playerState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressLoop() else persistCurrentPosition()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val isBuffering = playbackState == Player.STATE_BUFFERING
            val duration = player.duration.takeIf { it > 0L } ?: _playerState.value.durationMs
            _playerState.update { it.copy(isBuffering = isBuffering, durationMs = duration) }
            if (playbackState == Player.STATE_READY) {
                attachAudioEffects()
            }
            if (playbackState == Player.STATE_ENDED) {
                persistCurrentPosition()
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            _playerState.update { it.copy(audioSessionId = audioSessionId) }
            attachAudioEffects()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = player.currentMediaItemIndex
            val queue = _playerState.value.queue
            val item = queue.getOrNull(idx)
            if (item != null) {
                _playerState.update {
                    it.copy(
                        currentItem = item,
                        currentIndex = idx,
                        durationMs = player.duration.takeIf { d -> d > 0L } ?: item.durationMs,
                        errorMessage = null,
                        loopStartMs = null,
                        loopEndMs = null,
                    )
                }
                scope.launch { mediaRepository.recordPlayed(item, player.currentPosition) }
                loadLyricsFor(item)
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _playerState.update {
                it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _playerState.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Unable to play this media stream",
                )
            }
        }
    }

    init {
        audioManager.registerAudioDeviceCallback(outputCallback, Handler(Looper.getMainLooper()))
        controllerFuture.addListener(
            {
                runCatching { controllerFuture.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        _connectedPlayer.value = controller
                        controller.addListener(listener)
                        controllerReady.complete(controller)
                        attachAudioEffects()
                        startProgressLoop()
                        updateOutputProfile()
                    }
                    .onFailure { error ->
                        controllerReady.completeExceptionally(error)
                        _playerState.update {
                            it.copy(errorMessage = error.localizedMessage ?: "Unable to connect to the playback service")
                        }
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun updateOutputProfile() {
        val hasHeadphones = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { device ->
            device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (hasHeadphones == _playerState.value.headphoneProfileActive) return
        _playerState.update { it.copy(headphoneProfileActive = hasHeadphones) }
        if (hasHeadphones) {
            preHeadphoneEqState = _eqState.value
            val profiled = audioEffects.applyPreset(EqPreset.STUDIO, _eqState.value.copy(enabled = true))
            _eqState.value = profiled.copy(enabled = true)
            audioEffects.setEnabled(true)
        } else {
            preHeadphoneEqState?.let { saved ->
                saved.bands.forEach { audioEffects.setBandLevel(it.index, it.levelMb) }
                audioEffects.setBassBoost(saved.bassBoostStrength)
                audioEffects.setVirtualizer(saved.virtualizerStrength)
                audioEffects.setEnabled(saved.enabled)
                _eqState.value = saved
            }
            preHeadphoneEqState = null
        }
    }

    private fun attachAudioEffects() {
        val sessionId = BexPlaybackService.audioSessionId
        if (sessionId > 0) {
            val updated = audioEffects.attach(sessionId, _eqState.value)
            _eqState.value = updated
        }
    }

    fun playItem(
        item: BexMediaItem,
        queue: List<BexMediaItem> = listOf(item),
        resumeIfAvailable: Boolean = true,
        openOverlay: Boolean = true,
    ) {
        val targetQueue = queue.ifEmpty { listOf(item) }
        val index = targetQueue.indexOfFirst { it.uri == item.uri }.coerceAtLeast(0)

        subtitleCues = emptyList()
        _playerState.update {
            it.copy(
                currentItem = item,
                queue = targetQueue,
                currentIndex = index,
                positionMs = 0L,
                durationMs = item.durationMs,
                errorMessage = null,
                loopStartMs = null,
                loopEndMs = null,
                subtitleName = null,
                activeSubtitleText = null,
                subtitleCueCount = 0,
                lyrics = emptyList(),
                activeLyricText = null,
                lyricsLoading = false,
                lyricsMessage = null,
                isFullscreenOverlayVisible = openOverlay,
            )
        }

        scope.launch {
            val startPos = if (resumeIfAvailable) {
                val saved = mediaRepository.getSavedPosition(item.uri)
                if (saved > 3_000L && (item.durationMs == 0L || saved < item.durationMs - 5_000L)) saved else 0L
            } else {
                0L
            }

            val player = controllerReady.await()
            val mediaItems = targetQueue.map { it.toMedia3Item() }
            player.setMediaItems(mediaItems, index, startPos)
            player.setPlaybackParameters(PlaybackParameters(_playerState.value.playbackSpeed))
            player.prepare()
            player.play()
            mediaRepository.recordPlayed(item, startPos)
        }
    }

    fun enqueue(item: BexMediaItem) {
        val player = mediaController ?: return
        val currentQueue = _playerState.value.queue
        if (currentQueue.isEmpty()) {
            playItem(item, listOf(item), openOverlay = false)
            return
        }
        player.addMediaItem(item.toMedia3Item())
        _playerState.update { it.copy(queue = currentQueue + item) }
    }

    fun playQueueIndex(index: Int) {
        val player = mediaController ?: return
        val queue = _playerState.value.queue
        if (index !in queue.indices) return
        player.seekToDefaultPosition(index)
        player.prepare()
        player.play()
    }

    fun removeFromQueue(index: Int) {
        val player = mediaController ?: return
        val queue = _playerState.value.queue
        if (index !in queue.indices) return
        val updated = queue.toMutableList().apply { removeAt(index) }
        player.removeMediaItem(index)
        _playerState.update {
            it.copy(
                queue = updated,
                currentIndex = player.currentMediaItemIndex.coerceAtLeast(-1),
                currentItem = updated.getOrNull(player.currentMediaItemIndex),
            )
        }
    }

    fun togglePlayPause() {
        val player = mediaController ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaController ?: return
        val clamped = positionMs.coerceIn(0L, (player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE))
        player.seekTo(clamped)
        _playerState.update {
            it.copy(
                positionMs = clamped,
                activeSubtitleText = if (it.subtitlesEnabled) SubtitleParser.findActiveCue(subtitleCues, clamped) else null,
            )
        }
    }

    fun seekBy(deltaMs: Long) {
        val player = mediaController ?: return
        seekTo(player.currentPosition + deltaMs)
    }

    fun next() {
        val player = mediaController ?: return
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    fun previous() {
        val player = mediaController ?: return
        if (player.currentPosition > 3_500L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(0L)
        }
    }

    fun setTrackFadeEnabled(enabled: Boolean) {
        BexPlaybackService.configureTrackFade(enabled)
        _playerState.update { it.copy(trackFadeEnabled = enabled) }
    }

    fun loadLyrics() {
        _playerState.value.currentItem?.let(::loadLyricsFor)
    }

    private fun loadLyricsFor(item: BexMediaItem) {
        lyricsJob?.cancel()
        _playerState.update { it.copy(lyrics = emptyList(), activeLyricText = null, lyricsLoading = true, lyricsMessage = "Looking up synchronized lyrics…") }
        val artist = item.subtitle.substringBefore(" • ").takeIf { it.isNotBlank() && it != item.kind.name }.orEmpty()
        lyricsJob = scope.launch {
            LrcLyricsRepository.search(item.title, artist, item.durationMs)
                .onSuccess { lines ->
                    _playerState.update { state ->
                        state.copy(
                            lyrics = lines,
                            lyricsLoading = false,
                            lyricsMessage = if (lines.isEmpty()) "No synchronized lyrics found" else "Lyrics from LRCLIB",
                            activeLyricText = lines.lastOrNull { it.startMs <= state.positionMs }?.text,
                        )
                    }
                }
                .onFailure { error ->
                    _playerState.update { it.copy(lyricsLoading = false, lyricsMessage = error.localizedMessage ?: "Lyrics unavailable") }
                }
        }
    }

    fun setSpeed(speed: Float) {
        val player = mediaController ?: return
        val clamped = speed.coerceIn(0.25f, 3.0f)
        player.setPlaybackParameters(PlaybackParameters(clamped))
        _playerState.update { it.copy(playbackSpeed = clamped) }
    }

    fun cycleRepeatMode() {
        val player = mediaController ?: return
        val next = (_playerState.value.repeatMode + 1) % 3
        player.repeatMode = when (next) {
            1 -> Player.REPEAT_MODE_ALL
            2 -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _playerState.update { it.copy(repeatMode = next) }
    }

    fun toggleShuffle() {
        val player = mediaController ?: return
        val next = !_playerState.value.shuffleEnabled
        player.shuffleModeEnabled = next
        _playerState.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleAspectMode() {
        val modes = AspectMode.entries
        val next = modes[(modes.indexOf(_playerState.value.aspectMode) + 1) % modes.size]
        _playerState.update { it.copy(aspectMode = next) }
    }

    fun setAspectMode(mode: AspectMode) {
        _playerState.update { it.copy(aspectMode = mode) }
    }

    fun toggleControlsLock() {
        _playerState.update { it.copy(controlsLocked = !it.controlsLocked) }
    }

    fun setAbLoopPoint() {
        val player = mediaController ?: return
        val state = _playerState.value
        val pos = player.currentPosition
        when {
            state.loopStartMs == null -> _playerState.update { it.copy(loopStartMs = pos, loopEndMs = null) }
            state.loopEndMs == null -> {
                if (pos > state.loopStartMs + 500L) {
                    _playerState.update { it.copy(loopEndMs = pos) }
                } else {
                    _playerState.update { it.copy(loopStartMs = pos) }
                }
            }
            else -> _playerState.update { it.copy(loopStartMs = null, loopEndMs = null) }
        }
    }

    fun clearAbLoop() {
        _playerState.update { it.copy(loopStartMs = null, loopEndMs = null) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _playerState.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        var remaining = minutes * 60
        _playerState.update { it.copy(sleepTimerRemainingSec = remaining) }
        sleepTimerJob = scope.launch {
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _playerState.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            mediaController?.pause()
            _playerState.update { it.copy(sleepTimerRemainingSec = null) }
        }
    }

    fun loadSubtitles(fileName: String, content: String) {
        val parsed = SubtitleParser.parse(content)
        subtitleCues = parsed
        val pos = mediaController?.currentPosition ?: 0L
        _playerState.update {
            it.copy(
                subtitleName = fileName,
                subtitleCueCount = parsed.size,
                subtitlesEnabled = true,
                activeSubtitleText = SubtitleParser.findActiveCue(parsed, pos),
            )
        }
    }

    fun toggleSubtitles() {
        val player = mediaController ?: return
        val next = !_playerState.value.subtitlesEnabled
        _playerState.update {
            it.copy(
                subtitlesEnabled = next,
                activeSubtitleText = if (next) SubtitleParser.findActiveCue(subtitleCues, (player.currentPosition + it.subtitleOffsetMs).coerceAtLeast(0L)) else null,
            )
        }
    }

    fun adjustSubtitleOffset(deltaMs: Long) {
        val player = mediaController ?: return
        _playerState.update { state ->
            val newOffset = (state.subtitleOffsetMs + deltaMs).coerceIn(-30_000L, 30_000L)
            state.copy(
                subtitleOffsetMs = newOffset,
                activeSubtitleText = if (state.subtitlesEnabled) {
                    SubtitleParser.findActiveCue(subtitleCues, (player.currentPosition + newOffset).coerceAtLeast(0L))
                } else null,
            )
        }
    }

    fun resetSubtitleOffset() {
        _playerState.update { it.copy(subtitleOffsetMs = 0L) }
    }

    fun toggleAudioOnlyMode() {
        _playerState.update { it.copy(audioOnlyMode = !it.audioOnlyMode) }
    }

    fun clearSubtitles() {
        subtitleCues = emptyList()
        _playerState.update {
            it.copy(subtitleName = null, subtitleCueCount = 0, activeSubtitleText = null)
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        audioEffects.setEnabled(enabled)
        _eqState.update { it.copy(enabled = enabled) }
    }

    fun setEqBand(bandIndex: Int, levelMb: Int) {
        audioEffects.setBandLevel(bandIndex, levelMb)
        _eqState.update { state ->
            state.copy(
                preset = EqPreset.CUSTOM,
                bands = state.bands.map { if (it.index == bandIndex) it.copy(levelMb = levelMb) else it },
            )
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        _eqState.value = audioEffects.applyPreset(preset, _eqState.value)
    }

    fun setBassBoost(strength: Int) {
        audioEffects.setBassBoost(strength)
        _eqState.update { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }
    }

    fun setVirtualizer(strength: Int) {
        audioEffects.setVirtualizer(strength)
        _eqState.update { it.copy(virtualizerStrength = strength.coerceIn(0, 1000)) }
    }

    fun setOverlayVisible(visible: Boolean) {
        _playerState.update { it.copy(isFullscreenOverlayVisible = visible) }
    }

    fun setInPipMode(inPip: Boolean) {
        _playerState.update { it.copy(isInPipMode = inPip) }
    }

    fun dismissError() {
        _playerState.update { it.copy(errorMessage = null) }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val buffered = player.bufferedPosition.coerceAtLeast(pos)
                val dur = player.duration.takeIf { it > 0L } ?: _playerState.value.durationMs
                val state = _playerState.value

                // Honor A-B loop repeat
                val start = state.loopStartMs
                val end = state.loopEndMs
                if (start != null && end != null && player.isPlaying && pos >= end) {
                    player.seekTo(start)
                }

                val activeCue = if (state.subtitlesEnabled && subtitleCues.isNotEmpty()) {
                    SubtitleParser.findActiveCue(subtitleCues, (pos + state.subtitleOffsetMs).coerceAtLeast(0L))
                } else {
                    null
                }

                _playerState.update {
                    it.copy(
                        positionMs = pos,
                        bufferedPositionMs = buffered,
                        durationMs = dur,
                        activeSubtitleText = activeCue,
                        activeLyricText = state.lyrics.lastOrNull { it.startMs <= pos }?.text,
                    )
                }

                val now = System.currentTimeMillis()
                if (player.isPlaying && now - lastSavedAtMs > 5_000L) {
                    lastSavedAtMs = now
                    persistCurrentPosition()
                }
                delay(250L)
            }
        }
    }

    private fun persistCurrentPosition() {
        val item = _playerState.value.currentItem ?: return
        val player = mediaController ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.takeIf { it > 0L } ?: item.durationMs
        scope.launch {
            mediaRepository.savePosition(item.uri, pos, dur)
        }
    }

    private fun BexMediaItem.toMedia3Item(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .apply { artworkUri?.let { setArtworkUri(Uri.parse(it)) } }
            .build()
        return MediaItem.Builder()
            .setUri(Uri.parse(uri))
            .setMediaId(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        persistCurrentPosition()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        lyricsJob?.cancel()
        audioManager.unregisterAudioDeviceCallback(outputCallback)
        audioEffects.release()
        mediaController?.removeListener(listener)
        mediaController = null
        _connectedPlayer.value = null
        MediaController.releaseFuture(controllerFuture)
    }
}
