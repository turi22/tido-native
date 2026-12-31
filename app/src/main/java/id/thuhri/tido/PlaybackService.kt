package id.thuhri.tido

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.webkit.CookieManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.ForwardingPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.CommandButton
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.json.JSONObject
import java.io.File

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    companion object {
        const val CMD_PLAY_URL = "id.thuhri.tido.PLAY_URL"
        const val CMD_APPLY_PEQ = "id.thuhri.tido.APPLY_PEQ"
        @Volatile var lastSampleRate: Int = 0
        @Volatile var lastChannels: Int = 0
        @Volatile var lastEncoding: Int = 0
        @Volatile var lastMixerStatus: String = ""
        const val CMD_PLAY_DASH = "id.thuhri.tido.PLAY_DASH"
        const val CMD_STOP = "id.thuhri.tido.STOP"
        const val CMD_TOGGLE_LIKE = "id.thuhri.tido.TOGGLE_LIKE"
        const val CMD_SET_LIKED = "id.thuhri.tido.SET_LIKED"

        @Volatile var isLikedState: Boolean = false

        @Volatile var isPlayingState: Boolean = false
        @Volatile var positionMs: Long = 0L
        @Volatile var durationMs: Long = 0L
        @Volatile var activeTrackId: String = ""
        @Volatile var hasSource: Boolean = false
        @Volatile var audioSessionId: Int = 0
        @Volatile var eventListener: ((String, String) -> Unit)? = null
        @Volatile var keepAliveUntilMs: Long = 0L

        fun extendKeepAlive(durationMs: Long = 30_000L) {
            val until = android.os.SystemClock.elapsedRealtime() + durationMs
            if (until > keepAliveUntilMs) keepAliveUntilMs = until
        }

        fun shouldKeepWebViewAlive(): Boolean {
            return isPlayingState || android.os.SystemClock.elapsedRealtime() < keepAliveUntilMs
        }
    }

    private lateinit var exoPlayer: ExoPlayer
    private lateinit var dataSourceFactory: DefaultDataSource.Factory
    private var mediaSession: MediaSession? = null
    private var openedSessionId: Int = 0
    private lateinit var peqProcessor: ParametricEqProcessor
    private var aaudioSinkRef: AAudioMmapSink? = null
    private var lastActiveDeviceKey: String = ""
    private val deviceChangeRunnable = Runnable { handleAudioDeviceChanged() }
    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) { scheduleDeviceCheck() }
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) { scheduleDeviceCheck() }
    }
    private fun scheduleDeviceCheck() {
        mainHandler.removeCallbacks(deviceChangeRunnable)
        mainHandler.postDelayed(deviceChangeRunnable, 350L)
    }
    private var lastMpdPath: String? = null
    private var endedWakeLock: PowerManager.WakeLock? = null
    private var networkRetryCount: Int = 0
    private var pendingRetryPosMs: Long = 0L
    private var pendingRetryTrackId: String = ""
    private val networkRetryBackoffMs = longArrayOf(1_500L, 3_000L, 5_000L, 8_000L, 12_000L, 15_000L, 20_000L, 25_000L)
    private val networkRetryRunnable = Runnable {
        if (
            !hasSource ||
            !exoPlayer.playWhenReady ||
            exoPlayer.mediaItemCount == 0 ||
            exoPlayer.playbackState != Player.STATE_IDLE ||
            exoPlayer.playerError == null ||
            pendingRetryTrackId.isEmpty() || activeTrackId != pendingRetryTrackId
        ) {
            return@Runnable
        }
        acquireEndedWakeLock()
        try {
            if (pendingRetryPosMs > 0L) {
                DebugLog.i(this@PlaybackService, "RETRY", "exec tid=$activeTrackId seek=$pendingRetryPosMs try=$networkRetryCount ${netStatus()}")
                exoPlayer.seekTo(pendingRetryPosMs)
            }
            exoPlayer.prepare()
            exoPlayer.play()
        } catch (_: Exception) {}
    }

    private fun resetRetryState() {
        mainHandler.removeCallbacks(networkRetryRunnable)
        networkRetryCount = 0
        pendingRetryPosMs = 0L
        pendingRetryTrackId = ""
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    private val progressRunnable = object : Runnable {
        override fun run() {
            if (::exoPlayer.isInitialized && exoPlayer.isPlaying) {
                syncMetrics()
                emitEvent("timeupdate", buildStatePayload())
                mainHandler.postDelayed(this, 500L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        DiscordRpcClient.init(this)
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .build()
                .apply { setSmallIcon(R.drawable.ic_tido_notif) }
        )

        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)

        val resolvingHttpFactory = ResolvingDataSource.Factory(httpFactory) { dataSpec ->
            val urlStr = dataSpec.uri.toString()
            if (urlStr.startsWith("http://") || urlStr.startsWith("https://")) {
                val cookie = try {
                    CookieManager.getInstance().getCookie(urlStr)
                } catch (_: Exception) {
                    null
                }
                if (!cookie.isNullOrEmpty()) {
                    val headers = dataSpec.httpRequestHeaders + ("Cookie" to cookie)
                    return@Factory dataSpec.buildUpon().setHttpRequestHeaders(headers).build()
                }
            }
            dataSpec
        }

        dataSourceFactory = DefaultDataSource.Factory(this, resolvingHttpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        peqProcessor = ParametricEqProcessor { sr, ch, enc ->
            Companion.lastSampleRate = sr
            Companion.lastChannels = ch
            Companion.lastEncoding = enc
            mainHandler.post {
                val cfg = AudioPathHelper.loadPeq(this@PlaybackService)
                val status = AudioPathHelper.applyUsbBitPerfect(this@PlaybackService, cfg.bitPerfectUsb, sr, enc)
                Companion.lastMixerStatus = status
                DebugLog.i(this@PlaybackService, "AUD", "fmt sr=${sr}Hz ch=$ch ${AudioPathHelper.encodingName(enc)} peq=${cfg.enabled} mixer=$status")
            }
        }
        lastActiveDeviceKey = AudioPathHelper.deviceKey(AudioPathHelper.findActiveOutput(this))
        val startupPreset = AudioPathHelper.applyPresetForDevice(this, lastActiveDeviceKey)
        peqProcessor.updateConfig(AudioPathHelper.loadPeq(this))
        if (startupPreset != null) DebugLog.i(this, "AUD", "startup dev=$lastActiveDeviceKey preset=$startupPreset")
        (getSystemService(Context.AUDIO_SERVICE) as AudioManager).registerAudioDeviceCallback(audioDeviceCallback, mainHandler)

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                val rawSink = DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
                val aaSink = AAudioMmapSink(context).also {
                    it.setDesiredMode(AudioPathHelper.loadPeq(context).aaudioMode)
                    aaudioSinkRef = it
                }
                return object : androidx.media3.exoplayer.audio.ForwardingAudioSink(rawSink) {
                    private var pcmActive = false
                    private var pendingOut: java.nio.ByteBuffer? = null
                    private var sinkListener: androidx.media3.exoplayer.audio.AudioSink.Listener? = null
                    private var playing = false

                    override fun setListener(listener: androidx.media3.exoplayer.audio.AudioSink.Listener) {
                        sinkListener = listener
                        aaSink.setListener(listener)
                        super.setListener(listener)
                    }

                    override fun configure(
                        inputFormat: androidx.media3.common.Format,
                        specifiedBufferSize: Int,
                        outputChannels: IntArray?
                    ) {
                        pendingOut = null
                        val isPcm = inputFormat.sampleMimeType == androidx.media3.common.MimeTypes.AUDIO_RAW &&
                            inputFormat.channelCount > 0 && inputFormat.sampleRate > 0 &&
                            (inputFormat.pcmEncoding == C.ENCODING_PCM_16BIT ||
                                inputFormat.pcmEncoding == C.ENCODING_PCM_24BIT ||
                                inputFormat.pcmEncoding == C.ENCODING_PCM_32BIT ||
                                inputFormat.pcmEncoding == C.ENCODING_PCM_FLOAT)
                        if (isPcm) {
                            val outFmt = peqProcessor.configure(
                                androidx.media3.common.audio.AudioProcessor.AudioFormat(
                                    inputFormat.sampleRate,
                                    inputFormat.channelCount,
                                    inputFormat.pcmEncoding
                                )
                            )
                            pcmActive = outFmt != androidx.media3.common.audio.AudioProcessor.AudioFormat.NOT_SET
                            if (pcmActive) peqProcessor.flush()
                            aaSink.configure(inputFormat)
                        } else {
                            pcmActive = false
                            aaSink.reset()
                            android.util.Log.d(
                                "TIDO_SPEC",
                                "sink.configure non-PCM mime=${inputFormat.sampleMimeType} sr=${inputFormat.sampleRate} ch=${inputFormat.channelCount} enc=${inputFormat.pcmEncoding}"
                            )
                        }
                        super.configure(inputFormat, specifiedBufferSize, outputChannels)
                    }

                    override fun play() {
                        playing = true
                        if (aaSink.isActive()) {
                            aaSink.play()
                            sinkListener?.onPositionAdvancing(System.currentTimeMillis())
                        } else {
                            super.play()
                        }
                    }

                    override fun pause() {
                        playing = false
                        if (aaSink.isActive()) aaSink.pause()
                        super.pause()
                    }

                    override fun handleDiscontinuity() {
                        if (aaSink.isActive()) aaSink.handleDiscontinuity()
                        super.handleDiscontinuity()
                    }

                    override fun handleBuffer(
                        buffer: java.nio.ByteBuffer,
                        presentationTimeUs: Long,
                        encodedAccessUnitCount: Int
                    ): Boolean {
                        if (!pcmActive) {
                            return super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
                        }
                        val out = pendingOut ?: run {
                            if (!buffer.hasRemaining()) return true
                            val src = buffer.duplicate().order(buffer.order())
                            peqProcessor.queueInput(src)
                            val processed = peqProcessor.output
                            if (!processed.hasRemaining()) {
                                return true
                            }
                            processed.also { pendingOut = it }
                        }
                        val sw = aaSink.syncMode(playing, presentationTimeUs)
                        if (sw == AAudioMmapSink.SwitchEvent.TO_AAUDIO) {
                            super.flush()
                        } else if (sw == AAudioMmapSink.SwitchEvent.TO_DEFAULT) {
                            super.flush()
                            if (playing) super.play()
                        }
                        val consumed = if (aaSink.isActive()) {
                            aaSink.handleBuffer(out, presentationTimeUs)
                        } else {
                            super.handleBuffer(out, presentationTimeUs, encodedAccessUnitCount)
                        }
                        if (consumed) {
                            pendingOut = null
                            buffer.position(buffer.limit())
                        }
                        return consumed
                    }

                    override fun playToEndOfStream() {
                        if (aaSink.isActive()) aaSink.playToEndOfStream()
                        else super.playToEndOfStream()
                    }

                    override fun isEnded(): Boolean =
                        if (aaSink.isActive()) aaSink.isEnded() else super.isEnded()

                    override fun hasPendingData(): Boolean =
                        if (aaSink.isActive()) aaSink.hasPendingData() else super.hasPendingData()

                    override fun getCurrentPositionUs(sourceEnded: Boolean): Long =
                        if (aaSink.isActive()) aaSink.getCurrentPositionUs(sourceEnded)
                        else super.getCurrentPositionUs(sourceEnded)

                    override fun setPlaybackParameters(playbackParameters: androidx.media3.common.PlaybackParameters) {
                        aaSink.setPlaybackParameters(playbackParameters)
                        super.setPlaybackParameters(playbackParameters)
                    }

                    override fun setVolume(volume: Float) {
                        aaSink.setVolume(volume)
                        super.setVolume(volume)
                    }

                    override fun flush() {
                        pendingOut = null
                        if (pcmActive) peqProcessor.flush()
                        aaSink.flush()
                        super.flush()
                    }

                    override fun reset() {
                        pendingOut = null
                        pcmActive = false
                        playing = false
                        peqProcessor.reset()
                        aaSink.reset()
                        super.reset()
                    }

                    override fun release() {
                        aaSink.reset()
                        super.release()
                    }
                }
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER).setEnableAudioFloatOutput(true)

        exoPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exoPlayer.addAnalyticsListener(object : AnalyticsListener {
            override fun onAudioDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) {
                DebugLog.i(this@PlaybackService, "DEC", "name=$decoderName")
            }
            override fun onAudioInputFormatChanged(eventTime: AnalyticsListener.EventTime, format: Format, decoderReuseEvaluation: DecoderReuseEvaluation?) {
                DebugLog.i(this@PlaybackService, "DEC_IN", "mime=${format.sampleMimeType} sr=${format.sampleRate} ch=${format.channelCount} pcm=${format.pcmEncoding}")
            }
            override fun onAudioTrackInitialized(eventTime: AnalyticsListener.EventTime, audioTrackConfig: AudioSink.AudioTrackConfig) {
                Companion.lastSampleRate = audioTrackConfig.sampleRate
                Companion.lastEncoding = audioTrackConfig.encoding
                Companion.lastChannels = if (audioTrackConfig.channelConfig == android.media.AudioFormat.CHANNEL_OUT_MONO) 1 else 2
                DebugLog.i(this@PlaybackService, "TRK", "sr=${audioTrackConfig.sampleRate} enc=${AudioPathHelper.androidEncodingName(audioTrackConfig.encoding)} chCfg=${audioTrackConfig.channelConfig} buf=${audioTrackConfig.bufferSize}")
            }
            override fun onAudioSessionIdChanged(
                eventTime: AnalyticsListener.EventTime,
                audioSessionId: Int
            ) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
                    Companion.audioSessionId = audioSessionId
                    openAudioEffectSession(audioSessionId)
                }
            }
        })

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                syncMetrics()
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        DebugLog.i(this@PlaybackService, "EXO", "BUFFERING tid=$activeTrackId pos=$positionMs pwr=${exoPlayer.playWhenReady}")
                        if (exoPlayer.playWhenReady) extendKeepAlive(30_000L)
                        emitEvent("waiting", buildStatePayload())
                    }
                    Player.STATE_READY -> {
                        DebugLog.i(this@PlaybackService, "EXO", "READY tid=$activeTrackId pos=$positionMs dur=$durationMs pwr=${exoPlayer.playWhenReady}")
                        emitEvent("loadedmetadata", buildStatePayload())
                        emitEvent("canplay", buildStatePayload())
                        if (exoPlayer.isPlaying) {
                            DiscordRpcClient.updatePlayState(
                                this@PlaybackService, true, positionMs, durationMs,
                                Companion.lastSampleRate, Companion.lastEncoding
                            )
                        }
                    }
                    Player.STATE_ENDED -> {
                        DebugLog.i(this@PlaybackService, "EXO", "ENDED tid=$activeTrackId pos=$positionMs dur=$durationMs")
                        acquireEndedWakeLock()
                        isPlayingState = false
                        mainHandler.removeCallbacks(progressRunnable)
                        if (durationMs > 0L) positionMs = durationMs
                        emitEvent("timeupdate", buildStatePayload())
                        emitEvent("ended", buildStatePayload())
                        DiscordRpcClient.updatePlayState(
                            this@PlaybackService, false, positionMs, durationMs,
                            Companion.lastSampleRate, Companion.lastEncoding
                        )
                    }
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                DebugLog.i(this@PlaybackService, "EXO", "isPlaying=$isPlaying tid=$activeTrackId pos=${exoPlayer.currentPosition} state=${exoPlayer.playbackState} pwr=${exoPlayer.playWhenReady}")
                isPlayingState = isPlaying
                syncMetrics()
                if (isPlaying) {
                    networkRetryCount = 0
                    mainHandler.removeCallbacks(networkRetryRunnable)
                    releaseEndedWakeLock()
                    keepAliveUntilMs = 0L
                    val sid = exoPlayer.audioSessionId
                    if (sid != C.AUDIO_SESSION_ID_UNSET && sid > 0) {
                        Companion.audioSessionId = sid
                        if (openedSessionId != sid) openAudioEffectSession(sid)
                    }
                    emitEvent("play", buildStatePayload())
                    DiscordRpcClient.updatePlayState(
                        this@PlaybackService, true, positionMs, durationMs,
                        Companion.lastSampleRate, Companion.lastEncoding
                    )
                    mainHandler.removeCallbacks(progressRunnable)
                    mainHandler.post(progressRunnable)
                } else {
                    mainHandler.removeCallbacks(progressRunnable)
                    if (!exoPlayer.playWhenReady && exoPlayer.playbackState != Player.STATE_ENDED) {
                        networkRetryCount = 0
                        mainHandler.removeCallbacks(networkRetryRunnable)
                        keepAliveUntilMs = 0L
                        releaseEndedWakeLock()
                    }
                    emitEvent("pause", buildStatePayload())
                    DiscordRpcClient.updatePlayState(
                        this@PlaybackService, false, positionMs, durationMs,
                        Companion.lastSampleRate, Companion.lastEncoding
                    )
                }
            }
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
                ) {
                    syncMetrics()
                    DiscordRpcClient.onSeekOrPositionJump(
                        this@PlaybackService,
                        newPosition.positionMs.coerceAtLeast(0L),
                        durationMs,
                        exoPlayer.isPlaying
                    )
                }
            }


            override fun onPlayerError(error: PlaybackException) {
                val httpStatus = extractHttpStatus(error.cause)
                val errPosMs = exoPlayer.currentPosition.takeIf { it > 0L } ?: positionMs.coerceAtLeast(0L)
                val isExpiredHttp = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS &&
                    (httpStatus == 401 || httpStatus == 403 || httpStatus == 404 || httpStatus == 410)
                val isMissingMpd = error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND && activeTrackId.isNotEmpty()
                val needsRefresh = (isExpiredHttp || isMissingMpd) && hasSource && exoPlayer.playWhenReady
                DebugLog.i(this@PlaybackService, "ERR", "code=${error.errorCodeName} http=$httpStatus refresh=$needsRefresh msg=${error.message} cause=${formatCauseChain(error.cause)} ${netStatus()} tid=$activeTrackId pos=$errPosMs retry=$networkRetryCount")
                isPlayingState = false
                mainHandler.removeCallbacks(progressRunnable)
                if (pendingRetryTrackId.isNotEmpty() && pendingRetryTrackId != activeTrackId) networkRetryCount = 0
                val isRetryableNetwork =
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                if (!needsRefresh && isRetryableNetwork && hasSource && exoPlayer.playWhenReady && exoPlayer.mediaItemCount > 0 && networkRetryCount < networkRetryBackoffMs.size) {
                    pendingRetryPosMs = errPosMs; pendingRetryTrackId = activeTrackId
                    val delayMs = networkRetryBackoffMs[networkRetryCount]; networkRetryCount += 1
                    keepAliveUntilMs = maxOf(keepAliveUntilMs, android.os.SystemClock.elapsedRealtime() + delayMs + 20_000L)
                    acquireEndedWakeLock()
                    mainHandler.removeCallbacks(networkRetryRunnable)
                    mainHandler.postDelayed(networkRetryRunnable, delayMs)
                    emitEvent("waiting", buildStatePayload()); return
                }
                networkRetryCount = 0
                mainHandler.removeCallbacks(networkRetryRunnable)
                if (needsRefresh && activeTrackId.isNotEmpty()) {
                    keepAliveUntilMs = maxOf(keepAliveUntilMs, android.os.SystemClock.elapsedRealtime() + 25_000L)
                    acquireEndedWakeLock()
                }
                val po = JSONObject().put("code", error.errorCode).put("codeName", error.errorCodeName)
                    .put("message", error.message ?: "ExoPlayer error").put("trackId", activeTrackId)
                    .put("positionMs", errPosMs).put("needsRefresh", needsRefresh)
                if (httpStatus != null) po.put("httpStatus", httpStatus)
                emitEvent("error", po.toString())
            }
        })

        val forwardingPlayer = object : ForwardingPlayer(exoPlayer) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean = true
            override fun hasPreviousMediaItem(): Boolean = true

            override fun seekToNext() {
                emitEvent("next", buildStatePayload())
            }

            override fun seekToNextMediaItem() {
                emitEvent("next", buildStatePayload())
            }

            override fun seekToPrevious() {
                emitEvent("prev", buildStatePayload())
            }

            override fun seekToPreviousMediaItem() {
                emitEvent("prev", buildStatePayload())
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(sessionActivity)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(SessionCommand(CMD_PLAY_URL, Bundle.EMPTY))
                        .add(SessionCommand(CMD_PLAY_DASH, Bundle.EMPTY))
                        .add(SessionCommand(CMD_STOP, Bundle.EMPTY))
                        .add(SessionCommand(CMD_TOGGLE_LIKE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_LIKED, Bundle.EMPTY))
                        .add(SessionCommand(CMD_APPLY_PEQ, Bundle.EMPTY))
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        CMD_PLAY_URL -> {
                            val newTid = args.getString("trackId").orEmpty()
                            if (newTid != activeTrackId) {
                                isLikedState = false
                                updateLikeButton()
                            }
                            playDirectUrl(args)
                        }
                        CMD_PLAY_DASH -> {
                            val newTid = args.getString("trackId").orEmpty()
                            if (newTid != activeTrackId) {
                                isLikedState = false
                                updateLikeButton()
                            }
                            playDashFile(args)
                        }
                        CMD_STOP -> {
                            isLikedState = false
                            updateLikeButton()
                            stopPlayback()
                        }
                        CMD_TOGGLE_LIKE -> handleToggleLike()
                        CMD_SET_LIKED -> handleSetLiked(args)
                        CMD_APPLY_PEQ -> applyPeqFromPrefs()
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()

        updateLikeButton()
    }

    private fun extractHttpStatus(t: Throwable?): Int? {
        var cur = t; var d = 0
        while (cur != null && d < 6) {
            if (cur is HttpDataSource.InvalidResponseCodeException) return cur.responseCode
            cur = cur.cause; d += 1
        }
        return null
    }
    private fun playDirectUrl(args: Bundle) {
        val url = args.getString("url").orEmpty(); if (url.isBlank()) return
        val startPosMs = args.getLong("startPosMs", 0L).coerceAtLeast(0L)
        val tid = args.getString("trackId").orEmpty()
        val item = MediaItem.Builder().setMediaId(tid).setUri(url).setMediaMetadata(buildMetadata(args)).build()
        val source = DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(item)
        resetRetryState(); activeTrackId = tid; hasSource = true; positionMs = startPosMs; durationMs = 0L
        DiscordRpcClient.updateTrackStart(
            this,
            tid,
            args.getString("title").orEmpty(),
            args.getString("artist").orEmpty(),
            args.getString("album").orEmpty(),
            args.getString("cover").orEmpty(),
            startPosMs,
            0L,
            Companion.lastSampleRate,
            Companion.lastEncoding
        )
        if (startPosMs > 0L) { DebugLog.i(this, "SVC", "playUrl tid=$tid start=$startPosMs"); exoPlayer.setMediaSource(source, startPosMs) }
        else exoPlayer.setMediaSource(source)
        exoPlayer.prepare(); exoPlayer.playWhenReady = true
    }
    private fun playDashFile(args: Bundle) {
        val path = args.getString("mpdPath").orEmpty()
        val startPosMs = args.getLong("startPosMs", 0L).coerceAtLeast(0L)
        val tid = args.getString("trackId").orEmpty(); val file = File(path)
        if (path.isBlank() || !file.exists()) {
            val po = JSONObject().put("code", -1).put("codeName", "MPD_MISSING")
                .put("message", "File manifest DASH tidak ditemukan").put("trackId", tid)
                .put("positionMs", startPosMs).put("needsRefresh", tid.isNotEmpty()).toString()
            emitEvent("error", po); return
        }
        val item = MediaItem.Builder().setMediaId(tid).setUri(Uri.fromFile(file))
            .setMimeType(MimeTypes.APPLICATION_MPD).setMediaMetadata(buildMetadata(args)).build()
        val source = DashMediaSource.Factory(dataSourceFactory).createMediaSource(item)
        resetRetryState(); activeTrackId = tid; hasSource = true; positionMs = startPosMs; durationMs = 0L
        DiscordRpcClient.updateTrackStart(
            this,
            tid,
            args.getString("title").orEmpty(),
            args.getString("artist").orEmpty(),
            args.getString("album").orEmpty(),
            args.getString("cover").orEmpty(),
            startPosMs,
            0L,
            Companion.lastSampleRate,
            Companion.lastEncoding
        )
        if (startPosMs > 0L) { DebugLog.i(this, "SVC", "playDash tid=$tid start=$startPosMs"); exoPlayer.setMediaSource(source, startPosMs) }
        else exoPlayer.setMediaSource(source)
        exoPlayer.prepare(); exoPlayer.playWhenReady = true

        val oldPath = lastMpdPath
        lastMpdPath = path
        if (oldPath != null && oldPath != path) {
            mainHandler.postDelayed({
                try { File(oldPath).delete() } catch (_: Exception) {}
            }, 3000L)
        }
    }

    private fun stopPlayback() {
        DebugLog.i(this, "SVC", "stopPlayback tid=$activeTrackId pos=$positionMs")
        resetRetryState()
        mainHandler.removeCallbacks(progressRunnable)
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        hasSource = false
        isPlayingState = false
        positionMs = 0L
        durationMs = 0L
        activeTrackId = ""
        DiscordRpcClient.clearPlayback(this)
    }

    private fun buildMetadata(args: Bundle): MediaMetadata {
        val builder = MediaMetadata.Builder()
            .setTitle(args.getString("title").orEmpty())
            .setArtist(args.getString("artist").orEmpty())
        val cover = args.getString("cover").orEmpty()
        if (cover.startsWith("http://") || cover.startsWith("https://")) {
            builder.setArtworkUri(Uri.parse(cover))
        }
        return builder.build()
    }

    private fun syncMetrics() {
        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        val d = exoPlayer.duration
        durationMs = if (d == C.TIME_UNSET || d < 0L) 0L else d
    }

    private fun buildStatePayload(): String {
        return JSONObject()
            .put("playing", isPlayingState)
            .put("positionMs", positionMs)
            .put("durationMs", durationMs)
            .put("trackId", activeTrackId)
            .put("hasSource", hasSource)
            .put("audioSessionId", audioSessionId)
            .toString()
    }

    private fun openAudioEffectSession(sessionId: Int) {
        if (openedSessionId != 0 && openedSessionId != sessionId) {
            closeAudioEffectSession(openedSessionId)
        }
        val intent = Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        }
        sendBroadcast(intent)
        openedSessionId = sessionId
    }

    private fun handleAudioDeviceChanged() {
        val active = AudioPathHelper.findActiveOutput(this)
        val newKey = AudioPathHelper.deviceKey(active)
        if (newKey == lastActiveDeviceKey) return
        lastActiveDeviceKey = newKey
        val label = AudioPathHelper.deviceLabel(active)
        val appliedPreset = AudioPathHelper.applyPresetForDevice(this, newKey)
        val cfg = AudioPathHelper.loadPeq(this)
        if (::peqProcessor.isInitialized) peqProcessor.updateConfig(cfg)
        val status = AudioPathHelper.applyUsbBitPerfect(this, cfg.bitPerfectUsb, Companion.lastSampleRate, Companion.lastEncoding)
        Companion.lastMixerStatus = status
        DebugLog.i(this, "AUD", "dev=$newKey ($label) auto=${appliedPreset ?: "-"} peq=${cfg.enabled} mixer=$status")
        val info = org.json.JSONObject(AudioPathHelper.getAudioPathInfo(this))
            .put("autoSwitched", appliedPreset != null)
            .put("switchedPreset", appliedPreset ?: "")
        emitEvent("peqchanged", info.toString())
    }

    private fun applyPeqFromPrefs() {
        val cfg = AudioPathHelper.loadPeq(this)
        if (::peqProcessor.isInitialized) peqProcessor.updateConfig(cfg)
        aaudioSinkRef?.setDesiredMode(cfg.aaudioMode)
        val status = AudioPathHelper.applyUsbBitPerfect(this, cfg.bitPerfectUsb, Companion.lastSampleRate, Companion.lastEncoding)
        Companion.lastMixerStatus = status
        DebugLog.i(this, "AUD", "peq=${cfg.enabled} preamp=${cfg.preampDb} usbBP=${cfg.bitPerfectUsb} aaMode=${cfg.aaudioMode} sr=${Companion.lastSampleRate} mixer=$status")
    }

    private fun closeAudioEffectSession(sessionId: Int) {
        val intent = Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        }
        sendBroadcast(intent)
        if (openedSessionId == sessionId) openedSessionId = 0
    }

    private fun acquireEndedWakeLock() {
        try {
            extendKeepAlive(30_000L)
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (endedWakeLock == null) {
                endedWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TidoMusic:TrackEnded").apply {
                    setReferenceCounted(false)
                }
            }
            endedWakeLock?.acquire(50_000L)
        } catch (_: Exception) {}
    }

    private fun releaseEndedWakeLock() {
        try {
            mainHandler.removeCallbacks(networkRetryRunnable)
            if (endedWakeLock?.isHeld == true) endedWakeLock?.release()
        } catch (_: Exception) {}
    }

    private fun emitEvent(event: String, payloadJson: String) {
        if (event == "ended" || event == "next" || event == "prev" || event == "previous" || event == "error") {
            acquireEndedWakeLock()
        }
        eventListener?.invoke(event, payloadJson)
    }

    private fun buildLikeLayout(liked: Boolean): List<CommandButton> {
        val btn = CommandButton.Builder()
            .setDisplayName(if (liked) "Hapus dari Disukai" else "Sukai lagu")
            .setIconResId(if (liked) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_LIKE, Bundle.EMPTY))
            .setEnabled(true)
            .build()
        return listOf(btn)
    }

    private fun updateLikeButton() {
        val task = Runnable {
            mediaSession?.setCustomLayout(buildLikeLayout(isLikedState))
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run()
        } else {
            Handler(Looper.getMainLooper()).post(task)
        }
    }

    private fun handleToggleLike() {
        val listener = eventListener ?: return
        val tid = activeTrackId
        if (!hasSource && tid.isBlank()) return
        isLikedState = !isLikedState
        updateLikeButton()
        val payload = JSONObject()
            .put("trackId", tid)
            .put("liked", isLikedState)
            .toString()
        val notify = Runnable { listener.invoke("toggle_like", payload) }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            notify.run()
        } else {
            Handler(Looper.getMainLooper()).post(notify)
        }
    }

    private fun handleSetLiked(args: Bundle) {
        val trackId = args.getString("trackId").orEmpty()
        if (trackId.isNotEmpty() && activeTrackId.isNotEmpty() && trackId != activeTrackId) return
        val liked = args.getBoolean("liked", false)
        if (isLikedState != liked) {
            isLikedState = liked
            updateLikeButton()
        }
    }

    private fun formatCauseChain(t: Throwable?): String {
        if (t == null) return "none"
        val parts = mutableListOf<String>()
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && depth < 5) {
            val c = cur
            val msg = (c.message ?: "").replace('\n', ' ').take(120)
            parts.add("${c.javaClass.simpleName}:$msg")
            cur = c.cause
            depth += 1
        }
        return parts.joinToString(" -> ")
    }

    private fun netStatus(): String {
        return try {
            val cm = getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            val transport = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                val caps = cm?.let { c -> c.activeNetwork?.let { n -> c.getNetworkCapabilities(n) } }
                val t = when {
                    caps == null -> "NONE"
                    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
                    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELL"
                    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETH"
                    else -> "OTHER"
                }
                val inet = caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                val valid = caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
                "$t(inet=$inet,val=$valid)"
            } else {
                "API<23"
            }
            val restrict = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                cm?.restrictBackgroundStatus ?: -1
            } else -1
            val pm = getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
            val doze = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                pm?.isDeviceIdleMode ?: false
            } else false
            val ignBat = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                pm?.isIgnoringBatteryOptimizations(packageName) ?: false
            } else true
            "net=$transport doze=$doze ignBat=$ignBat restrict=$restrict"
        } catch (e: Exception) {
            "netErr=${e.javaClass.simpleName}"
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        DebugLog.i(this, "SVC", "onTaskRemoved pwr=${player?.playWhenReady} items=${player?.mediaItemCount} state=${player?.playbackState} retry=$networkRetryCount ${netStatus()}")
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(deviceChangeRunnable)
        try { (getSystemService(Context.AUDIO_SERVICE) as AudioManager).unregisterAudioDeviceCallback(audioDeviceCallback) } catch (_: Exception) {}
        DebugLog.i(this, "SVC", "onDestroy tid=$activeTrackId retry=$networkRetryCount")
        DiscordRpcClient.onServiceDestroyed()
        mainHandler.removeCallbacks(progressRunnable)
        mainHandler.removeCallbacks(networkRetryRunnable)
        aaudioSinkRef?.reset()
        if (openedSessionId != 0) closeAudioEffectSession(openedSessionId)
        try {
            if (endedWakeLock?.isHeld == true) endedWakeLock?.release()
        } catch (_: Exception) {}
        lastMpdPath?.let { try { File(it).delete() } catch (_: Exception) {} }
        mediaSession?.release()
        mediaSession = null
        exoPlayer.release()
        super.onDestroy()
    }
}
