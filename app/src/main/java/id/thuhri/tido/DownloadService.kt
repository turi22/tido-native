package id.thuhri.tido

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import id.thuhri.tido.data.ApiResult
import id.thuhri.tido.data.TidoApiClient
import id.thuhri.tido.data.TrackItem
import id.thuhri.tido.download.FlacDashAssembler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import id.thuhri.tido.util.AmbientBackdrop
import kotlin.math.pow

data class DownloadPillState(
    val visible: Boolean = false,
    val text: String = "",
    val progress: Int = -1,
    val isDone: Boolean = false,
    val isError: Boolean = false
)

private fun pillRelLuminance(c: Color): Float {
    fun ch(v: Float): Float =
        if (v <= 0.03928f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * ch(c.red) + 0.7152f * ch(c.green) + 0.0722f * ch(c.blue)
}

private fun computeSafeProgressFill(accent: Color, accentSoft: Color): Pair<Color, Color> {
    val darkInk = Color(0xFF0A0B0E)
    val whiteInk = Color.White
    val baseLum = pillRelLuminance(accent)
    return if (baseLum >= 0.26f) {
        val fill = if (baseLum < 0.30f) lerp(accent, whiteInk, 0.08f) else accent
        fill to darkInk
    } else {
        var fill = accent
        if (pillRelLuminance(fill) < 0.045f) {
            val liftTarget = if (pillRelLuminance(accentSoft) > 0.12f) accentSoft else Color(0xFF64748B)
            var t = 0.25f
            while (pillRelLuminance(fill) < 0.055f && t <= 0.65f) {
                fill = lerp(accent, liftTarget, t)
                t += 0.10f
            }
        }
        if (pillRelLuminance(fill) > 0.135f) {
            var t = 0.10f
            while (pillRelLuminance(fill) > 0.135f && t <= 0.55f) {
                fill = lerp(fill, darkInk, t)
                t += 0.06f
            }
        }
        fill to whiteInk
    }
}

@Composable
fun DownloadProgressPill(
    pill: DownloadPillState,
    ambient: AmbientBackdrop? = null
) {
    val shape = RoundedCornerShape(999.dp)
    val darkBase = Color(0xF20B0C10)
    val accent = remember(ambient) {
        if (ambient != null) {
            Color(
                red = ambient.accentR.coerceIn(0, 255),
                green = ambient.accentG.coerceIn(0, 255),
                blue = ambient.accentB.coerceIn(0, 255)
            )
        } else {
            Color(0xFF64748B)
        }
    }
    val accentSoft = remember(ambient) {
        if (ambient != null) Color(ambient.softArgb).copy(alpha = 1f) else Color(0xFFCBD5E1)
    }
    val (fillBase, filledTextColor) = remember(accent, accentSoft) {
        computeSafeProgressFill(accent, accentSoft)
    }
    val fillBrush = remember(fillBase, filledTextColor) {
        if (filledTextColor == Color.White) {
            Brush.horizontalGradient(listOf(lerp(fillBase, Color(0xFF0A0B0E), 0.14f), fillBase))
        } else {
            Brush.horizontalGradient(listOf(fillBase, lerp(fillBase, Color.White, 0.12f)))
        }
    }

    val animFrac = remember { Animatable(if (pill.progress in 0..99) pill.progress / 100f else 0f) }
    LaunchedEffect(pill.progress, pill.visible, pill.isDone, pill.isError) {
        if (!pill.visible || pill.isDone || pill.isError || pill.progress !in 0..99) {
            animFrac.snapTo(0f)
            return@LaunchedEffect
        }
        val target = (pill.progress / 100f).coerceIn(0f, 1f)
        if (target + 0.05f < animFrac.value) {
            animFrac.snapTo(target)
        } else {
            animFrac.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
    }

    val showFill = pill.progress in 0..99 && !pill.isError && !pill.isDone
    val baseBgColor = when {
        pill.isError -> Color(0xF02B1318)
        pill.isDone -> Color(0xF0112A20)
        else -> darkBase
    }
    val baseTintColor = when {
        pill.isError || pill.isDone -> Color.Transparent
        showFill -> accent.copy(alpha = 0.14f)
        else -> accent.copy(alpha = 0.20f)
    }
    val borderColor = when {
        pill.isError -> Color(0x99F87171)
        pill.isDone -> Color(0x884ADE80)
        else -> accent.copy(alpha = 0.52f)
    }

    Box(
        modifier = Modifier
            .widthIn(max = 310.dp)
            .shadow(elevation = 10.dp, shape = shape, clip = false)
            .clip(shape)
            .background(baseBgColor)
            .background(baseTintColor)
    ) {
        Text(
            text = pill.text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )

        if (showFill) {
            val edgeColor = if (filledTextColor == Color.White) {
                accentSoft.copy(alpha = 0.55f)
            } else {
                Color.White.copy(alpha = 0.55f)
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        val cutX = (size.width * animFrac.value).coerceIn(0f, size.width)
                        if (cutX > 0.5f) {
                            clipRect(left = 0f, top = 0f, right = cutX, bottom = size.height) {
                                this@drawWithContent.drawContent()
                                if (cutX < size.width - 1f) {
                                    drawLine(
                                        color = edgeColor,
                                        start = Offset(cutX, 0f),
                                        end = Offset(cutX, size.height),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                }
                            }
                        }
                    }
                    .background(fillBrush)
            ) {
                Text(
                    text = pill.text,
                    color = filledTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .border(1.dp, borderColor, shape)
        )
    }
}

class DownloadService : Service() {

    private data class DownloadJob(
        val track: TrackItem,
        val quality: String
    )

    private class CountingOutputStream(
        private val out: OutputStream,
        private val expectedBytes: Long,
        private val onProgress: (Int) -> Unit
    ) : OutputStream() {
        private var written = 0L
        private var lastPct = -1
        private var lastMs = 0L

        private fun report(added: Int) {
            if (expectedBytes <= 0L) return
            written += added
            val pct = ((written * 100L) / expectedBytes).toInt().coerceIn(0, 99)
            val now = SystemClock.elapsedRealtime()
            if (pct != lastPct && (now - lastMs >= 80L || pct >= 99 || pct == 0)) {
                lastPct = pct
                lastMs = now
                onProgress(pct)
            }
        }

        override fun write(b: Int) {
            out.write(b)
            report(1)
        }

        override fun write(b: ByteArray) {
            out.write(b)
            report(b.size)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            out.write(b, off, len)
            report(len)
        }

        override fun flush() {
            out.flush()
        }

        override fun close() {
            out.close()
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var api: TidoApiClient
    private lateinit var hostClient: OkHttpClient
    private lateinit var cdnClient: OkHttpClient
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeTask: Job? = null
    private var lastNotifyMs = 0L
    private var lastNotifyPct = -1

    override fun onCreate() {
        super.onCreate()
        api = sharedApi ?: TidoApiClient(applicationContext)
        hostClient = api.httpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
        cdnClient = hostClient.newBuilder()
            .cookieJar(CookieJar.NO_COOKIES)
            .build()
        ensureChannels(this)
        runCatching {
            File(cacheDir, "tido_dl").deleteRecursively()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL_ALL) {
            synchronized(queueLock) {
                jobQueue.clear()
                pendingIds.clear()
            }
            activeTask?.cancel()
            showStatusPill("Unduhan dibatalkan", progress = -1, isError = true, autoHideMs = 2600L)
            finishForegroundAndStop()
            return START_NOT_STICKY
        }

        val id = intent?.getStringExtra(EXTRA_ID).orEmpty().trim()
        if (id.isEmpty()) {
            finishForegroundAndStop()
            return START_NOT_STICKY
        }
        val track = TrackItem(
            id = id,
            title = intent?.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Track $id" },
            artist = intent?.getStringExtra(EXTRA_ARTIST).orEmpty().ifBlank { "Unknown Artist" },
            artistId = intent?.getStringExtra(EXTRA_ARTIST_ID).orEmpty(),
            album = intent?.getStringExtra(EXTRA_ALBUM).orEmpty(),
            albumId = intent?.getStringExtra(EXTRA_ALBUM_ID).orEmpty(),
            durationSec = intent?.getIntExtra(EXTRA_DURATION, 0) ?: 0,
            cover = intent?.getStringExtra(EXTRA_COVER).orEmpty()
        )
        val quality = intent?.getStringExtra(EXTRA_QUALITY).orEmpty().ifBlank { "lossless" }

        startForegroundCompat(buildProgressNotification(track.title, "Menyiapkan metadata & aliran audio...", 0, true))

        val shouldStart = synchronized(queueLock) {
            if (!pendingIds.add(track.id)) {
                false
            } else {
                jobQueue.addLast(DownloadJob(track, quality))
                if (!workerRunning) {
                    workerRunning = true
                    true
                } else {
                    emitToast("Ditambahkan ke antrean unduhan: ${track.title}")
                    false
                }
            }
        }

        if (shouldStart) {
            acquireWakeLock()
            activeTask = scope.launch { processQueue() }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        synchronized(queueLock) {
            workerRunning = false
            jobQueue.clear()
            pendingIds.clear()
        }
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun processQueue() {
        while (true) {
            val job = synchronized(queueLock) {
                if (jobQueue.isEmpty()) {
                    workerRunning = false
                    null
                } else {
                    jobQueue.removeFirst()
                }
            } ?: break

            try {
                refreshWakeLock()
                runSingleDownload(job)
            } catch (_: CancellationException) {
                break
            } catch (e: Exception) {
                val msg = e.message?.ifBlank { null } ?: "Gagal mengunduh lagu"
                showStatusPill("${job.track.title}: $msg", progress = -1, isError = true, autoHideMs = 4000L)
                postDoneNotification(job.track.title, msg, isError = true)
            } finally {
                synchronized(queueLock) {
                    pendingIds.remove(job.track.id)
                }
            }
        }

        val stillEmpty = synchronized(queueLock) { jobQueue.isEmpty() && !workerRunning }
        if (stillEmpty) {
            finishForegroundAndStop()
        }
    }

    private suspend fun runSingleDownload(job: DownloadJob) = coroutineScope {
        val tr = job.track
        showStatusPill("Menyiapkan metadata & aliran audio...", progress = -1)
        updateProgress(tr.title, "Menyiapkan metadata & aliran audio...", 0, indeterminate = true, force = true)

        val prep = when (val r = api.prepareDownload(tr, job.quality)) {
            is ApiResult.Success -> r.data
            is ApiResult.Unauthorized -> {
                onUnauthorizedListener?.invoke()
                throw IllegalStateException("Sesi berakhir, silakan login ulang")
            }
            is ApiResult.Error -> throw IllegalStateException(r.message)
        }

        onQuotaListener?.invoke(prep.unlimited, prep.remaining, prep.dailyLimit)

        val tags = HashMap<String, String>(prep.tags)
        if (tags["title"].isNullOrBlank()) tags["title"] = tr.title
        if (tags["artist"].isNullOrBlank()) tags["artist"] = tr.artist
        if (tags["album"].isNullOrBlank() && tr.album.isNotBlank()) tags["album"] = tr.album
        if (tags["album_artist"].isNullOrBlank()) tags["album_artist"] = tags["artist"].orEmpty()

        val coverDeferred = async {
            val rawCover = tags["cover"]?.ifBlank { null } ?: tr.cover
            fetchCover(rawCover)
        }

        val workDir = File(cacheDir, "tido_dl/${tr.id}_${System.nanoTime()}").apply { mkdirs() }
        try {
            val baseName = FlacDashAssembler.sanitizeFilename(
                "${tags["artist"] ?: tr.artist} - ${tags["title"] ?: tr.title}"
            )
            val savedName: String
            val onSavePct: (Int) -> Unit = { pct ->
                val msg = "Menyimpan ke Music/Tido... $pct%"
                showStatusPill(msg, progress = pct)
                updateProgress(tr.title, msg, pct, indeterminate = false)
            }

            if (prep.isDash && prep.manifestXml.isNotBlank()) {
                val parsed = FlacDashAssembler.parseDashMpd(prep.manifestXml)
                    ?: throw IllegalStateException("Manifest DASH tidak valid atau kosong")
                val totalSegs = parsed.mediaUrls.size
                val headerMsg = "Mengunduh header & $totalSegs segmen..."
                showStatusPill(headerMsg, progress = 0)
                updateProgress(tr.title, headerMsg, 0, indeterminate = false, force = true)

                val initBytes = if (parsed.initUrl.isNotBlank()) {
                    downloadBytesWithRetry(parsed.initUrl, 3)
                } else {
                    ByteArray(0)
                }

                val sem = Semaphore(4)
                val doneCount = AtomicInteger(0)
                val segFiles = Array(totalSegs) { idx -> File(workDir, "seg_$idx.mp4") }
                val jobs = parsed.mediaUrls.mapIndexed { idx, segUrl ->
                    async {
                        sem.withPermit {
                            downloadFileWithRetry(segUrl, segFiles[idx], 3)
                            val done = doneCount.incrementAndGet()
                            val pct = ((done * 100) / totalSegs).coerceIn(1, 99)
                            val segMsg = "Mengunduh segmen DASH: $done/$totalSegs ($pct%)"
                            showStatusPill(segMsg, progress = pct)
                            updateProgress(tr.title, segMsg, pct, indeterminate = false)
                        }
                    }
                }
                jobs.awaitAll()

                val cov = coverDeferred.await()
                val wantFlac = parsed.codecs.contains("flac") || !prep.isAac
                val streamInfo = if (wantFlac) FlacDashAssembler.extractStreamInfoFromInit(initBytes) else null
                val canAssembleFlac = streamInfo != null && segFiles.isNotEmpty() && FlacDashAssembler.segmentHasMdat(segFiles[0])

                if (canAssembleFlac && streamInfo != null) {
                    val estBytes = segFiles.sumOf { it.length() } + (cov?.first?.size?.toLong() ?: 0L)
                    showStatusPill("Menyimpan ke Music/Tido... 0%", progress = 0)
                    updateProgress(tr.title, "Menyimpan ke Music/Tido... 0%", 0, indeterminate = false, force = true)
                    val fileName = "$baseName.flac"
                    savedName = writeToMusicStorage(fileName, "audio/flac", tags, estBytes, onSavePct) { out ->
                        val bytes = FlacDashAssembler.writeTaggedFlacFromDash(
                            streamInfo = streamInfo,
                            segFiles = segFiles.toList(),
                            tags = tags,
                            coverBytes = cov?.first,
                            coverMime = cov?.second,
                            out = out
                        )
                        if (bytes <= 0L) throw IllegalStateException("Audio FLAC kosong")
                    }
                } else {
                    val estBytes = initBytes.size.toLong() + segFiles.sumOf { it.length() }
                    showStatusPill("Menyimpan ke Music/Tido... 0%", progress = 0)
                    updateProgress(tr.title, "Menyimpan ke Music/Tido... 0%", 0, indeterminate = false, force = true)
                    val fileName = "$baseName.m4a"
                    savedName = writeToMusicStorage(fileName, "audio/mp4", tags, estBytes, onSavePct) { out ->
                        if (initBytes.isNotEmpty()) out.write(initBytes)
                        val buf = ByteArray(64 * 1024)
                        for (sf in segFiles) {
                            FileInputStream(sf).use { inp ->
                                while (true) {
                                    val n = inp.read(buf)
                                    if (n <= 0) break
                                    out.write(buf, 0, n)
                                }
                            }
                        }
                    }
                }
            } else if (prep.url.isNotBlank()) {
                val directFile = File(workDir, "direct.bin")
                downloadDirectWithProgress(tr.title, prep.url, directFile)

                val head = ByteArray(12)
                val headRead = FileInputStream(directFile).use { it.read(head) }
                val isFlac = headRead >= 4 && FlacDashAssembler.isFlacBytes(head)
                val cov = coverDeferred.await()

                if (isFlac) {
                    val estBytes = directFile.length() + (cov?.first?.size?.toLong() ?: 0L)
                    showStatusPill("Menyimpan ke Music/Tido... 0%", progress = 0)
                    updateProgress(tr.title, "Menyimpan ke Music/Tido... 0%", 0, indeterminate = false, force = true)
                    val fileName = "$baseName.flac"
                    savedName = writeToMusicStorage(fileName, "audio/flac", tags, estBytes, onSavePct) { out ->
                        val ok = FlacDashAssembler.writeTaggedFlacFromDirectFile(
                            srcFile = directFile,
                            tags = tags,
                            coverBytes = cov?.first,
                            coverMime = cov?.second,
                            out = out
                        )
                        if (!ok) throw IllegalStateException("Gagal menulis tag FLAC")
                    }
                } else {
                    val isM4a = prep.isAac || (headRead >= 8 && String(head, 4, 4) == "ftyp")
                    val ext = if (isM4a) ".m4a" else ".flac"
                    val mime = if (isM4a) "audio/mp4" else "audio/flac"
                    val estBytes = directFile.length()
                    showStatusPill("Menyimpan ke Music/Tido... 0%", progress = 0)
                    updateProgress(tr.title, "Menyimpan ke Music/Tido... 0%", 0, indeterminate = false, force = true)
                    savedName = writeToMusicStorage("$baseName$ext", mime, tags, estBytes, onSavePct) { out ->
                        val buf = ByteArray(64 * 1024)
                        FileInputStream(directFile).use { inp ->
                            while (true) {
                                val n = inp.read(buf)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                            }
                        }
                    }
                }
            } else {
                throw IllegalStateException("Stream audio tidak tersedia untuk diunduh")
            }

            val doneMsg = "Tersimpan di Music/Tido/$savedName"
            showStatusPill(doneMsg, progress = 100, isDone = true, autoHideMs = 3400L)
            postDoneNotification(tr.title, doneMsg, isError = false)
        } finally {
            coverDeferred.cancel()
            runCatching { workDir.deleteRecursively() }
        }
    }

    private fun clientFor(url: String): OkHttpClient =
        if (url.startsWith(TidoApiClient.BASE_URL)) hostClient else cdnClient

    private suspend fun downloadBytesWithRetry(url: String, attempts: Int): ByteArray {
        var lastErr: Exception? = null
        repeat(attempts) { i ->
            try {
                val req = Request.Builder().url(url).get().build()
                clientFor(url).newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                    return resp.body?.bytes() ?: throw IllegalStateException("Respons kosong")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastErr = e
                if (i < attempts - 1) delay(450L * (i + 1))
            }
        }
        throw lastErr ?: IllegalStateException("Gagal mengunduh header")
    }

    private suspend fun downloadFileWithRetry(url: String, dest: File, attempts: Int) {
        var lastErr: Exception? = null
        repeat(attempts) { i ->
            try {
                val req = Request.Builder().url(url).get().build()
                clientFor(url).newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                    val body = resp.body ?: throw IllegalStateException("Segmen kosong")
                    body.byteStream().use { inp ->
                        FileOutputStream(dest).use { out ->
                            val buf = ByteArray(32 * 1024)
                            while (true) {
                                val n = inp.read(buf)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                            }
                        }
                    }
                    return
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastErr = e
                runCatching { dest.delete() }
                if (i < attempts - 1) delay(450L * (i + 1))
            }
        }
        throw lastErr ?: IllegalStateException("Gagal mengunduh segmen")
    }

    private fun downloadDirectWithProgress(title: String, url: String, dest: File) {
        val req = Request.Builder().url(url).get().build()
        clientFor(url).newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("CDN gagal merespons (${resp.code})")
            val body = resp.body ?: throw IllegalStateException("Respons audio kosong")
            val total = body.contentLength()
            var received = 0L
            var lastPillPct = -1
            var lastPillMs = 0L
            val buf = ByteArray(64 * 1024)
            body.byteStream().use { inp ->
                FileOutputStream(dest).use { out ->
                    while (true) {
                        val n = inp.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        received += n
                        val now = SystemClock.elapsedRealtime()
                        if (total > 0L) {
                            val pct = ((received * 100L) / total).toInt().coerceIn(0, 99)
                            val msg = "Mengunduh audio: $pct%"
                            if (pct != lastPillPct && (now - lastPillMs >= 80L || pct >= 99)) {
                                lastPillPct = pct
                                lastPillMs = now
                                showStatusPill(msg, progress = pct)
                            }
                            updateProgress(title, msg, pct, indeterminate = false)
                        } else if (now - lastPillMs >= 160L) {
                            lastPillMs = now
                            val msg = "Mengunduh audio: ${received / 1024} KB"
                            showStatusPill(msg, progress = -1)
                            updateProgress(title, msg, 0, indeterminate = true)
                        }
                    }
                }
            }
        }
    }

    private fun fetchCover(rawUrl: String): Pair<ByteArray, String?>? {
        if (rawUrl.isBlank()) return null
        val fullUrl = TidoApiClient.resolveUrl(rawUrl)
        return try {
            val shortClient = clientFor(fullUrl).newBuilder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder().url(fullUrl).get().build()
            shortClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                bytes to resp.header("Content-Type")
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun writeToMusicStorage(
        fileName: String,
        mimeType: String,
        tags: Map<String, String>,
        expectedBytes: Long = 0L,
        onWritePct: ((Int) -> Unit)? = null,
        writer: (OutputStream) -> Unit
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = contentResolver
            val col = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val fullCv = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Tido")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
                tags["title"]?.let { put(MediaStore.Audio.Media.TITLE, it) }
                tags["artist"]?.let { put(MediaStore.Audio.Media.ARTIST, it) }
                tags["album"]?.let { put(MediaStore.Audio.Media.ALBUM, it) }
            }
            val uri = try {
                resolver.insert(col, fullCv)
            } catch (_: Exception) {
                val minCv = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Tido")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                resolver.insert(col, minCv)
            } ?: throw IllegalStateException("Gagal membuat file di Music/Tido")

            try {
                resolver.openOutputStream(uri, "w")?.use { rawOut ->
                    val counted = CountingOutputStream(
                        BufferedOutputStream(rawOut, 64 * 1024),
                        expectedBytes
                    ) { pct -> onWritePct?.invoke(pct) }
                    writer(counted)
                    counted.flush()
                } ?: throw IllegalStateException("Tidak bisa membuka stream penyimpanan")

                val doneCv = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                resolver.update(uri, doneCv, null, null)

                val actualName = runCatching {
                    resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }.getOrNull()
                return actualName ?: fileName
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Tido")
            if (!dir.exists() && !dir.mkdirs()) {
                throw IllegalStateException("Gagal membuat folder Music/Tido")
            }
            val dot = fileName.lastIndexOf('.')
            val stem = if (dot > 0) fileName.substring(0, dot) else fileName
            val ext = if (dot > 0) fileName.substring(dot) else ""
            var dest = File(dir, fileName)
            var counter = 1
            while (dest.exists() && counter < 200) {
                dest = File(dir, "$stem ($counter)$ext")
                counter++
            }
            try {
                FileOutputStream(dest).use { rawOut ->
                    val counted = CountingOutputStream(
                        BufferedOutputStream(rawOut, 64 * 1024),
                        expectedBytes
                    ) { pct -> onWritePct?.invoke(pct) }
                    writer(counted)
                    counted.flush()
                }
                MediaScannerConnection.scanFile(this, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
                return dest.name
            } catch (e: Exception) {
                runCatching { dest.delete() }
                throw e
            }
        }
    }

    private fun startForegroundCompat(notif: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun finishForegroundAndStop() {
        releaseWakeLock()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun updateProgress(title: String, text: String, pct: Int, indeterminate: Boolean, force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && pct < 99 && (now - lastNotifyMs) < 250L && abs(pct - lastNotifyPct) < 3) {
            return
        }
        lastNotifyMs = now
        lastNotifyPct = pct
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIF_ID, buildProgressNotification(title, text, pct, indeterminate))
    }

    private fun buildProgressNotification(title: String, text: String, pct: Int, indeterminate: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPi = PendingIntent.getActivity(this, 0, openIntent, piFlags)

        val cancelIntent = Intent(this, DownloadService::class.java).apply { action = ACTION_CANCEL_ALL }
        val cancelPi = PendingIntent.getService(this, 1, cancelIntent, piFlags)

        return NotificationCompat.Builder(this, CH_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct.coerceIn(0, 100), indeterminate)
            .setContentIntent(openPi)
            .addAction(0, "Batal", cancelPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun postDoneNotification(title: String, text: String, isError: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val nid = 4210 + (doneNotifCounter.incrementAndGet() % 100)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, nid, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val icon = if (isError) android.R.drawable.stat_notify_error else android.R.drawable.stat_sys_download_done
        val notif = NotificationCompat.Builder(this, CH_DONE)
            .setSmallIcon(icon)
            .setContentTitle(if (isError) "Gagal: $title" else "Unduhan selesai: $title")
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        nm.notify(nid, notif)
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (wakeLock == null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tido:download_wl").apply {
                setReferenceCounted(false)
            }
        }
        refreshWakeLock()
    }

    private fun refreshWakeLock() {
        runCatching { wakeLock?.acquire(15 * 60 * 1000L) }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
    }

    private fun emitToast(msg: String) {
        onToastListener?.invoke(msg)
    }

    companion object {
        private const val CH_PROGRESS = "tido_downloads"
        private const val CH_DONE = "tido_downloads_done"
        private const val NOTIF_ID = 4201
        private const val ACTION_CANCEL_ALL = "id.thuhri.tido.action.CANCEL_DOWNLOADS"

        private const val EXTRA_ID = "id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_ARTIST = "artist"
        private const val EXTRA_ARTIST_ID = "artist_id"
        private const val EXTRA_ALBUM = "album"
        private const val EXTRA_ALBUM_ID = "album_id"
        private const val EXTRA_DURATION = "duration"
        private const val EXTRA_COVER = "cover"
        private const val EXTRA_QUALITY = "quality"

        private val queueLock = Any()
        private val jobQueue = ArrayDeque<DownloadJob>()
        private val pendingIds = HashSet<String>()
        private var workerRunning = false
        private val doneNotifCounter = AtomicInteger(0)

        private val mainHandler = Handler(Looper.getMainLooper())
        private val hidePillRunnable = Runnable {
            val cur = statusPillState.value
            if (cur.visible) {
                statusPillState.value = cur.copy(visible = false)
            }
        }

        val statusPillState = mutableStateOf(DownloadPillState())

        fun showStatusPill(
            text: String,
            progress: Int = -1,
            isDone: Boolean = false,
            isError: Boolean = false,
            autoHideMs: Long = 0L
        ) {
            mainHandler.post {
                mainHandler.removeCallbacks(hidePillRunnable)
                statusPillState.value = DownloadPillState(
                    visible = true,
                    text = text,
                    progress = progress,
                    isDone = isDone,
                    isError = isError
                )
                if (autoHideMs > 0L) {
                    mainHandler.postDelayed(hidePillRunnable, autoHideMs)
                }
            }
        }

        @Volatile var sharedApi: TidoApiClient? = null
        @Volatile var ownerHash: Int = 0
        @Volatile var onQuotaListener: ((Boolean, Int?, Int?) -> Unit)? = null
        @Volatile var onToastListener: ((String) -> Unit)? = null
        @Volatile var onUnauthorizedListener: (() -> Unit)? = null
        @Volatile var onRequestLegacyStorage: (() -> Unit)? = null
        @Volatile var onRequestNotifPermission: (() -> Unit)? = null

        private var pendingTrack: TrackItem? = null
        private var pendingQuality: String = "lossless"

        val ignoringBatteryOptState = mutableStateOf(true)
        val notifGrantedState = mutableStateOf(true)

        private fun ensureChannels(ctx: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (nm.getNotificationChannel(CH_PROGRESS) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CH_PROGRESS, "Progres Unduhan", NotificationManager.IMPORTANCE_LOW).apply {
                            description = "Menampilkan progres unduhan musik Tido"
                            setShowBadge(false)
                        }
                    )
                }
                if (nm.getNotificationChannel(CH_DONE) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CH_DONE, "Status Unduhan", NotificationManager.IMPORTANCE_LOW).apply {
                            description = "Memberi tahu saat unduhan musik selesai atau gagal"
                        }
                    )
                }
            }
        }

        fun requestDownloadWithChecks(ctx: Context, track: TrackItem, quality: String) {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                pendingTrack = track
                pendingQuality = quality
                onRequestLegacyStorage?.invoke()
                return
            }
            enqueue(ctx, track, quality)
        }

        fun onLegacyStoragePermissionResult(ctx: Context, granted: Boolean) {
            val tr = pendingTrack
            val q = pendingQuality
            pendingTrack = null
            if (granted && tr != null) {
                enqueue(ctx, tr, q)
            } else if (!granted) {
                onToastListener?.invoke("Izin penyimpanan diperlukan untuk mengunduh lagu")
            }
        }

        fun enqueue(ctx: Context, track: TrackItem, quality: String) {
            ensureChannels(ctx)
            val intent = Intent(ctx, DownloadService::class.java).apply {
                putExtra(EXTRA_ID, track.id)
                putExtra(EXTRA_TITLE, track.title)
                putExtra(EXTRA_ARTIST, track.artist)
                putExtra(EXTRA_ARTIST_ID, track.artistId)
                putExtra(EXTRA_ALBUM, track.album)
                putExtra(EXTRA_ALBUM_ID, track.albumId)
                putExtra(EXTRA_DURATION, track.durationSec)
                putExtra(EXTRA_COVER, track.cover)
                putExtra(EXTRA_QUALITY, quality)
            }
            ContextCompat.startForegroundService(ctx, intent)
        }

        fun isIgnoringBatteryOptimizations(ctx: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
            return pm?.isIgnoringBatteryOptimizations(ctx.packageName) ?: true
        }

        fun isNotifGranted(ctx: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun refreshPermissionStates(ctx: Context) {
            ignoringBatteryOptState.value = isIgnoringBatteryOptimizations(ctx)
            notifGrantedState.value = isNotifGranted(ctx)
        }

        fun maybePromptBatteryOnce(ctx: Context) {
            refreshPermissionStates(ctx)
            if (ignoringBatteryOptState.value) return
            val prefs = ctx.getSharedPreferences("tido_prefs", Context.MODE_PRIVATE)
            if (prefs.getBoolean("battery_prompt_shown", false)) return
            val act = ctx as? Activity ?: return
            if (act.isFinishing || act.isDestroyed) return
            prefs.edit().putBoolean("battery_prompt_shown", true).apply()
            AlertDialog.Builder(act)
                .setTitle("Izinkan Aktif di Background")
                .setMessage(
                    "Aktifkan pengecualian optimasi baterai agar pemutaran musik dan unduhan Tido tidak dihentikan Android saat aplikasi di-minimize atau layar mati."
                )
                .setPositiveButton("Izinkan") { _, _ -> openBatteryOptPrompt(act) }
                .setNegativeButton("Nanti", null)
                .show()
        }

        fun openBatteryOptPrompt(ctx: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
            try {
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${ctx.packageName}")
                ).apply {
                    if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(intent)
            } catch (_: Exception) {
                try {
                    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    ctx.startActivity(fallback)
                } catch (_: Exception) {
                    onToastListener?.invoke("Buka Pengaturan Aplikasi > Baterai > Tanpa batasan")
                }
            }
        }

        fun openNotifPermission(ctx: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isNotifGranted(ctx)) {
                val launcher = onRequestNotifPermission
                if (launcher != null) {
                    launcher.invoke()
                    return
                }
            }
            try {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                    if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}
