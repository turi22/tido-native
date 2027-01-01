package id.thuhri.tido.player

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.mutableLongStateOf
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import id.thuhri.tido.PlaybackService
import id.thuhri.tido.data.ApiResult
import id.thuhri.tido.data.AudioQualityOption
import id.thuhri.tido.data.StreamData
import id.thuhri.tido.data.TidoApiClient
import id.thuhri.tido.data.TrackItem
import id.thuhri.tido.util.AmbientBackdrop
import id.thuhri.tido.util.AmbientBlur
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class RepeatMode { OFF, ALL, ONE, RADIO }

data class PlayerUiState(
    val currentTrack: TrackItem? = null,
    val queue: List<TrackItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val selectedQuality: AudioQualityOption = AudioQualityOption.LOSSLESS,
    val activeQualityBadge: String = "",
    val activeQualityDetail: String = "",
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val radioActive: Boolean = false,
    val isLiked: Boolean = false,
    val ambient: AmbientBackdrop? = null,
    val errorMessage: String? = null
)

class PlayerController(
    private val context: Context,
    private val api: TidoApiClient,
    private val scope: CoroutineScope,
    private val onLikeToggleFromService: (trackId: String, liked: Boolean) -> Unit,
    private val onQuotaUpdated: (unlimited: Boolean, remaining: Int?, dailyLimit: Int?) -> Unit,
    private val onUnauthorized: () -> Unit,
    private val isTrackLiked: (String) -> Boolean
) {
    private val appCtx = context.applicationContext
    private val prefs = appCtx.getSharedPreferences("tido_native_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        PlayerUiState(selectedQuality = AudioQualityOption.fromApi(prefs.getString("quality", "lossless")))
    )
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    // State frekuensi tinggi diisolasi agar perubahan waktu lagu tidak me-recompose seluruh layar
    val positionMsState = mutableLongStateOf(0L)
    val durationMsState = mutableLongStateOf(0L)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var loadJob: Job? = null
    private var ambientJob: Job? = null
    private var pollJob: Job? = null
    private var lastRetryTrackId: String = ""
    private var retryCount: Int = 0
    private var isForeground: Boolean = true
    private var pollIntervalMs: Long = 300L

    private val serviceListener: (String, String) -> Unit = { event, payloadJson ->
        scope.launch(Dispatchers.Main) {
            handleServiceEvent(event, payloadJson)
        }
    }

    private val mediaListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            updatePollLoop()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (playbackState == Player.STATE_ENDED && _state.value.currentTrack != null) {
                playNext(autoAdvance = true)
            }
        }
    }

    fun connect() {
        PlaybackService.eventListener = serviceListener
        val token = SessionToken(appCtx, ComponentName(appCtx, PlaybackService::class.java))
        val future = MediaController.Builder(appCtx, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val c = future.get()
                controller = c
                c.addListener(mediaListener)
                _state.update {
                    it.copy(isPlaying = c.isPlaying || PlaybackService.isPlayingState)
                }
                updatePollLoop()
            }
        }, ContextCompat.getMainExecutor(appCtx))
    }

    fun currentPositionMs(): Long {
        val ctrl = controller
        return if (ctrl != null) {
            ctrl.currentPosition.coerceAtLeast(0L)
        } else {
            PlaybackService.positionMs.coerceAtLeast(0L)
        }
    }

    fun setLifecycleForeground(foreground: Boolean) {
        isForeground = foreground
        updatePollLoop()
    }

    fun setHighFreqPolling(enabled: Boolean) {
        pollIntervalMs = if (enabled) 90L else 280L
        updatePollLoop()
    }

    private fun updatePollLoop() {
        val shouldRun = isForeground && _state.value.currentTrack != null && _state.value.isPlaying
        if (!shouldRun) {
            pollJob?.cancel()
            pollJob = null
            return
        }
        if (pollJob?.isActive == true) return
        pollJob = scope.launch(Dispatchers.Main) {
            while (isActive && isForeground && _state.value.isPlaying) {
                val pos = controller?.currentPosition?.coerceAtLeast(0L) ?: PlaybackService.positionMs
                val rawDur = controller?.duration?.takeIf { it > 0L }
                    ?: PlaybackService.durationMs.takeIf { it > 0L }
                    ?: ((_state.value.currentTrack?.durationSec ?: 0) * 1000L)
                positionMsState.longValue = pos
                if (rawDur > 0L) durationMsState.longValue = rawDur
                delay(pollIntervalMs)
            }
        }
    }

    fun setQuality(quality: AudioQualityOption) {
        prefs.edit().putString("quality", quality.apiValue).apply()
        val cur = _state.value.currentTrack
        val resumePos = positionMsState.longValue
        _state.update { it.copy(selectedQuality = quality) }
        if (cur != null) {
            loadAndPlayTrack(cur, forceRefresh = false, startPosMs = resumePos)
        }
    }

    fun syncLikedState(trackId: String, liked: Boolean) {
        if (_state.value.currentTrack?.id == trackId) {
            _state.update { it.copy(isLiked = liked) }
            val args = Bundle().apply {
                putString("trackId", trackId)
                putBoolean("liked", liked)
            }
            sendCmd(PlaybackService.CMD_SET_LIKED, args)
        }
    }

    fun playQueue(tracks: List<TrackItem>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val idx = startIndex.coerceIn(0, tracks.lastIndex)
        val track = tracks[idx]
        val keepShuffle = _state.value.shuffle
        queueBoundaryIdx = 0
        shuffleHistory.clear()
        shuffleRemaining = if (keepShuffle) buildShuffledRange(0, tracks.size, idx) else mutableListOf()
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = idx,
                radioActive = false,
                errorMessage = null
            )
        }
        lastRetryTrackId = ""
        retryCount = 0
        loadAndPlayTrack(track, forceRefresh = false, startPosMs = 0L)
    }

    fun playAtQueueIndex(index: Int) {
        playAtQueueIndexInternal(index, recordHistory = true)
    }

    private fun playAtQueueIndexInternal(index: Int, recordHistory: Boolean) {
        val s = _state.value
        val q = s.queue
        if (index !in q.indices) return
        if (recordHistory && s.currentIndex in q.indices && s.currentIndex != index) {
            shuffleHistory.add(s.currentIndex)
            if (shuffleHistory.size > 50) shuffleHistory.removeAt(0)
            shuffleRemaining.remove(index)
        }
        val track = q[index]
        _state.update { it.copy(currentIndex = index, errorMessage = null) }
        lastRetryTrackId = ""
        retryCount = 0
        loadAndPlayTrack(track, forceRefresh = false, startPosMs = 0L)
    }

    fun appendQueue(tracks: List<TrackItem>, fromRadio: Boolean = false) {
        if (tracks.isEmpty()) return
        var prevSize = 0
        var newSize = 0
        var isShuffle = false
        var curIdx = -1
        _state.update { s ->
            prevSize = s.queue.size
            val existing = s.queue.map { it.id }.toSet()
            val added = tracks.filter { it.id !in existing }
            newSize = prevSize + added.size
            isShuffle = s.shuffle
            curIdx = s.currentIndex
            s.copy(
                queue = s.queue + added,
                radioActive = if (fromRadio) true else s.radioActive,
                repeatMode = if (fromRadio) RepeatMode.RADIO else s.repeatMode
            )
        }
        if (isShuffle && newSize > prevSize) {
            pruneShufflePool(newSize, curIdx)
            val fresh = (prevSize until newSize).filter { it != curIdx }.shuffled()
            shuffleRemaining.addAll(fresh)
        }
    }

    fun togglePlayPause() {
        val c = controller
        if (c != null) {
            if (c.isPlaying) c.pause() else c.play()
        } else if (_state.value.currentTrack != null) {
            loadAndPlayTrack(_state.value.currentTrack!!, forceRefresh = false, startPosMs = positionMsState.longValue)
        }
    }

    fun seekToMs(ms: Long) {
        val safe = ms.coerceAtLeast(0L)
        positionMsState.longValue = safe
        controller?.seekTo(safe)
    }

    private var queueBoundaryIdx: Int = 0
    private var shuffleRemaining: MutableList<Int> = mutableListOf()
    private var shuffleHistory: MutableList<Int> = mutableListOf()

    private fun normalizeBoundary(queueSize: Int): Int {
        if (queueSize <= 0) return 0
        return queueBoundaryIdx.coerceIn(0, queueSize - 1)
    }

    private fun buildShuffledRange(startIdx: Int, endLen: Int, excludeIdx: Int): MutableList<Int> {
        val out = mutableListOf<Int>()
        val lo = startIdx.coerceIn(0, endLen)
        for (i in lo until endLen) {
            if (i != excludeIdx) out.add(i)
        }
        out.shuffle()
        return out
    }

    private fun pruneShufflePool(queueSize: Int, currentIdx: Int) {
        val b = normalizeBoundary(queueSize)
        val seen = HashSet<Int>()
        val cleaned = mutableListOf<Int>()
        for (idx in shuffleRemaining) {
            if (idx in b until queueSize && idx != currentIdx && seen.add(idx)) {
                cleaned.add(idx)
            }
        }
        shuffleRemaining = cleaned
        shuffleHistory = shuffleHistory.filter { it in b until queueSize }.toMutableList()
    }

    fun toggleShuffle() {
        val s = _state.value
        val nextShuffle = !s.shuffle
        if (nextShuffle) {
            val b = normalizeBoundary(s.queue.size)
            shuffleHistory.clear()
            shuffleRemaining = buildShuffledRange(b, s.queue.size, s.currentIndex)
        } else {
            shuffleRemaining.clear()
            shuffleHistory.clear()
        }
        _state.update { it.copy(shuffle = nextShuffle) }
    }

    private var radioJob: kotlinx.coroutines.Job? = null

    fun setRepeatMode(mode: RepeatMode) {
        _state.update {
            it.copy(
                repeatMode = mode,
                radioActive = if (mode == RepeatMode.RADIO) it.radioActive else false
            )
        }
    }

    fun cycleRepeat(): RepeatMode {
        var nextMode = RepeatMode.OFF
        _state.update {
            nextMode = if (it.radioActive) {
                RepeatMode.ALL
            } else {
                when (it.repeatMode) {
                    RepeatMode.OFF -> RepeatMode.ALL
                    RepeatMode.ALL -> RepeatMode.ONE
                    RepeatMode.ONE -> RepeatMode.RADIO
                    RepeatMode.RADIO -> RepeatMode.OFF
                }
            }
            it.copy(repeatMode = nextMode, radioActive = false)
        }
        return nextMode
    }

    private fun loadMoreRadioAndPlay(seedId: String) {
        if (radioJob?.isActive == true) return
        radioJob = scope.launch {
            val snap = _state.value
            val seeds = mutableListOf<String>()
            seeds.add(seedId)
            snap.currentTrack?.id?.let { if (it !in seeds) seeds.add(it) }
            val b = normalizeBoundary(snap.queue.size)
            if (snap.queue.size - b > 2) {
                snap.queue.getOrNull(b + (snap.queue.size - b) / 2)?.id?.let {
                    if (it !in seeds) seeds.add(it)
                }
            }
            val existing = snap.queue.map { it.id }.toMutableSet()
            var lastError: String? = null
            val toAdd = mutableListOf<TrackItem>()
            for (sId in seeds) {
                when (val r = api.fetchRadio(sId)) {
                    is ApiResult.Success -> {
                        for (item in r.data) {
                            if (existing.add(item.id)) toAdd.add(item)
                        }
                        if (toAdd.isNotEmpty()) break
                    }
                    is ApiResult.Unauthorized -> {
                        onUnauthorized()
                        return@launch
                    }
                    is ApiResult.Error -> lastError = r.message
                }
            }
            if (toAdd.isNotEmpty()) {
                var appendAt = -1
                var newSize = 0
                var isShuffle = false
                _state.update { cur ->
                    val curExisting = cur.queue.map { it.id }.toSet()
                    val fresh = toAdd.filter { it.id !in curExisting }
                    if (fresh.isNotEmpty()) {
                        appendAt = cur.queue.size
                        newSize = appendAt + fresh.size
                        isShuffle = cur.shuffle
                        cur.copy(queue = cur.queue + fresh, radioActive = true)
                    } else {
                        cur
                    }
                }
                if (appendAt >= 0) {
                    queueBoundaryIdx = appendAt
                    shuffleHistory.clear()
                    var nextIdx = appendAt
                    if (isShuffle) {
                        shuffleRemaining = buildShuffledRange(appendAt, newSize, -1)
                        if (shuffleRemaining.isNotEmpty()) {
                            nextIdx = shuffleRemaining.removeAt(0)
                        }
                    } else {
                        shuffleRemaining.clear()
                    }
                    playAtQueueIndexInternal(nextIdx, recordHistory = false)
                }
            } else if (lastError != null) {
                _state.update { it.copy(errorMessage = lastError) }
            }
        }
    }

    fun playNext(autoAdvance: Boolean = false) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (autoAdvance && s.repeatMode == RepeatMode.ONE && s.currentTrack != null) {
            seekToMs(0L)
            controller?.play()
            return
        }
        val b = normalizeBoundary(s.queue.size)
        val isRadio = s.radioActive || s.repeatMode == RepeatMode.RADIO
        if (s.shuffle && s.queue.size > 1) {
            pruneShufflePool(s.queue.size, s.currentIndex)
            if (shuffleRemaining.isNotEmpty()) {
                val picked = shuffleRemaining.removeAt(0)
                if (s.currentIndex in s.queue.indices) {
                    shuffleHistory.add(s.currentIndex)
                    if (shuffleHistory.size > 50) shuffleHistory.removeAt(0)
                }
                playAtQueueIndexInternal(picked, recordHistory = false)
                return
            }
            if (isRadio) {
                val seed = s.queue.lastOrNull()?.id ?: s.currentTrack?.id
                if (seed != null) loadMoreRadioAndPlay(seed)
                return
            }
            if (s.repeatMode == RepeatMode.ALL || !autoAdvance) {
                val pool = buildShuffledRange(b, s.queue.size, s.currentIndex)
                if (pool.isNotEmpty()) {
                    val picked = pool.removeAt(0)
                    shuffleRemaining = pool
                    if (s.currentIndex in s.queue.indices) {
                        shuffleHistory.add(s.currentIndex)
                        if (shuffleHistory.size > 50) shuffleHistory.removeAt(0)
                    }
                    playAtQueueIndexInternal(picked, recordHistory = false)
                } else if (s.queue.size > 1) {
                    playAtQueueIndexInternal((s.currentIndex + 1) % s.queue.size, recordHistory = false)
                }
                return
            }
            return
        }
        val nextIdx = when {
            s.currentIndex + 1 < s.queue.size -> s.currentIndex + 1
            isRadio -> {
                val seed = s.queue.lastOrNull()?.id ?: s.currentTrack?.id
                if (seed != null) loadMoreRadioAndPlay(seed)
                return
            }
            s.repeatMode == RepeatMode.ALL || !autoAdvance -> b.coerceIn(0, s.queue.lastIndex)
            else -> return
        }
        if (s.currentIndex in s.queue.indices) {
            shuffleHistory.add(s.currentIndex)
            if (shuffleHistory.size > 50) shuffleHistory.removeAt(0)
        }
        playAtQueueIndexInternal(nextIdx, recordHistory = false)
    }

    fun playPrevious() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (positionMsState.longValue > 3500L) {
            seekToMs(0L)
            return
        }
        if (s.shuffle && shuffleHistory.isNotEmpty()) {
            val prevFromHist = shuffleHistory.removeAt(shuffleHistory.lastIndex)
            if (prevFromHist in s.queue.indices) {
                val b = normalizeBoundary(s.queue.size)
                if (s.currentIndex in b until s.queue.size &&
                    s.currentIndex != prevFromHist &&
                    !shuffleRemaining.contains(s.currentIndex)
                ) {
                    shuffleRemaining.add(0, s.currentIndex)
                }
                playAtQueueIndexInternal(prevFromHist, recordHistory = false)
                return
            }
        }
        val prevIdx = if (s.currentIndex - 1 >= 0) s.currentIndex - 1 else s.queue.lastIndex
        playAtQueueIndexInternal(prevIdx, recordHistory = false)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun loadAndPlayTrack(track: TrackItem, forceRefresh: Boolean, startPosMs: Long) {
        loadJob?.cancel()
        val liked = isTrackLiked(track.id)
        positionMsState.longValue = startPosMs
        durationMsState.longValue = track.durationSec * 1000L
        _state.update {
            it.copy(
                currentTrack = track,
                isBuffering = true,
                isLiked = liked,
                errorMessage = null
            )
        }
        updateAmbientAsync(track.cover)

        loadJob = scope.launch {
            val quality = _state.value.selectedQuality
            when (val res = api.fetchStream(track.id, quality.apiValue, forceRefresh)) {
                is ApiResult.Success -> {
                    val sd = res.data
                    onQuotaUpdated(sd.unlimited, sd.remaining, sd.dailyLimit)
                    val (badge, detail) = formatQualityLabels(sd)
                    _state.update {
                        it.copy(
                            activeQualityBadge = badge,
                            activeQualityDetail = detail
                        )
                    }
                    dispatchToService(track, sd, startPosMs, liked)
                }
                is ApiResult.Unauthorized -> {
                    _state.update { it.copy(isBuffering = false, errorMessage = res.message) }
                    onUnauthorized()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isBuffering = false, errorMessage = res.message) }
                }
            }
        }
    }

    private suspend fun dispatchToService(track: TrackItem, sd: StreamData, startPosMs: Long, liked: Boolean) {
        val baseArgs = Bundle().apply {
            putString("trackId", track.id)
            putString("title", track.title.ifBlank { sd.title })
            putString("artist", track.artist.ifBlank { sd.artist })
            putString("album", track.album)
            putString("cover", track.cover)
            putLong("startPosMs", startPosMs.coerceAtLeast(0L))
        }

        if (sd.dashXml.isNotBlank()) {
            val mpdPath = withContext(Dispatchers.IO) {
                val file = File(appCtx.cacheDir, "tido_${System.currentTimeMillis()}.mpd")
                file.writeText(sd.dashXml, Charsets.UTF_8)
                appCtx.cacheDir.listFiles { f -> f.name.startsWith("tido_") && f.name.endsWith(".mpd") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.drop(2)
                    ?.forEach { runCatching { it.delete() } }
                file.absolutePath
            }
            baseArgs.putString("mpdPath", mpdPath)
            withContext(Dispatchers.Main) {
                sendCmd(PlaybackService.CMD_PLAY_DASH, baseArgs)
                sendCmd(PlaybackService.CMD_SET_LIKED, Bundle().apply {
                    putString("trackId", track.id)
                    putBoolean("liked", liked)
                })
            }
        } else if (sd.urls.isNotEmpty()) {
            baseArgs.putString("url", sd.urls.first())
            withContext(Dispatchers.Main) {
                sendCmd(PlaybackService.CMD_PLAY_URL, baseArgs)
                sendCmd(PlaybackService.CMD_SET_LIKED, Bundle().apply {
                    putString("trackId", track.id)
                    putBoolean("liked", liked)
                })
            }
        } else {
            _state.update { it.copy(isBuffering = false, errorMessage = "URL stream kosong") }
        }
    }

    private fun updateAmbientAsync(coverUrl: String) {
        ambientJob?.cancel()
        if (coverUrl.isBlank()) return
        ambientJob = scope.launch {
            val bmp = api.fetchCoverBitmap(coverUrl, targetPx = 96) ?: return@launch
            val amb = withContext(Dispatchers.Default) {
                val res = AmbientBlur.generate(bmp)
                bmp.recycle()
                res
            }
            _state.update { it.copy(ambient = amb) }
        }
    }

    private fun handleServiceEvent(event: String, payloadJson: String) {
        val obj = runCatching { JSONObject(payloadJson) }.getOrNull() ?: JSONObject()
        when (event) {
            "toggle_like" -> {
                val tid = obj.optString("trackId", _state.value.currentTrack?.id.orEmpty())
                val liked = obj.optBoolean("liked", false)
                if (tid.isNotBlank()) onLikeToggleFromService(tid, liked)
            }
            "next" -> playNext(autoAdvance = false)
            "prev", "previous" -> playPrevious()
            "ended", "track_ended" -> playNext(autoAdvance = true)
            "peqchanged" -> peqChangedTick.value += 1
            "error" -> {
                val tid = obj.optString("trackId", _state.value.currentTrack?.id.orEmpty())
                val needsRefresh = obj.optBoolean("needsRefresh", false)
                val pos = obj.optLong("positionMs", positionMsState.longValue)
                val msg = obj.optString("message", "Gagal memutar audio")
                val cur = _state.value.currentTrack
                if (needsRefresh && cur != null && cur.id == tid) {
                    if (lastRetryTrackId != tid) {
                        lastRetryTrackId = tid
                        retryCount = 0
                    }
                    if (retryCount < 1) {
                        retryCount += 1
                        loadAndPlayTrack(cur, forceRefresh = true, startPosMs = pos)
                        return
                    }
                }
                _state.update { it.copy(isBuffering = false, errorMessage = msg) }
            }
        }
    }

    val peqChangedTick = kotlinx.coroutines.flow.MutableStateFlow(0)

    fun applyPeq() {
        sendCmd(PlaybackService.CMD_APPLY_PEQ, Bundle.EMPTY)
    }

    private fun sendCmd(action: String, args: Bundle) {
        controller?.sendCustomCommand(SessionCommand(action, Bundle.EMPTY), args)
    }

    private fun formatQualityLabels(sd: StreamData): Pair<String, String> {
        val srKhz = if (sd.sampleRate > 0) {
            val v = sd.sampleRate / 1000.0
            if (v % 1.0 == 0.0) "${v.toInt()} kHz" else String.format(Locale.US, "%.1f kHz", v)
        } else ""
        return when {
            sd.isAac -> {
                val br = if (sd.bitrateKbps > 0) "${sd.bitrateKbps} kbps" else ""
                "AAC" to listOf("AAC", br, srKhz).filter { it.isNotBlank() }.joinToString(" • ")
            }
            sd.bitDepth >= 24 || sd.sampleRate > 48000 -> {
                "HI-RES" to listOf("Hi-Res FLAC", "${sd.bitDepth}-bit", srKhz).filter { it.isNotBlank() }.joinToString(" • ")
            }
            else -> {
                val bd = if (sd.bitDepth > 0) "${sd.bitDepth}-BIT" else ""
                val srCompact = srKhz.replace(" kHz", "kHz")
                "LOSSLESS" to listOf(bd, srCompact).filter { it.isNotBlank() }.joinToString(" / ")
            }
        }
    }

    fun stopAndClear() {
        loadJob?.cancel()
        pollJob?.cancel()
        sendCmd(PlaybackService.CMD_STOP, Bundle.EMPTY)
        _state.update {
            PlayerUiState(selectedQuality = it.selectedQuality)
        }
        positionMsState.longValue = 0L
        durationMsState.longValue = 0L
    }

    fun release() {
        loadJob?.cancel()
        ambientJob?.cancel()
        pollJob?.cancel()
        if (PlaybackService.eventListener === serviceListener) {
            PlaybackService.eventListener = null
        }
        controller?.removeListener(mediaListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
    }
}
