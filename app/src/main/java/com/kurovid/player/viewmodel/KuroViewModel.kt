package com.kurovid.player.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.kurovid.player.BuildConfig
import com.kurovid.player.KuroVidApp
import com.kurovid.player.R
import com.kurovid.player.data.AppUpdateInfo
import com.kurovid.player.data.AspectMode
import com.kurovid.player.data.FilterChip
import com.kurovid.player.data.FormatUtils
import com.kurovid.player.data.KuroSettings
import com.kurovid.player.data.LibraryFilterEngine
import com.kurovid.player.data.LibrarySnapshot
import com.kurovid.player.data.MediaStoreScanner
import com.kurovid.player.data.RepeatModeOption
import com.kurovid.player.data.SortField
import com.kurovid.player.data.StreamEntry
import com.kurovid.player.data.UpdateChecker
import com.kurovid.player.data.VideoItem
import com.kurovid.player.player.ActivePlaybackState
import com.kurovid.player.player.AudioBoostController
import com.kurovid.player.player.ExternalSubtitle
import com.kurovid.player.player.FramePreviewLoader
import com.kurovid.player.player.PlaybackHeaderRegistry
import com.kurovid.player.player.PlaybackService
import com.kurovid.player.player.SleepTimerMode
import com.kurovid.player.player.SubtitleHelper
import com.kurovid.player.player.TrackOption
import com.kurovid.player.player.VideoTechStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

enum class PlayerDisplayMode {
    HIDDEN,
    EXPANDED,
    MINI
}

class KuroViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as KuroVidApp
    private val prefsStore = app.preferencesStore
    private val db = app.libraryDatabase

    val framePreviewLoader = FramePreviewLoader(application)

    val settings: StateFlow<KuroSettings> = prefsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, KuroSettings())

    val library: StateFlow<LibrarySnapshot> = db.snapshot

    private val _videos = MutableStateFlow<List<VideoItem>>(emptyList())
    val videos: StateFlow<List<VideoItem>> = _videos.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _selectedFilter = MutableStateFlow(FilterChip.ALL)
    val selectedFilter: StateFlow<FilterChip> = _selectedFilter.asStateFlow()

    private val _sortField = MutableStateFlow(SortField.DATE_ADDED)
    val sortField: StateFlow<SortField> = _sortField.asStateFlow()

    private val _sortAscending = MutableStateFlow(false)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    private val _queue = MutableStateFlow<List<VideoItem>>(emptyList())
    val queue: StateFlow<List<VideoItem>> = _queue.asStateFlow()

    private val _currentVideo = MutableStateFlow<VideoItem?>(null)
    val currentVideo: StateFlow<VideoItem?> = _currentVideo.asStateFlow()

    private val _playerDisplayMode = MutableStateFlow(PlayerDisplayMode.HIDDEN)
    val playerDisplayMode: StateFlow<PlayerDisplayMode> = _playerDisplayMode.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _aspectMode = MutableStateFlow(AspectMode.FIT)
    val aspectMode: StateFlow<AspectMode> = _aspectMode.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatModeOption.OFF)
    val repeatMode: StateFlow<RepeatModeOption> = _repeatMode.asStateFlow()

    private val _audioBoostPercent = MutableStateFlow(100)
    val audioBoostPercent: StateFlow<Int> = _audioBoostPercent.asStateFlow()

    private val _playbackState = MutableStateFlow(ActivePlaybackState())
    val playbackState: StateFlow<ActivePlaybackState> = _playbackState.asStateFlow()

    private val _mediaController = MutableStateFlow<MediaController?>(null)
    val mediaController: StateFlow<MediaController?> = _mediaController.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _sleepTimerMode = MutableStateFlow(SleepTimerMode.OFF)
    val sleepTimerMode: StateFlow<SleepTimerMode> = _sleepTimerMode.asStateFlow()

    private val _sleepRemainingSec = MutableStateFlow(0L)
    val sleepRemainingSec: StateFlow<Long> = _sleepRemainingSec.asStateFlow()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _updateDialogVisible = MutableStateFlow(false)
    val updateDialogVisible: StateFlow<Boolean> = _updateDialogVisible.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var lastSavedAtMs = 0L
    private var lastWatchTickAtMs = 0L
    private var lastExternalSubSourceUri: Uri? = null
    private var lastExternalSubName: String? = null
    private var pendingPlayRequest: Triple<VideoItem, List<VideoItem>, Long?>? = null

    init {
        connectMediaController()
        startProgressTicker()
    }

    private fun connectMediaController() {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    _mediaController.value = controller
                    controller.addListener(playerListener)
                    controller.setPlaybackSpeed(settings.value.defaultSpeed)
                    _aspectMode.value = settings.value.defaultAspectMode
                    syncFromController(controller)
                    pendingPlayRequest?.let { (video, q, startAt) ->
                        pendingPlayRequest = null
                        playVideoInternal(controller, video, q, startAt)
                    }
                } catch (_: Exception) {
                    _playbackState.update { it.copy(errorMessage = "Could not connect to playback service") }
                }
            },
            ContextCompat.getMainExecutor(app)
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val c = _mediaController.value ?: return
            if (playbackState == Player.STATE_ENDED) {
                _currentVideo.value?.let { vid ->
                    viewModelScope.launch {
                        db.savePosition(vid, c.duration.coerceAtLeast(0L))
                    }
                }
                if (_sleepTimerMode.value == SleepTimerMode.END_OF_VIDEO) {
                    cancelSleepTimer()
                    c.pause()
                    _playbackState.update { it.copy(isPlaying = false, isEnded = true, isBuffering = false) }
                    return
                }
                if (settings.value.autoPlayNext && _repeatMode.value != RepeatModeOption.ONE) {
                    if (!playNextIfAvailable(fromAutoEnd = true)) {
                        _playbackState.update { it.copy(isEnded = true, isBuffering = false, isPlaying = false) }
                    }
                } else {
                    _playbackState.update { it.copy(isEnded = true, isBuffering = false) }
                }
            } else {
                syncFromController(c)
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val c = _mediaController.value ?: return
            if (!isPlaying) {
                saveCurrentPositionNow(force = true)
            } else {
                lastWatchTickAtMs = System.currentTimeMillis()
            }
            syncFromController(c)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val c = _mediaController.value ?: return
            val id = mediaItem?.mediaId
            val matched = _queue.value.find { it.id == id }
            if (matched != null && matched.id != _currentVideo.value?.id) {
                _currentVideo.value = matched
                viewModelScope.launch { db.recordOpen(matched) }
            }
            syncFromController(c)
        }

        override fun onTracksChanged(tracks: Tracks) {
            val c = _mediaController.value ?: return
            updateTrackInfo(c, tracks)
        }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _playbackState.update {
                    it.copy(
                        videoWidth = videoSize.width,
                        videoHeight = videoSize.height,
                        pixelAspectRatio = if (videoSize.pixelWidthHeightRatio > 0f) videoSize.pixelWidthHeightRatio else 1f
                    )
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Playback error (${error.errorCodeName})"
                )
            }
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                val c = _mediaController.value
                if (c != null && _currentVideo.value != null) {
                    val now = System.currentTimeMillis()
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    val dur = c.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                        ?: _currentVideo.value?.durationMs
                        ?: 0L
                    val buf = c.bufferedPosition.coerceAtLeast(0L)
                    _playbackState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            bufferedPositionMs = buf,
                            isPlaying = c.isPlaying,
                            isBuffering = c.playbackState == Player.STATE_BUFFERING,
                            isEnded = c.playbackState == Player.STATE_ENDED
                        )
                    }
                    if (c.isPlaying && now - lastSavedAtMs >= 3500L) {
                        val delta = if (lastWatchTickAtMs > 0L) (now - lastWatchTickAtMs).coerceAtMost(5000L) else 0L
                        lastWatchTickAtMs = now
                        lastSavedAtMs = now
                        val active = _currentVideo.value
                        if (active != null && settings.value.rememberPosition) {
                            db.savePosition(active, pos, delta)
                        }
                    } else if (c.isPlaying && lastWatchTickAtMs == 0L) {
                        lastWatchTickAtMs = now
                    }
                }
                delay(250L)
            }
        }
    }

    private fun syncFromController(c: MediaController) {
        val dur = c.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _currentVideo.value?.durationMs
            ?: 0L
        val vs = c.videoSize
        _playbackState.update {
            it.copy(
                videoId = _currentVideo.value?.id,
                isPlaying = c.isPlaying,
                isBuffering = c.playbackState == Player.STATE_BUFFERING,
                isEnded = c.playbackState == Player.STATE_ENDED,
                positionMs = c.currentPosition.coerceAtLeast(0L),
                bufferedPositionMs = c.bufferedPosition.coerceAtLeast(0L),
                durationMs = dur,
                playbackSpeed = c.playbackParameters.speed,
                videoWidth = if (vs.width > 0) vs.width else it.videoWidth,
                videoHeight = if (vs.height > 0) vs.height else it.videoHeight,
                pixelAspectRatio = if (vs.pixelWidthHeightRatio > 0f) vs.pixelWidthHeightRatio else it.pixelAspectRatio,
                errorMessage = if (c.playerError == null) null else it.errorMessage
            )
        }
        updateTrackInfo(c, c.currentTracks)
    }

    private fun updateTrackInfo(c: MediaController, tracks: Tracks) {
        val videoOpts = mutableListOf<TrackOption>()
        val audioOpts = mutableListOf<TrackOption>()
        val subOpts = mutableListOf<TrackOption>()
        val params = c.trackSelectionParameters
        val videoDisabled = false
        var stats = VideoTechStats(
            container = _currentVideo.value?.let { FormatUtils.formatContainer(it.mimeType, it.displayName) }.orEmpty()
        )

        videoOpts.add(
            TrackOption(
                id = "video_auto",
                label = "Auto",
                isSelected = params.overrides.none { it.key.type == C.TRACK_TYPE_VIDEO },
                isAuto = true
            )
        )
        subOpts.add(
            TrackOption(
                id = "sub_off",
                label = "Off",
                isSelected = params.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT),
                isOff = true
            )
        )

        var anyTextSelected = false

        tracks.groups.forEachIndexed { gIdx, group ->
            val mediaTrackGroup = group.mediaTrackGroup
            when (group.type) {
                C.TRACK_TYPE_VIDEO -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val selected = group.isTrackSelected(tIdx)
                        if (selected) {
                            stats = stats.copy(
                                videoCodec = fmt.codecs ?: fmt.sampleMimeType.orEmpty().substringAfter('/'),
                                width = fmt.width.coerceAtLeast(0),
                                height = fmt.height.coerceAtLeast(0),
                                frameRate = if (fmt.frameRate > 0f) fmt.frameRate else 0f,
                                videoBitrateKbps = if (fmt.bitrate > 0) fmt.bitrate / 1000 else 0
                            )
                        }
                        if (group.isTrackSupported(tIdx) && !videoDisabled) {
                            val res = if (fmt.height > 0) "${fmt.height}p" else "Track ${tIdx + 1}"
                            val fps = if (fmt.frameRate >= 48f) " ${fmt.frameRate.toInt()}fps" else ""
                            val br = if (fmt.bitrate > 0) "${fmt.bitrate / 1000} kbps" else ""
                            videoOpts.add(
                                TrackOption(
                                    id = "v_${gIdx}_$tIdx",
                                    label = "$res$fps",
                                    detail = br,
                                    groupIndex = gIdx,
                                    trackIndex = tIdx,
                                    trackGroup = mediaTrackGroup,
                                    isSelected = selected && params.overrides.any { it.key.type == C.TRACK_TYPE_VIDEO }
                                )
                            )
                        }
                    }
                }

                C.TRACK_TYPE_AUDIO -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val selected = group.isTrackSelected(tIdx)
                        if (selected) {
                            stats = stats.copy(
                                audioCodec = fmt.codecs ?: fmt.sampleMimeType.orEmpty().substringAfter('/'),
                                audioBitrateKbps = if (fmt.bitrate > 0) fmt.bitrate / 1000 else 0,
                                sampleRateHz = if (fmt.sampleRate > 0) fmt.sampleRate else 0,
                                channelCount = if (fmt.channelCount > 0) fmt.channelCount else 0
                            )
                        }
                        val langName = fmt.language?.let { Locale.forLanguageTag(it).displayLanguage }
                            ?.takeIf { it.isNotBlank() } ?: "Audio ${audioOpts.size + 1}"
                        val label = fmt.label?.takeIf { it.isNotBlank() } ?: langName
                        val detail = buildString {
                            if (fmt.channelCount > 0) append("${fmt.channelCount}ch")
                            if (fmt.sampleRate > 0) {
                                if (isNotEmpty()) append(" • ")
                                append("${fmt.sampleRate / 1000}kHz")
                            }
                        }
                        audioOpts.add(
                            TrackOption(
                                id = "a_${gIdx}_$tIdx",
                                label = label,
                                language = fmt.language.orEmpty(),
                                detail = detail,
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                trackGroup = mediaTrackGroup,
                                isSelected = selected
                            )
                        )
                    }
                }

                C.TRACK_TYPE_TEXT -> {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val selected = group.isTrackSelected(tIdx) && !params.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
                        if (selected) anyTextSelected = true
                        val langName = fmt.language?.let { Locale.forLanguageTag(it).displayLanguage }
                            ?.takeIf { it.isNotBlank() }
                        val label = fmt.label?.takeIf { it.isNotBlank() }
                            ?: langName
                            ?: "Subtitle ${subOpts.size}"
                        subOpts.add(
                            TrackOption(
                                id = "s_${gIdx}_$tIdx",
                                label = label,
                                language = fmt.language.orEmpty(),
                                detail = fmt.sampleMimeType.orEmpty().substringAfter('/'),
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                trackGroup = mediaTrackGroup,
                                isSelected = selected
                            )
                        )
                    }
                }
            }
        }

        _playbackState.update {
            it.copy(
                videoTracks = videoOpts.distinctBy { opt -> if (opt.isAuto) "auto" else opt.label },
                audioTracks = audioOpts,
                subtitleTracks = subOpts,
                subtitlesEnabled = anyTextSelected,
                techStats = stats
            )
        }
    }

    fun scanVideos(context: Context = app, fromPullToRefresh: Boolean = false) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            val startedAt = System.currentTimeMillis()
            try {
                _videos.value = MediaStoreScanner.scanDeviceVideos(context)
                if (fromPullToRefresh) {
                    val elapsed = System.currentTimeMillis() - startedAt
                    if (elapsed < 300L) delay(300L - elapsed)
                }
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun setFilter(chip: FilterChip) {
        _selectedFilter.value = chip
    }

    fun setSort(field: SortField, ascending: Boolean) {
        _sortField.value = field
        _sortAscending.value = ascending
    }

    fun filteredVideos(
        videos: List<VideoItem>,
        chip: FilterChip,
        sort: SortField,
        asc: Boolean,
        snapshot: LibrarySnapshot,
        cfg: KuroSettings,
        folderPath: String? = null,
        query: String = ""
    ): List<VideoItem> {
        return LibraryFilterEngine.filterAndSort(
            videos = videos,
            chip = chip,
            sortField = sort,
            ascending = asc,
            snapshot = snapshot,
            hideShortClips = cfg.hideShortClips,
            folderPathFilter = folderPath,
            query = query
        )
    }

    fun playVideo(video: VideoItem, newQueue: List<VideoItem>? = null, startPositionOverrideMs: Long? = null) {
        saveCurrentPositionNow(force = true)
        val queueToUse = if (!newQueue.isNullOrEmpty()) {
            if (newQueue.any { it.id == video.id }) newQueue else listOf(video) + newQueue
        } else {
            val currentList = _videos.value
            if (currentList.any { it.id == video.id }) currentList else listOf(video)
        }
        val controller = _mediaController.value
        if (controller == null) {
            pendingPlayRequest = Triple(video, queueToUse, startPositionOverrideMs)
            _currentVideo.value = video
            _queue.value = queueToUse
            _playerDisplayMode.value = PlayerDisplayMode.EXPANDED
            return
        }
        playVideoInternal(controller, video, queueToUse, startPositionOverrideMs)
    }

    private fun playVideoInternal(
        controller: MediaController,
        video: VideoItem,
        queueToUse: List<VideoItem>,
        startPositionOverrideMs: Long?
    ) {
        lastExternalSubSourceUri = null
        lastExternalSubName = null
        _currentVideo.value = video
        _queue.value = queueToUse
        _playerDisplayMode.value = PlayerDisplayMode.EXPANDED
        _isLocked.value = false
        _aspectMode.value = settings.value.defaultAspectMode
        _playbackState.update {
            ActivePlaybackState(
                videoId = video.id,
                isBuffering = true,
                playbackSpeed = settings.value.defaultSpeed,
                durationMs = video.durationMs,
                videoWidth = video.width,
                videoHeight = video.height
            )
        }

        if (video.customHeaders.isNotEmpty()) {
            PlaybackHeaderRegistry.register(video.uri, video.customHeaders)
        }

        val mediaItems = queueToUse.map { buildMediaItem(it, null) }
        val startIndex = queueToUse.indexOfFirst { it.id == video.id }.coerceAtLeast(0)

        val savedPos = if (startPositionOverrideMs != null) {
            startPositionOverrideMs
        } else if (settings.value.rememberPosition && !video.isStream) {
            val candidate = library.value.positions[video.id] ?: 0L
            if (candidate > 3000L && (video.durationMs <= 0L || candidate < (video.durationMs * 0.92f).toLong())) {
                candidate
            } else 0L
        } else 0L

        controller.repeatMode = when (_repeatMode.value) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        }
        controller.setMediaItems(mediaItems, startIndex, savedPos)
        controller.setPlaybackSpeed(settings.value.defaultSpeed)
        controller.prepare()
        controller.play()

        lastWatchTickAtMs = System.currentTimeMillis()
        lastSavedAtMs = System.currentTimeMillis()

        viewModelScope.launch {
            db.recordOpen(video)
        }
    }

    private fun buildMediaItem(video: VideoItem, externalSub: ExternalSubtitle?): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(video.title)
            .setArtist(video.folderName)
            .build()

        val builder = MediaItem.Builder()
            .setMediaId(video.id)
            .setUri(Uri.parse(video.uri))
            .setMediaMetadata(metadata)

        if (video.isStream) {
            val guessed = FormatUtils.guessStreamMimeType(video.uri)
            if (guessed != "video/*") {
                builder.setMimeType(guessed)
            }
        }

        if (externalSub != null) {
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(externalSub.uri))
                .setMimeType(externalSub.mimeType)
                .setLanguage("en")
                .setLabel(externalSub.label)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_FORCED)
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }

        return builder.build()
    }

    fun openExternalUri(uri: Uri) {
        viewModelScope.launch {
            val item = MediaStoreScanner.resolveSingleUri(app, uri)
            if (item.isStream) {
                db.upsertStream(
                    StreamEntry(
                        id = UUID.randomUUID().toString(),
                        url = item.uri,
                        title = item.title
                    )
                )
            }
            playVideo(item, listOf(item))
        }
    }

    fun playStreamUrl(
        rawUrl: String,
        customTitle: String = "",
        userAgent: String = "",
        referer: String = "",
        saveBookmark: Boolean = false
    ) {
        val url = rawUrl.trim()
        if (!FormatUtils.isValidStreamUrl(url)) {
            showToast("Invalid URL")
            return
        }
        val title = customTitle.trim().ifEmpty { FormatUtils.guessStreamTitle(url) }
        val headers = buildMap {
            if (userAgent.isNotBlank()) put("User-Agent", userAgent.trim())
            if (referer.isNotBlank()) put("Referer", referer.trim())
        }
        val item = VideoItem(
            id = "stream_${url.hashCode()}",
            uri = url,
            title = title,
            displayName = url.substringAfterLast('/'),
            folderName = "Network Stream",
            folderPath = "stream",
            durationMs = 0L,
            sizeBytes = 0L,
            width = 0,
            height = 0,
            mimeType = FormatUtils.guessStreamMimeType(url),
            dateAddedSec = System.currentTimeMillis() / 1000L,
            dateModifiedSec = System.currentTimeMillis() / 1000L,
            isStream = true,
            customHeaders = headers
        )
        viewModelScope.launch {
            db.upsertStream(
                StreamEntry(
                    id = UUID.randomUUID().toString(),
                    url = url,
                    title = title,
                    userAgent = userAgent.trim(),
                    referer = referer.trim(),
                    isSaved = saveBookmark
                )
            )
        }
        playVideo(item, listOf(item))
    }

    fun togglePlayPause() {
        val c = _mediaController.value ?: return
        if (c.playbackState == Player.STATE_ENDED) {
            c.seekTo(0L)
            c.play()
        } else if (c.isPlaying) {
            c.pause()
        } else {
            c.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val c = _mediaController.value ?: return
        val dur = c.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: Long.MAX_VALUE
        val target = positionMs.coerceIn(0L, dur)
        c.seekTo(target)
        _playbackState.update { it.copy(positionMs = target, isEnded = false) }
    }

    fun seekBy(deltaMs: Long) {
        val c = _mediaController.value ?: return
        seekTo(c.currentPosition + deltaMs)
    }

    fun retryPlayback() {
        val c = _mediaController.value ?: return
        val pos = c.currentPosition.coerceAtLeast(0L)
        _playbackState.update { it.copy(errorMessage = null, isBuffering = true) }
        c.prepare()
        c.seekTo(pos)
        c.play()
    }

    fun playNextIfAvailable(fromAutoEnd: Boolean = false): Boolean {
        val c = _mediaController.value ?: return false
        val q = _queue.value
        val curIdx = q.indexOfFirst { it.id == _currentVideo.value?.id }
        val nextIdx = if (curIdx >= 0) curIdx + 1 else c.nextMediaItemIndex
        return if (nextIdx in q.indices) {
            val nextVideo = q[nextIdx]
            if (fromAutoEnd) {
                playVideoInternal(c, nextVideo, q, 0L)
            } else {
                playVideo(nextVideo, q, 0L)
            }
            true
        } else if (_repeatMode.value == RepeatModeOption.ALL && q.isNotEmpty()) {
            playVideoInternal(c, q.first(), q, 0L)
            true
        } else false
    }

    fun playPrevious() {
        val c = _mediaController.value ?: return
        if (c.currentPosition > 4000L) {
            seekTo(0L)
            return
        }
        val q = _queue.value
        val curIdx = q.indexOfFirst { it.id == _currentVideo.value?.id }
        if (curIdx > 0) {
            playVideo(q[curIdx - 1], q, 0L)
        } else {
            seekTo(0L)
        }
    }

    fun addPlayNext(video: VideoItem) {
        val curQueue = _queue.value.toMutableList()
        val active = _currentVideo.value
        if (active == null) {
            playVideo(video)
            return
        }
        curQueue.removeAll { it.id == video.id }
        val activeIdx = curQueue.indexOfFirst { it.id == active.id }
        val insertIdx = if (activeIdx >= 0) activeIdx + 1 else curQueue.size
        curQueue.add(insertIdx.coerceIn(0, curQueue.size), video)
        _queue.value = curQueue
        val c = _mediaController.value
        if (c != null) {
            val mediaIdx = c.currentMediaItemIndex
            c.addMediaItem((mediaIdx + 1).coerceIn(0, c.mediaItemCount), buildMediaItem(video, null))
        }
        showToast("Added to Play Next")
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _mediaController.value?.setPlaybackSpeed(clamped)
        _playbackState.update { it.copy(playbackSpeed = clamped) }
    }

    fun setAspectMode(mode: AspectMode) {
        _aspectMode.value = mode
    }

    fun cycleAspectMode(): AspectMode {
        val next = _aspectMode.value.next()
        _aspectMode.value = next
        return next
    }

    fun cycleRepeatMode() {
        val next = _repeatMode.value.next()
        _repeatMode.value = next
        _mediaController.value?.repeatMode = when (next) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        }
    }

    fun setRepeatMode(mode: RepeatModeOption) {
        _repeatMode.value = mode
        _mediaController.value?.repeatMode = when (mode) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        }
    }

    fun setAudioBoost(percent: Int) {
        val clamped = percent.coerceIn(100, 200)
        _audioBoostPercent.value = clamped
        AudioBoostController.setBoostPercent(clamped)
    }

    fun selectVideoTrack(option: TrackOption) {
        val c = _mediaController.value ?: return
        val builder = c.trackSelectionParameters.buildUpon()
        if (option.isAuto) {
            builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        } else if (option.trackGroup != null) {
            builder.setOverrideForType(
                TrackSelectionOverride(option.trackGroup, listOf(option.trackIndex))
            )
        }
        c.trackSelectionParameters = builder.build()
    }

    fun selectAudioTrack(option: TrackOption) {
        val c = _mediaController.value ?: return
        val group = option.trackGroup ?: return
        val builder = c.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group, listOf(option.trackIndex)))
        c.trackSelectionParameters = builder.build()
    }

    fun selectSubtitleTrack(option: TrackOption) {
        val c = _mediaController.value ?: return
        val builder = c.trackSelectionParameters.buildUpon()
        if (option.isOff) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else if (option.trackGroup != null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(
                TrackSelectionOverride(option.trackGroup, listOf(option.trackIndex))
            )
        }
        c.trackSelectionParameters = builder.build()
    }

    fun toggleSubtitlesQuick() {
        val c = _mediaController.value ?: return
        val state = _playbackState.value
        val hasRealSubs = state.subtitleTracks.any { !it.isOff }
        if (!hasRealSubs) return
        val builder = c.trackSelectionParameters.buildUpon()
        if (state.subtitlesEnabled) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            val firstReal = state.subtitleTracks.firstOrNull { !it.isOff && it.trackGroup != null }
            firstReal?.trackGroup?.let {
                builder.setOverrideForType(TrackSelectionOverride(it, listOf(firstReal.trackIndex)))
            }
        }
        c.trackSelectionParameters = builder.build()
    }

    fun loadExternalSubtitle(uri: Uri, displayName: String, offsetMs: Long = 0L) {
        val active = _currentVideo.value ?: return
        val c = _mediaController.value ?: return
        viewModelScope.launch {
            lastExternalSubSourceUri = uri
            lastExternalSubName = displayName
            val sub = SubtitleHelper.copyAndShiftSubtitle(app, uri, displayName, offsetMs)
            if (sub == null) {
                showToast("Could not read subtitle file")
                return@launch
            }
            applyExternalSubtitle(c, active, sub)
            showToast("Subtitle loaded: ${sub.label}")
        }
    }

    fun shiftExternalSubtitle(offsetMs: Long) {
        val srcUri = lastExternalSubSourceUri ?: return
        val srcName = lastExternalSubName ?: return
        val active = _currentVideo.value ?: return
        val c = _mediaController.value ?: return
        viewModelScope.launch {
            val sub = SubtitleHelper.copyAndShiftSubtitle(app, srcUri, srcName, offsetMs) ?: return@launch
            applyExternalSubtitle(c, active, sub)
        }
    }

    private fun applyExternalSubtitle(c: MediaController, active: VideoItem, sub: ExternalSubtitle) {
        val curPos = c.currentPosition.coerceAtLeast(0L)
        val wasPlaying = c.isPlaying
        val updatedItem = buildMediaItem(active, sub)
        c.setMediaItem(updatedItem, curPos)
        c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        c.prepare()
        if (wasPlaying) c.play()
        _playbackState.update { it.copy(externalSubtitle = sub, subtitlesEnabled = true) }
    }

    fun minimizePlayer() {
        _isFullscreen.value = false
        _isLocked.value = false
        _playerDisplayMode.value = PlayerDisplayMode.MINI
    }

    fun expandPlayer() {
        if (_currentVideo.value != null) {
            _playerDisplayMode.value = PlayerDisplayMode.EXPANDED
        }
    }

    fun closePlayer() {
        saveCurrentPositionNow(force = true)
        cancelSleepTimer()
        _mediaController.value?.let {
            it.stop()
            it.clearMediaItems()
        }
        _currentVideo.value = null
        _isFullscreen.value = false
        _isLocked.value = false
        _playerDisplayMode.value = PlayerDisplayMode.HIDDEN
    }

    fun setFullscreen(fullscreen: Boolean) {
        _isFullscreen.value = fullscreen
    }

    fun toggleFullscreen() {
        _isFullscreen.value = !_isFullscreen.value
    }

    fun setLocked(locked: Boolean) {
        _isLocked.value = locked
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerMode.value = SleepTimerMode.OFF
            _sleepRemainingSec.value = 0L
            return
        }
        _sleepTimerMode.value = SleepTimerMode.MINUTES
        _sleepRemainingSec.value = minutes * 60L
        sleepJob = viewModelScope.launch {
            while (_sleepRemainingSec.value > 0L) {
                delay(1000L)
                _sleepRemainingSec.update { (it - 1L).coerceAtLeast(0L) }
            }
            _mediaController.value?.pause()
            _sleepTimerMode.value = SleepTimerMode.OFF
            showToast("Sleep timer paused playback")
        }
    }

    fun setSleepTimerEndOfVideo() {
        sleepJob?.cancel()
        _sleepTimerMode.value = SleepTimerMode.END_OF_VIDEO
        _sleepRemainingSec.value = 0L
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        _sleepTimerMode.value = SleepTimerMode.OFF
        _sleepRemainingSec.value = 0L
    }

    fun saveCurrentPositionNow(force: Boolean = false) {
        val active = _currentVideo.value ?: return
        val c = _mediaController.value ?: return
        if (!settings.value.rememberPosition && !force) return
        val pos = c.currentPosition.coerceAtLeast(0L)
        if (pos <= 0L) return
        viewModelScope.launch {
            db.savePosition(active, pos)
        }
    }

    // Library mutations
    fun toggleFavorite(videoId: String) = viewModelScope.launch { db.toggleFavorite(videoId) }
    fun setWatched(videoId: String, watched: Boolean) = viewModelScope.launch { db.setWatched(videoId, watched) }
    fun createPlaylist(name: String) = viewModelScope.launch { db.createPlaylist(name) }
    fun deletePlaylist(id: String) = viewModelScope.launch { db.deletePlaylist(id) }
    fun toggleVideoInPlaylist(playlistId: String, videoId: String) = viewModelScope.launch {
        db.toggleVideoInPlaylist(playlistId, videoId)
    }
    fun addBookmark(video: VideoItem, posMs: Long, note: String) = viewModelScope.launch {
        db.addBookmark(video, posMs, note)
        showToast("Bookmark saved at ${FormatUtils.formatDuration(posMs)}")
    }
    fun removeBookmark(id: String) = viewModelScope.launch { db.removeBookmark(id) }
    fun toggleStreamSaved(streamId: String) = viewModelScope.launch { db.toggleStreamSaved(streamId) }
    fun removeStream(streamId: String) = viewModelScope.launch { db.removeStream(streamId) }
    fun saveStreamEntry(url: String, title: String, ua: String, referer: String) = viewModelScope.launch {
        if (!FormatUtils.isValidStreamUrl(url)) {
            showToast("Invalid URL")
            return@launch
        }
        db.upsertStream(
            StreamEntry(
                id = UUID.randomUUID().toString(),
                url = url.trim(),
                title = title.trim().ifEmpty { FormatUtils.guessStreamTitle(url) },
                userAgent = ua.trim(),
                referer = referer.trim(),
                isSaved = true
            )
        )
        showToast("Stream saved")
    }
    fun pushSearchQuery(query: String) = viewModelScope.launch { db.pushSearchQuery(query) }
    fun clearSearchHistory() = viewModelScope.launch { db.clearSearchHistory() }
    fun removeHistoryItem(videoId: String) = viewModelScope.launch { db.removeHistoryItem(videoId) }
    fun clearHistory() = viewModelScope.launch { db.clearHistory() }
    fun resetPositions() = viewModelScope.launch { db.resetPositions() }

    fun deleteDeviceVideo(video: VideoItem, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = MediaStoreScanner.deleteVideo(app, video)
            if (ok) {
                if (_currentVideo.value?.id == video.id) closePlayer()
                _videos.update { list -> list.filterNot { it.id == video.id } }
            }
            onDone(ok)
        }
    }

    fun updateSettings(transform: (KuroSettings) -> KuroSettings) {
        viewModelScope.launch {
            prefsStore.update(transform)
        }
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            try {
                if (manual) showToast(app.getString(R.string.update_checking))
                val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                if (info != null) {
                    _availableUpdate.value = info
                    _updateDialogVisible.value = true
                } else if (manual) {
                    showToast(app.getString(R.string.update_up_to_date, BuildConfig.VERSION_NAME))
                }
            } finally {
                _isCheckingUpdates.value = false
            }
        }
    }

    fun openUpdateDialog() {
        if (_availableUpdate.value != null) {
            _updateDialogVisible.value = true
        }
    }

    fun dismissUpdateDialog() {
        _updateDialogVisible.value = false
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        progressJob?.cancel()
        sleepJob?.cancel()
        saveCurrentPositionNow(force = true)
        framePreviewLoader.release()
        _mediaController.value?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
