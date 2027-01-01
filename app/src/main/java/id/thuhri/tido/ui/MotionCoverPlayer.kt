package id.thuhri.tido.ui

import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.util.Base64
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import id.thuhri.tido.data.MotionPaletteData
import id.thuhri.tido.data.TidoApiClient
import id.thuhri.tido.util.AmbientBackdrop
import id.thuhri.tido.util.AmbientBlur
import java.net.URLEncoder

internal data class MotionPlaybackTarget(
    val rawUrl: String,
    val playbackUrl: String,
    val isHls: Boolean
)

private val APPLE_MOTION_HOST_REGEX = Regex(
    """^https://(?:[^/]*itunes\.apple\.com|is\d+-ssl\.mzstatic\.com)/""",
    RegexOption.IGNORE_CASE
)
private val M3U8_REGEX = Regex("""\.m3u8(?:[?#]|$)""", RegexOption.IGNORE_CASE)

internal fun toMotionPlaybackUrl(rawUrl: String, type: String): MotionPlaybackTarget? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return null
    val isHls = type.equals("hls", ignoreCase = true) || M3U8_REGEX.containsMatchIn(trimmed)
    val playbackUrl = if (isHls && APPLE_MOTION_HOST_REGEX.containsMatchIn(trimmed)) {
        "${TidoApiClient.BASE_URL}/api/web/motion_hls?url=${URLEncoder.encode(trimmed, "UTF-8")}"
    } else {
        trimmed
    }
    return MotionPlaybackTarget(rawUrl = trimmed, playbackUrl = playbackUrl, isHls = isHls)
}

internal fun decodeMotionPosterAmbient(
    palette: MotionPaletteData,
    fallbackAmbient: AmbientBackdrop?
): AmbientBackdrop? {
    if (!palette.ok) return null

    var baseBackdrop: AmbientBackdrop? = null
    val poster = palette.posterDataUrl
    if (poster.startsWith("data:image/", ignoreCase = true)) {
        val commaIdx = poster.indexOf(',')
        if (commaIdx > 0 && commaIdx < poster.length - 1) {
            val bmp = runCatching {
                val bytes = Base64.decode(poster.substring(commaIdx + 1), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
            if (bmp != null) {
                baseBackdrop = runCatching { AmbientBlur.generate(bmp) }.getOrNull()
                if (bmp !== baseBackdrop?.bitmap && bmp !== baseBackdrop?.glowBitmap) {
                    bmp.recycle()
                }
            }
        }
    }
    val chosen = baseBackdrop ?: fallbackAmbient ?: return null

    if (palette.mono) {
        val r = 203
        val g = 213
        val b = 225
        return chosen.copy(
            accentArgb = AndroidColor.rgb(r, g, b),
            accentR = r,
            accentG = g,
            accentB = b,
            softArgb = AndroidColor.rgb(226, 232, 240),
            fgArgb = AndroidColor.rgb(15, 23, 42)
        )
    }

    val accentColor = parseRgbTriple(palette.rgb)?.let { (r, g, b) ->
        AndroidColor.rgb(r, g, b)
    } ?: parseHexColor(palette.accentHex) ?: return null

    val r = AndroidColor.red(accentColor)
    val g = AndroidColor.green(accentColor)
    val b = AndroidColor.blue(accentColor)
    val softColor = parseHexColor(palette.softHex) ?: accentColor
    val fgColor = parseHexColor(palette.fgHex) ?: AndroidColor.WHITE

    return chosen.copy(
        accentArgb = accentColor,
        accentR = r,
        accentG = g,
        accentB = b,
        softArgb = softColor,
        fgArgb = fgColor
    )
}

private fun parseHexColor(raw: String?): Int? {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return null
    return runCatching { AndroidColor.parseColor(s) }.getOrNull()
}

private fun parseRgbTriple(raw: String?): Triple<Int, Int, Int>? {
    val parts = raw?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: return null
    if (parts.size < 3) return null
    return Triple(
        parts[0].coerceIn(0, 255),
        parts[1].coerceIn(0, 255),
        parts[2].coerceIn(0, 255)
    )
}

private fun applyCenterCropMatrix(tv: TextureView, videoW: Int, videoH: Int) {
    val viewW = tv.width.toFloat()
    val viewH = tv.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoW <= 0 || videoH <= 0) return
    val videoRatio = videoW.toFloat() / videoH.toFloat()
    val viewRatio = viewW / viewH
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
    }
    tv.setTransform(matrix)
}

@OptIn(UnstableApi::class)
@Composable
internal fun MotionCoverVideoLayer(
    target: MotionPlaybackTarget,
    playNow: Boolean,
    requestHeadersProvider: ((String) -> Map<String, String>)?,
    onPlayingFrameChanged: (Boolean) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestOnPlayingFrame by rememberUpdatedState(onPlayingFrameChanged)
    val latestOnError by rememberUpdatedState(onError)
    val latestHeadersProvider by rememberUpdatedState(requestHeadersProvider)

    var frameReady by remember(target.playbackUrl) { mutableStateOf(false) }
    val videoDims = remember { intArrayOf(0, 0) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val exoPlayer = remember(context) {
        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setMaxVideoSize(768, 768)
                    .setPreferredVideoMimeTypes(MimeTypes.VIDEO_H264)
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            )
        }
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setAudioAttributes(AudioAttributes.DEFAULT, false)
            .build()
            .apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = false
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                frameReady = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val effW = if (videoSize.width > 0) {
                    (videoSize.width * videoSize.pixelWidthHeightRatio.coerceAtLeast(0.01f)).toInt()
                } else {
                    0
                }
                val effH = videoSize.height
                videoDims[0] = effW
                videoDims[1] = effH
                textureViewRef?.let { applyCenterCropMatrix(it, effW, effH) }
            }

            override fun onPlayerError(error: PlaybackException) {
                frameReady = false
                latestOnPlayingFrame(false)
                latestOnError()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            latestOnPlayingFrame(false)
            exoPlayer.removeListener(listener)
            runCatching {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                textureViewRef?.let { exoPlayer.clearVideoTextureView(it) }
                exoPlayer.release()
            }
        }
    }

    LaunchedEffect(target.playbackUrl, target.isHls) {
        frameReady = false
        videoDims[0] = 0
        videoDims[1] = 0
        val headers = latestHeadersProvider?.invoke(target.playbackUrl).orEmpty()
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(false)
        if (headers.isNotEmpty()) {
            dataSourceFactory.setDefaultRequestProperties(headers)
        }
        val mediaItemBuilder = MediaItem.Builder().setUri(target.playbackUrl)
        if (target.isHls) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        val mediaItem = mediaItemBuilder.build()
        val source = if (target.isHls) {
            HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)
        } else {
            ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(mediaItem)
        }
        exoPlayer.setMediaSource(source)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = playNow
    }

    LaunchedEffect(playNow, exoPlayer) {
        exoPlayer.playWhenReady = playNow
    }

    val isShowingFrame = frameReady && playNow
    LaunchedEffect(isShowingFrame) {
        latestOnPlayingFrame(isShowingFrame)
    }

    AndroidView(
        modifier = modifier.alpha(if (isShowingFrame) 1f else 0f),
        factory = { ctx ->
            TextureView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                isOpaque = false
                addOnLayoutChangeListener { _: View, _, _, _, _, _, _, _, _ ->
                    applyCenterCropMatrix(this, videoDims[0], videoDims[1])
                }
                textureViewRef = this
                exoPlayer.setVideoTextureView(this)
            }
        },
        update = { tv ->
            textureViewRef = tv
            if (videoDims[0] > 0 && videoDims[1] > 0) {
                applyCenterCropMatrix(tv, videoDims[0], videoDims[1])
            }
        }
    )
}
