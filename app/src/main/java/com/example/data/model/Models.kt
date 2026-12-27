package com.example.data.model

enum class BexTab(val label: String) {
    HOME("Studio"),
    PLAYER("Player"),
    DOWNLOADS("Get"),
    FILES("Files"),
    TOOLS("Tools"),
}

enum class DownloadSourceKind(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    MOVIES("Movies"),
    PODCAST("Podcasts"),
}

data class DownloadSourceItem(
    val id: String,
    val title: String,
    val creator: String,
    val sourceLabel: String,
    val kind: MediaKind,
    val downloadUrl: String,
    val formatBadge: String = "",
    val sizeBytes: Long = 0L,
    val durationText: String = "",
    val archiveIdentifier: String? = null,
    val downloadAllowed: Boolean = true,
)

enum class MediaKind {
    VIDEO,
    AUDIO,
    IMAGE,
    STREAM,
}

enum class FileCategory(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    AUDIO("Audio"),
    IMAGE("Images"),
    DOCUMENT("Docs"),
    ARCHIVE("Archives"),
    CODE("Code"),
    OTHER("Other"),
}

enum class SortOption(val label: String) {
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    DATE_DESC("Newest first"),
    DATE_ASC("Oldest first"),
    SIZE_DESC("Largest first"),
    SIZE_ASC("Smallest first"),
    TYPE_ASC("Type"),
}

enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
}

enum class StorageRootType {
    WORKSPACE,
    SAF_TREE,
    TRASH,
}

data class BexMediaItem(
    val uri: String,
    val title: String,
    val subtitle: String = "",
    val kind: MediaKind,
    val mimeType: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val lastPositionMs: Long = 0L,
    val artworkUri: String? = null,
    val isRemoteStream: Boolean = false,
    val lastPlayedAt: Long = 0L,
)

data class BexFileNode(
    val id: String,
    val name: String,
    val pathOrUri: String,
    val isDirectory: Boolean,
    val isSaf: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String,
    val extension: String,
    val category: FileCategory,
    val childCount: Int = 0,
    val isHidden: Boolean = false,
    val isTrashed: Boolean = false,
    val canWrite: Boolean = true,
)

data class BreadcrumbSegment(
    val label: String,
    val pathOrUri: String,
    val isSaf: Boolean,
)

data class MountedRootInfo(
    val treeUri: String,
    val displayName: String,
    val addedAt: Long,
)

data class ClipboardItem(
    val nodes: List<BexFileNode>,
    val isMove: Boolean,
)

data class ZipEntryInfo(
    val name: String,
    val sizeBytes: Long,
    val compressedSizeBytes: Long,
    val isDirectory: Boolean,
)

data class FileInspectorInfo(
    val node: BexFileNode,
    val md5: String = "",
    val sha1: String = "",
    val sha256: String = "",
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Long? = null,
    val bitrateKbps: Int? = null,
    val artist: String? = null,
    val album: String? = null,
    val frameRate: String? = null,
    val isComputingHashes: Boolean = false,
)

data class StorageStats(
    val deviceTotalBytes: Long = 0L,
    val deviceFreeBytes: Long = 0L,
    val deviceUsedBytes: Long = 0L,
    val workspaceTotalBytes: Long = 0L,
    val trashBytes: Long = 0L,
    val categoryBytes: Map<FileCategory, Long> = emptyMap(),
    val categoryCounts: Map<FileCategory, Int> = emptyMap(),
    val largestFiles: List<BexFileNode> = emptyList(),
    val totalFileCount: Int = 0,
    val totalFolderCount: Int = 0,
    val isScanning: Boolean = false,
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val files: List<BexFileNode>,
) {
    val wastedBytes: Long get() = sizeBytes * (files.size - 1).coerceAtLeast(0)
}

data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class EqBandState(
    val index: Int,
    val label: String,
    val centerFreqHz: Int,
    val levelMb: Int,
    val minMb: Int,
    val maxMb: Int,
)

enum class EqPreset(val displayName: String, val offsetsMb: List<Int>) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    BASS("Bass Boost", listOf(600, 400, 0, 100, 200)),
    STUDIO("Studio", listOf(200, 100, 0, 250, 350)),
    VOCAL("Vocal", listOf(-200, 100, 450, 350, 0)),
    CINEMA("Cinema", listOf(450, 200, 150, 300, 400)),
    ELECTRONIC("Electronic", listOf(500, 300, -150, 250, 500)),
    LATE_NIGHT("Late Night", listOf(-250, 0, 300, 200, -200)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0)),
}

data class EqualizerState(
    val enabled: Boolean = false,
    val hardwareAvailable: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val bands: List<EqBandState> = defaultEqBands(),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
) {
    companion object {
        fun defaultEqBands(): List<EqBandState> = listOf(
            EqBandState(0, "60Hz", 60, 0, -1500, 1500),
            EqBandState(1, "230Hz", 230, 0, -1500, 1500),
            EqBandState(2, "910Hz", 910, 0, -1500, 1500),
            EqBandState(3, "3.6k", 3600, 0, -1500, 1500),
            EqBandState(4, "14k", 14000, 0, -1500, 1500),
        )
    }
}

data class BexSettings(
    val darkTheme: Boolean = true,
    val showHiddenFiles: Boolean = false,
    val gridView: Boolean = false,
    val defaultSort: SortOption = SortOption.NAME_ASC,
    val resumePlayback: Boolean = true,
    val gestureControls: Boolean = true,
    val subtitleFontSizeSp: Float = 16f,
)

data class TimedLyricLine(val startMs: Long, val text: String)

data class PlayerUiState(
    val currentItem: BexMediaItem? = null,
    val queue: List<BexMediaItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = 0, // 0=Off, 1=All, 2=One
    val shuffleEnabled: Boolean = false,
    val aspectMode: AspectMode = AspectMode.FIT,
    val controlsLocked: Boolean = false,
    val audioOnlyMode: Boolean = false,
    val loopStartMs: Long? = null,
    val loopEndMs: Long? = null,
    val sleepTimerRemainingSec: Int? = null,
    val subtitleName: String? = null,
    val subtitlesEnabled: Boolean = true,
    val subtitleOffsetMs: Long = 0L,
    val activeSubtitleText: String? = null,
    val subtitleCueCount: Int = 0,
    val audioSessionId: Int = 0,
    val errorMessage: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val isFullscreenOverlayVisible: Boolean = false,
    val isInPipMode: Boolean = false,
    val lyrics: List<TimedLyricLine> = emptyList(),
    val activeLyricText: String? = null,
    val lyricsLoading: Boolean = false,
    val lyricsMessage: String? = null,
    val headphoneProfileActive: Boolean = false,
    val trackFadeEnabled: Boolean = false,
)

data class TextEditorState(
    val node: BexFileNode,
    val content: String,
    val originalContent: String,
    val isSaving: Boolean = false,
) {
    val isDirty: Boolean get() = content != originalContent
}
