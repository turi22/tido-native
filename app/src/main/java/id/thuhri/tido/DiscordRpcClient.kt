package id.thuhri.tido

import android.content.Context
import android.os.SystemClock
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

object DiscordRpcClient {
    private const val PREFS_NAME = "tido_discord_rpc"
    private const val GATEWAY_HOST = "gateway.discord.gg"
    private const val GATEWAY_PORT = 443
    private const val GATEWAY_PATH = "/?v=10&encoding=json"
    private const val DEFAULT_BASE_URL = "https://tidal.thuhri.my.id"
    private const val DEFAULT_APP_NAME = "tidal.thuhri.my.id"
    private const val MAX_COVER_CACHE = 80
    private const val COVER_FAIL_COOLDOWN_MS = 300_000L
    private const val RATE_WINDOW_MS = 20_000L
    private const val RATE_MAX_SENDS = 4

    data class Config(
        val enabled: Boolean = false,
        val token: String = "",
        val applicationId: String = "",
        val appName: String = DEFAULT_APP_NAME,
        val status: String = "online",
        val activityType: Int = 2,
        val leadWithSong: Boolean = true,
        val showQuality: Boolean = true,
        val deepLinkEnabled: Boolean = true,
        val baseUrl: String = DEFAULT_BASE_URL,
        val btn1Enabled: Boolean = false,
        val btn1Label: String = "Dengar di tido",
        val btn1Url: String = "{track_url}",
        val btn2Enabled: Boolean = false,
        val btn2Label: String = "Buka Web Player",
        val btn2Url: String = "{base_url}"
    )

    data class TrackSnapshot(
        val trackId: String = "",
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val coverUrl: String = "",
        val qualityLabel: String = "",
        val isPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val sampleRate: Int = 0,
        val encoding: Int = 0
    )

    private data class ExtraMeta(
        val trackId: String,
        val title: String,
        val artist: String,
        val album: String,
        val coverUrl: String,
        val qualityLabel: String,
        val durationMs: Long
    )

    private val worker = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "drpc-worker").apply { isDaemon = true }
    }
    private val hbScheduler = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "drpc-hb").apply { isDaemon = true }
    }
    private val rng = SecureRandom()
    private val connGen = AtomicInteger(0)
    private val ready = AtomicBoolean(false)
    private val waitingAck = AtomicBoolean(false)

    private val stateLock = Any()
    private val writeLock = Any()
    private val cacheLock = Any()
    private val rateLock = Any()

    @Volatile private var appCtx: Context? = null
    @Volatile private var activeSocket: SSLSocket? = null
    @Volatile private var activeOut: OutputStream? = null
    @Volatile private var activeGen: Int = 0
    @Volatile private var lastSeq: Int? = null
    @Volatile private var reconnectAttempt: Int = 0
    @Volatile private var stoppedByFatalClose: Boolean = false

    @Volatile private var connState: String = "disconnected"
    @Volatile private var connectedUser: String = ""
    @Volatile private var lastError: String = ""
    @Volatile private var lastCloseCode: Int = 0
    @Volatile private var lastCoverStatus: String = "-"
    @Volatile private var lastSentSummary: String = "-"
    @Volatile private var lastSentAtMs: Long = 0L

    private var hbFuture: ScheduledFuture<*>? = null
    private var reconnectFuture: ScheduledFuture<*>? = null
    private var presenceFuture: ScheduledFuture<*>? = null

    private var snapshot = TrackSnapshot()
    private var lastExtraMeta: ExtraMeta? = null
    private val sendTimestamps = ArrayDeque<Long>()

    private val coverCache = object : LinkedHashMap<String, String>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > MAX_COVER_CACHE
        }
    }
    private val coverFailAt = LinkedHashMap<String, Long>()

    fun init(context: Context) {
        if (appCtx == null) {
            appCtx = context.applicationContext
        }
        val cfg = loadConfig()
        if (cfg.enabled && cfg.token.isNotBlank() && connState == "disconnected" && !stoppedByFatalClose) {
            ensureConnected()
        }
    }

    fun loadConfig(): Config {
        val ctx = appCtx ?: return Config()
        val p = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawStatus = p.getString("status", "online").orEmpty()
        val status = if (rawStatus in setOf("online", "idle", "dnd", "invisible")) rawStatus else "online"
        val rawType = p.getInt("activityType", 2)
        val actType = if (rawType in setOf(0, 2, 3, 5)) rawType else 2
        return Config(
            enabled = p.getBoolean("enabled", false),
            token = p.getString("token", "").orEmpty(),
            applicationId = p.getString("applicationId", "").orEmpty().trim(),
            appName = p.getString("appName", DEFAULT_APP_NAME).orEmpty().ifBlank { DEFAULT_APP_NAME },
            status = status,
            activityType = actType,
            leadWithSong = p.getBoolean("leadWithSong", true),
            showQuality = p.getBoolean("showQuality", true),
            deepLinkEnabled = p.getBoolean("deepLinkEnabled", true),
            baseUrl = cleanHttpUrl(p.getString("baseUrl", DEFAULT_BASE_URL).orEmpty()).ifBlank { DEFAULT_BASE_URL },
            btn1Enabled = p.getBoolean("btn1Enabled", false),
            btn1Label = p.getString("btn1Label", "Dengar di tido").orEmpty(),
            btn1Url = p.getString("btn1Url", "{track_url}").orEmpty(),
            btn2Enabled = p.getBoolean("btn2Enabled", false),
            btn2Label = p.getString("btn2Label", "Buka Web Player").orEmpty(),
            btn2Url = p.getString("btn2Url", "{base_url}").orEmpty()
        )
    }

    fun getConfigJson(context: Context): String {
        init(context)
        val c = loadConfig()
        val hint = when {
            c.token.length >= 4 -> "•••" + c.token.takeLast(4)
            c.token.isNotEmpty() -> "•••"
            else -> ""
        }
        return JSONObject()
            .put("enabled", c.enabled)
            .put("hasToken", c.token.isNotBlank())
            .put("tokenHint", hint)
            .put("applicationId", c.applicationId)
            .put("appName", c.appName)
            .put("status", c.status)
            .put("activityType", c.activityType)
            .put("leadWithSong", c.leadWithSong)
            .put("showQuality", c.showQuality)
            .put("deepLinkEnabled", c.deepLinkEnabled)
            .put("baseUrl", c.baseUrl)
            .put("btn1Enabled", c.btn1Enabled)
            .put("btn1Label", c.btn1Label)
            .put("btn1Url", c.btn1Url)
            .put("btn2Enabled", c.btn2Enabled)
            .put("btn2Label", c.btn2Label)
            .put("btn2Url", c.btn2Url)
            .put("runtime", JSONObject(getStatusJson(context)))
            .toString()
    }

    fun saveConfigJson(context: Context, jsonStr: String): String {
        init(context)
        val old = loadConfig()
        val j = JSONObject(jsonStr)
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val newToken = when {
            j.optBoolean("clearToken", false) -> ""
            j.has("token") && j.optString("token").trim().isNotEmpty() -> j.optString("token").trim()
            else -> old.token
        }
        val rawStatus = j.optString("status", old.status).trim().lowercase(Locale.US)
        val status = if (rawStatus in setOf("online", "idle", "dnd", "invisible")) rawStatus else old.status
        val rawType = j.optInt("activityType", old.activityType)
        val actType = if (rawType in setOf(0, 2, 3, 5)) rawType else old.activityType
        val newBase = cleanHttpUrl(j.optString("baseUrl", old.baseUrl)).trimEnd('/').ifBlank { DEFAULT_BASE_URL }
        val newAppId = j.optString("applicationId", old.applicationId).trim()
        val newEnabled = j.optBoolean("enabled", old.enabled)

        p.edit()
            .putBoolean("enabled", newEnabled)
            .putString("token", newToken)
            .putString("applicationId", newAppId)
            .putString("appName", j.optString("appName", old.appName).trim().ifBlank { DEFAULT_APP_NAME }.take(64))
            .putString("status", status)
            .putInt("activityType", actType)
            .putBoolean("leadWithSong", j.optBoolean("leadWithSong", old.leadWithSong))
            .putBoolean("showQuality", j.optBoolean("showQuality", old.showQuality))
            .putBoolean("deepLinkEnabled", j.optBoolean("deepLinkEnabled", old.deepLinkEnabled))
            .putString("baseUrl", newBase)
            .putBoolean("btn1Enabled", j.optBoolean("btn1Enabled", old.btn1Enabled))
            .putString("btn1Label", j.optString("btn1Label", old.btn1Label).trim().take(32))
            .putString("btn1Url", j.optString("btn1Url", old.btn1Url).trim())
            .putBoolean("btn2Enabled", j.optBoolean("btn2Enabled", old.btn2Enabled))
            .putString("btn2Label", j.optString("btn2Label", old.btn2Label).trim().take(32))
            .putString("btn2Url", j.optString("btn2Url", old.btn2Url).trim())
            .apply()

        val tokenChanged = newToken != old.token
        val credChanged = tokenChanged || newAppId != old.applicationId
        if (credChanged) {
            synchronized(cacheLock) {
                coverCache.clear()
                coverFailAt.clear()
            }
            stoppedByFatalClose = false
            lastError = ""
            lastCloseCode = 0
        }

        if (!newEnabled || newToken.isBlank()) {
            disconnect(disableInConfig = false, reason = if (newToken.isBlank()) "token kosong" else "nonaktif")
        } else if (tokenChanged || connState != "connected") {
            stoppedByFatalClose = false
            reconnectNow()
        } else {
            schedulePresenceUpdate(250L)
        }
        return getConfigJson(context)
    }

    fun getStatusJson(context: Context): String {
        if (appCtx == null) appCtx = context.applicationContext
        val snap = synchronized(stateLock) { snapshot }
        return JSONObject()
            .put("state", connState)
            .put("ready", ready.get())
            .put("user", connectedUser)
            .put("lastError", lastError)
            .put("lastCloseCode", lastCloseCode)
            .put("lastCoverStatus", lastCoverStatus)
            .put("lastSentSummary", lastSentSummary)
            .put("lastSentAtMs", lastSentAtMs)
            .put("trackTitle", snap.title)
            .put("trackId", snap.trackId)
            .put("isPlaying", snap.isPlaying)
            .put("qualityPreview", formatQualityText(snap))
            .toString()
    }

    fun reconnectNow() {
        val ctx = appCtx ?: return
        val cfg = loadConfig()
        if (!cfg.enabled || cfg.token.isBlank()) {
            lastError = if (cfg.token.isBlank()) "Token Discord belum diisi" else "RPC nonaktif"
            return
        }
        stoppedByFatalClose = false
        reconnectAttempt = 0
        disconnectSocketOnly(sendClear = false, newState = "connecting")
        startConnect(ctx)
    }

    fun disconnect(disableInConfig: Boolean, reason: String = "manual") {
        val ctx = appCtx
        if (disableInConfig && ctx != null) {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean("enabled", false).apply()
        }
        reconnectFuture?.cancel(false)
        presenceFuture?.cancel(false)
        disconnectSocketOnly(sendClear = true, newState = "disconnected")
        connectedUser = ""
        log("disconnect ($reason)")
    }

    fun onServiceDestroyed() {
        reconnectFuture?.cancel(false)
        presenceFuture?.cancel(false)
        disconnectSocketOnly(sendClear = true, newState = "disconnected")
    }

    fun updateTrackStart(
        context: Context,
        trackId: String,
        title: String,
        artist: String,
        album: String,
        coverUrl: String,
        positionMs: Long,
        durationMs: Long,
        sampleRate: Int,
        encoding: Int
    ) {
        init(context)
        val extra = synchronized(stateLock) {
            val em = lastExtraMeta?.takeIf { trackId.isNotEmpty() && it.trackId == trackId }
            val next = TrackSnapshot(
                trackId = trackId,
                title = title.ifBlank { em?.title.orEmpty() },
                artist = artist.ifBlank { em?.artist.orEmpty() },
                album = album.ifBlank { em?.album.orEmpty() },
                coverUrl = unwrapCoverUrl(em?.coverUrl.orEmpty()).ifBlank { unwrapCoverUrl(coverUrl) },
                qualityLabel = em?.qualityLabel.orEmpty(),
                isPlaying = false,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = if (durationMs > 0L) durationMs else (em?.durationMs ?: 0L),
                sampleRate = sampleRate,
                encoding = encoding
            )
            snapshot = next
            next
        }
        if (loadConfig().enabled) {
            ensureConnected()
            if (extra.isPlaying) schedulePresenceUpdate(1500L)
        }
    }

    fun updatePlayState(
        context: Context,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        sampleRate: Int,
        encoding: Int
    ) {
        init(context)
        synchronized(stateLock) {
            snapshot = snapshot.copy(
                isPlaying = isPlaying,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = if (durationMs > 0L) durationMs else snapshot.durationMs,
                sampleRate = if (sampleRate > 0) sampleRate else snapshot.sampleRate,
                encoding = if (encoding > 0) encoding else snapshot.encoding
            )
        }
        if (!loadConfig().enabled) return
        ensureConnected()
        schedulePresenceUpdate(if (isPlaying) 1200L else 500L)
    }

    fun onSeekOrPositionJump(context: Context, positionMs: Long, durationMs: Long, isPlaying: Boolean) {
        init(context)
        synchronized(stateLock) {
            snapshot = snapshot.copy(
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = if (durationMs > 0L) durationMs else snapshot.durationMs,
                isPlaying = isPlaying
            )
        }
        if (!loadConfig().enabled || !isPlaying) return
        schedulePresenceUpdate(1500L)
    }

    fun enrichTrackMeta(
        context: Context,
        trackId: String,
        title: String,
        artist: String,
        album: String,
        coverUrl: String,
        qualityLabel: String,
        durationMs: Long
    ) {
        init(context)
        var changed = false
        synchronized(stateLock) {
            val em = ExtraMeta(
                trackId = trackId.trim(),
                title = title.trim(),
                artist = artist.trim(),
                album = album.trim(),
                coverUrl = unwrapCoverUrl(coverUrl),
                qualityLabel = qualityLabel.trim(),
                durationMs = durationMs.coerceAtLeast(0L)
            )
            lastExtraMeta = em
            if (snapshot.trackId.isNotEmpty() && (em.trackId.isEmpty() || snapshot.trackId == em.trackId)) {
                snapshot = snapshot.copy(
                    title = em.title.ifBlank { snapshot.title },
                    artist = em.artist.ifBlank { snapshot.artist },
                    album = em.album.ifBlank { snapshot.album },
                    coverUrl = em.coverUrl.ifBlank { snapshot.coverUrl },
                    qualityLabel = em.qualityLabel.ifBlank { snapshot.qualityLabel },
                    durationMs = if (snapshot.durationMs <= 0L && em.durationMs > 0L) em.durationMs else snapshot.durationMs
                )
                changed = true
            }
        }
        if (changed && loadConfig().enabled && snapshot.isPlaying) {
            schedulePresenceUpdate(1000L)
        }
    }

    fun clearPlayback(context: Context) {
        init(context)
        synchronized(stateLock) {
            snapshot = TrackSnapshot()
        }
        if (ready.get()) {
            schedulePresenceUpdate(300L)
        }
    }

    private fun ensureConnected() {
        val ctx = appCtx ?: return
        val cfg = loadConfig()
        if (!cfg.enabled || cfg.token.isBlank() || stoppedByFatalClose) return
        if (connState == "disconnected") {
            startConnect(ctx)
        }
    }

    private fun startConnect(ctx: Context) {
        val gen = connGen.incrementAndGet()
        connState = "connecting"
        ready.set(false)
        waitingAck.set(false)
        lastSeq = null
        lastError = ""
        log("connect start gen=$gen")

        Thread({
            var sock: SSLSocket? = null
            try {
                val raw = java.net.Socket()
                raw.connect(InetSocketAddress(GATEWAY_HOST, GATEWAY_PORT), 15_000)
                val sf = SSLSocketFactory.getDefault() as SSLSocketFactory
                sock = sf.createSocket(raw, GATEWAY_HOST, GATEWAY_PORT, true) as SSLSocket
                sock.soTimeout = 120_000
                sock.startHandshake()

                val inp = BufferedInputStream(sock.inputStream, 8192)
                val out = sock.outputStream
                performWsHandshake(inp, out)

                if (gen != connGen.get()) {
                    try { sock.close() } catch (_: Exception) {}
                    return@Thread
                }
                synchronized(writeLock) {
                    activeSocket = sock
                    activeOut = out
                    activeGen = gen
                }
                log("WS connected gen=$gen")
                readWsLoop(gen, inp)
            } catch (e: Exception) {
                if (gen == connGen.get()) {
                    val msg = e.message ?: e.javaClass.simpleName
                    lastError = msg
                    log("WS err gen=$gen: $msg")
                    scheduleReconnect(gen, 0L)
                }
            } finally {
                try { sock?.close() } catch (_: Exception) {}
                hbFuture?.cancel(false)
                synchronized(writeLock) {
                    if (activeGen == gen) {
                        activeSocket = null
                        activeOut = null
                        activeGen = 0
                    }
                }
                if (gen == connGen.get()) {
                    ready.set(false)
                    if (!stoppedByFatalClose && connState != "disconnected") {
                        connState = "error"
                    }
                }
                // Keep lint happy on unused parameter
                if (ctx.packageName.isEmpty()) Unit
            }
        }, "drpc-reader-$gen").apply {
            isDaemon = true
            start()
        }
    }

    private fun performWsHandshake(inp: BufferedInputStream, out: OutputStream) {
        val keyBytes = ByteArray(16)
        rng.nextBytes(keyBytes)
        val wsKey = Base64.encodeToString(keyBytes, Base64.NO_WRAP)
        val req = buildString {
            append("GET ").append(GATEWAY_PATH).append(" HTTP/1.1\r\n")
            append("Host: ").append(GATEWAY_HOST).append("\r\n")
            append("Upgrade: websocket\r\n")
            append("Connection: Upgrade\r\n")
            append("Sec-WebSocket-Key: ").append(wsKey).append("\r\n")
            append("Sec-WebSocket-Version: 13\r\n")
            append("User-Agent: Discord-Android/tido\r\n")
            append("\r\n")
        }
        out.write(req.toByteArray(Charsets.UTF_8))
        out.flush()

        val statusLine = readHttpHeaderLine(inp)
        if (!statusLine.contains(" 101 ")) {
            throw IllegalStateException("Handshake ditolak: $statusLine")
        }
        var acceptVal = ""
        while (true) {
            val line = readHttpHeaderLine(inp)
            if (line.isEmpty()) break
            if (line.startsWith("Sec-WebSocket-Accept:", ignoreCase = true)) {
                acceptVal = line.substringAfter(':').trim()
            }
        }
        val sha = MessageDigest.getInstance("SHA-1")
            .digest((wsKey + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").toByteArray(Charsets.UTF_8))
        val expected = Base64.encodeToString(sha, Base64.NO_WRAP)
        if (acceptVal.isNotEmpty() && acceptVal != expected) {
            throw IllegalStateException("Sec-WebSocket-Accept tidak cocok")
        }
    }

    private fun readHttpHeaderLine(inp: BufferedInputStream): String {
        val buf = ByteArrayOutputStream(128)
        while (true) {
            val b = inp.read()
            if (b == -1) throw EOFException("EOF saat handshake WebSocket")
            if (b == '\n'.code) {
                val bytes = buf.toByteArray()
                val len = if (bytes.isNotEmpty() && bytes[bytes.size - 1] == '\r'.code.toByte()) bytes.size - 1 else bytes.size
                return String(bytes, 0, len, Charsets.UTF_8)
            }
            buf.write(b)
            if (buf.size() > 8192) throw IllegalStateException("Header WebSocket terlalu panjang")
        }
    }

    private fun readExact(inp: BufferedInputStream, len: Int): ByteArray {
        val out = ByteArray(len)
        var off = 0
        while (off < len) {
            val n = inp.read(out, off, len - off)
            if (n == -1) throw EOFException("Stream WebSocket terputus")
            off += n
        }
        return out
    }

    private fun readWsLoop(gen: Int, inp: BufferedInputStream) {
        val fragBuf = ByteArrayOutputStream()
        var fragOpcode = -1
        while (gen == connGen.get()) {
            val hdr = readExact(inp, 2)
            val b0 = hdr[0].toInt() and 0xFF
            val b1 = hdr[1].toInt() and 0xFF
            val fin = (b0 and 0x80) != 0
            val opcode = b0 and 0x0F
            val masked = (b1 and 0x80) != 0
            var len = b1 and 0x7F
            len = when (len) {
                126 -> {
                    val lb = readExact(inp, 2)
                    ((lb[0].toInt() and 0xFF) shl 8) or (lb[1].toInt() and 0xFF)
                }
                127 -> {
                    val lb = readExact(inp, 8)
                    var v = 0L
                    for (i in 0 until 8) v = (v shl 8) or (lb[i].toLong() and 0xFFL)
                    if (v < 0L || v > 16L * 1024L * 1024L) {
                        throw IllegalStateException("Frame WebSocket terlalu besar: $v")
                    }
                    v.toInt()
                }
                else -> len
            }
            val maskKey = if (masked) readExact(inp, 4) else null
            val payload = if (len > 0) readExact(inp, len) else ByteArray(0)
            if (maskKey != null) {
                for (i in payload.indices) {
                    payload[i] = (payload[i].toInt() xor maskKey[i and 3].toInt()).toByte()
                }
            }

            when (opcode) {
                0x01 -> {
                    if (fin) {
                        handleGatewayMessage(gen, String(payload, Charsets.UTF_8))
                    } else {
                        fragBuf.reset()
                        fragBuf.write(payload)
                        fragOpcode = 0x01
                    }
                }
                0x00 -> {
                    if (fragOpcode == 0x01) {
                        fragBuf.write(payload)
                        if (fin) {
                            val txt = String(fragBuf.toByteArray(), Charsets.UTF_8)
                            fragBuf.reset()
                            fragOpcode = -1
                            handleGatewayMessage(gen, txt)
                        }
                    }
                }
                0x08 -> {
                    val closeCode = if (payload.size >= 2) {
                        ((payload[0].toInt() and 0xFF) shl 8) or (payload[1].toInt() and 0xFF)
                    } else 0
                    val reason = if (payload.size > 2) String(payload, 2, payload.size - 2, Charsets.UTF_8) else ""
                    lastCloseCode = closeCode
                    log("WS close code=$closeCode reason=$reason gen=$gen")
                    handleCloseCode(gen, closeCode, reason)
                    return
                }
                0x09 -> {
                    sendWsFrame(gen, 0x0A, payload)
                }
                0x0A -> Unit
            }
        }
    }

    private fun handleCloseCode(gen: Int, code: Int, reason: String) {
        if (gen != connGen.get()) return
        ready.set(false)
        hbFuture?.cancel(false)
        if (code in setOf(4004, 4010, 4011, 4012, 4013, 4014)) {
            stoppedByFatalClose = true
            connState = "error"
            lastError = when (code) {
                4004 -> "Token tidak valid / kedaluwarsa (4004)"
                else -> "Koneksi ditolak Discord ($code) ${reason.take(60)}"
            }
            log("fatal close $code — stop auto-reconnect")
        } else {
            lastError = if (code > 0) "Terputus ($code) ${reason.take(60)}" else "Terputus"
            scheduleReconnect(gen, 0L)
        }
    }

    private fun handleGatewayMessage(gen: Int, text: String) {
        if (gen != connGen.get()) return
        val root = try { JSONObject(text) } catch (_: Exception) { return }
        if (!root.isNull("s")) lastSeq = root.optInt("s")
        when (root.optInt("op", -1)) {
            10 -> {
                val hbMs = root.optJSONObject("d")?.optLong("heartbeat_interval", 41_250L) ?: 41_250L
                log("hello hb=${hbMs}ms gen=$gen")
                startHeartbeat(gen, hbMs)
                sendIdentify(gen)
            }
            11 -> waitingAck.set(false)
            1 -> sendHeartbeatNow(gen)
            7 -> {
                log("op=7 reconnect diminta")
                scheduleReconnect(gen, 1500L)
                closeSocketQuietly(gen)
            }
            9 -> {
                log("op=9 invalid session")
                ready.set(false)
                scheduleReconnect(gen, 3500L)
                closeSocketQuietly(gen)
            }
            0 -> {
                if (root.optString("t") == "READY") {
                    val user = root.optJSONObject("d")?.optJSONObject("user")
                    connectedUser = user?.optString("global_name").orEmpty()
                        .ifBlank { user?.optString("username").orEmpty() }
                    ready.set(true)
                    connState = "connected"
                    lastError = ""
                    lastCloseCode = 0
                    reconnectAttempt = 0
                    log("READY user=$connectedUser gen=$gen")
                    schedulePresenceUpdate(250L)
                }
            }
        }
    }

    private fun startHeartbeat(gen: Int, intervalMs: Long) {
        hbFuture?.cancel(false)
        waitingAck.set(false)
        val safeInt = intervalMs.coerceAtLeast(5000L)
        val initial = (safeInt * (0.15 + Math.random() * 0.35)).toLong().coerceIn(600L, safeInt)
        hbFuture = hbScheduler.scheduleAtFixedRate({
            if (gen != connGen.get()) return@scheduleAtFixedRate
            if (waitingAck.get()) {
                log("heartbeat ACK timeout gen=$gen — reconnect")
                scheduleReconnect(gen, 2000L)
                closeSocketQuietly(gen)
                return@scheduleAtFixedRate
            }
            sendHeartbeatNow(gen)
        }, initial, safeInt, TimeUnit.MILLISECONDS)
    }

    private fun sendHeartbeatNow(gen: Int) {
        if (gen != connGen.get()) return
        waitingAck.set(true)
        val obj = JSONObject().put("op", 1).put("d", lastSeq ?: JSONObject.NULL)
        sendWsText(gen, obj.toString())
    }

    private fun sendIdentify(gen: Int) {
        val cfg = loadConfig()
        if (cfg.token.isBlank()) {
            log("identify batal: token kosong")
            return
        }
        val props = JSONObject()
            .put("os", "Android")
            .put("browser", "Discord Android")
            .put("device", "tido-android")
        val pres = JSONObject()
            .put("status", cfg.status)
            .put("since", 0)
            .put("activities", JSONArray())
            .put("afk", false)
        val d = JSONObject()
            .put("token", cfg.token)
            .put("properties", props)
            .put("presence", pres)
            .put("compress", false)
        sendWsText(gen, JSONObject().put("op", 2).put("d", d).toString())
        log("IDENTIFY dikirim status=${cfg.status} gen=$gen")
    }

    private fun schedulePresenceUpdate(delayMs: Long) {
        presenceFuture?.cancel(false)
        presenceFuture = worker.schedule({
            sendPresenceNow()
        }, delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
    }

    private fun sendPresenceNow() {
        val gen = connGen.get()
        if (!ready.get()) return
        val cfg = loadConfig()
        if (!cfg.enabled) return

        val nowElapsed = SystemClock.elapsedRealtime()
        val waitMs = synchronized(rateLock) {
            while (sendTimestamps.isNotEmpty() && nowElapsed - sendTimestamps.first >= RATE_WINDOW_MS) {
                sendTimestamps.removeFirst()
            }
            if (sendTimestamps.size >= RATE_MAX_SENDS) {
                (RATE_WINDOW_MS + 500L - (nowElapsed - sendTimestamps.first)).coerceAtLeast(500L)
            } else {
                sendTimestamps.addLast(nowElapsed)
                0L
            }
        }
        if (waitMs > 0L) {
            log("rate-limit buffer delay=${waitMs}ms")
            schedulePresenceUpdate(waitMs)
            return
        }

        val snap = synchronized(stateLock) { snapshot }
        val activities = JSONArray()
        val summary: String
        if (snap.isPlaying && (snap.title.isNotBlank() || snap.trackId.isNotBlank())) {
            val act = buildActivityJson(cfg, snap)
            activities.put(act)
            summary = "PLAY: ${snap.title.ifBlank { snap.trackId }} (${clockNow()})"
        } else {
            summary = "CLEAR (${clockNow()})"
        }
        val payload = JSONObject()
            .put("op", 3)
            .put("d", JSONObject()
                .put("since", JSONObject.NULL)
                .put("activities", activities)
                .put("status", cfg.status)
                .put("afk", false))
        if (sendWsText(gen, payload.toString())) {
            lastSentSummary = summary
            lastSentAtMs = System.currentTimeMillis()
            log("presence -> $summary")
        }
    }

    private fun buildActivityJson(cfg: Config, snap: TrackSnapshot): JSONObject {
        val baseUrl = cleanHttpUrl(cfg.baseUrl).trimEnd('/').ifBlank { DEFAULT_BASE_URL }
        val trackUrl = buildTrackUrl(cfg, snap.trackId)
        val song = snap.title.ifBlank { "Track ${snap.trackId}" }
        val artist = snap.artist

        val act = JSONObject()
            .put("name", cfg.appName.ifBlank { DEFAULT_APP_NAME })
            .put("type", cfg.activityType)

        if (cfg.applicationId.isNotBlank() && cfg.applicationId.all { it.isDigit() }) {
            act.put("application_id", cfg.applicationId)
        }

        val detailsRaw = if (cfg.leadWithSong) song else artist.ifBlank { song }
        val stateRaw = if (cfg.leadWithSong) artist else song
        val detailsTxt = fitDiscordText(detailsRaw)
        val stateTxt = fitDiscordText(stateRaw)
        if (detailsTxt.isNotEmpty()) {
            act.put("details", detailsTxt)
            if (cfg.deepLinkEnabled) {
                act.put("details_url", if (cfg.leadWithSong) trackUrl else baseUrl)
            }
        }
        if (stateTxt.isNotEmpty()) {
            act.put("state", stateTxt)
            if (cfg.deepLinkEnabled) {
                act.put("state_url", if (cfg.leadWithSong) baseUrl else trackUrl)
            }
        }

        if (snap.isPlaying) {
            val now = System.currentTimeMillis()
            val start = (now - snap.positionMs.coerceAtLeast(0L)).coerceAtLeast(0L)
            val ts = JSONObject().put("start", start)
            if (snap.durationMs > snap.positionMs + 1000L) {
                ts.put("end", start + snap.durationMs)
            }
            act.put("timestamps", ts)
        }

        val assets = JSONObject()
        val largeImg = resolveExternalAsset(cfg, snap.coverUrl)
        if (largeImg.isNotEmpty()) assets.put("large_image", largeImg)
        val largeTxtRaw = when {
            cfg.showQuality && formatQualityText(snap).isNotBlank() -> formatQualityText(snap)
            snap.album.isNotBlank() -> snap.album
            else -> ""
        }
        val largeTxt = fitDiscordText(largeTxtRaw)
        if (largeTxt.isNotEmpty()) assets.put("large_text", largeTxt)
        if (cfg.deepLinkEnabled) assets.put("large_url", trackUrl)
        if (assets.length() > 0) act.put("assets", assets)

        if (cfg.applicationId.isNotBlank() && cfg.applicationId.all { it.isDigit() }) {
            val btnLabels = JSONArray()
            val btnUrls = JSONArray()
            fun tryAddBtn(enabled: Boolean, labelTpl: String, urlTpl: String) {
                if (!enabled || btnLabels.length() >= 2) return
                val lbl = expandLabelTemplate(labelTpl, song, artist)
                val url = expandUrlTemplate(urlTpl, baseUrl, trackUrl)
                if (lbl.isNotEmpty() && url.isNotEmpty()) {
                    btnLabels.put(lbl)
                    btnUrls.put(url)
                }
            }
            tryAddBtn(cfg.btn1Enabled, cfg.btn1Label, cfg.btn1Url)
            tryAddBtn(cfg.btn2Enabled, cfg.btn2Label, cfg.btn2Url)
            if (btnLabels.length() > 0) {
                act.put("buttons", btnLabels)
                act.put("metadata", JSONObject().put("button_urls", btnUrls))
            }
        }
        return act
    }

    private fun resolveExternalAsset(cfg: Config, coverUrl: String): String {
        val raw = unwrapCoverUrl(coverUrl)
        if (raw.startsWith("mp:")) {
            lastCoverStatus = "ok (mp)"
            return raw
        }
        val url = cleanHttpUrl(raw)
        if (url.isEmpty()) {
            val note = if (coverUrl.contains("/static/")) "ikon fallback" else "cover kosong"
            lastCoverStatus = "skip: $note"
            return ""
        }
        val host = try { URL(url).host.orEmpty() } catch (_: Exception) { "" }
        val appId = cfg.applicationId.trim()
        if (appId.isEmpty() || !appId.all { it.isDigit() }) {
            lastCoverStatus = "skip: App ID kosong/bukan angka"
            return ""
        }
        synchronized(cacheLock) {
            coverCache[url]?.let {
                lastCoverStatus = "ok (cache)"
                return it
            }
            val failTs = coverFailAt[url]
            if (failTs != null && SystemClock.elapsedRealtime() - failTs < COVER_FAIL_COOLDOWN_MS) {
                return ""
            }
        }

        var conn: HttpURLConnection? = null
        return try {
            val baseUrl = cleanHttpUrl(cfg.baseUrl).trimEnd('/').ifBlank { DEFAULT_BASE_URL }
            val enc = java.net.URLEncoder.encode(url, "UTF-8")
            val endpoint = URL("$baseUrl/api/web/drpc_asset?url=$enc")
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 10000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val resp = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val obj = JSONObject(resp)
                val ext = obj.optString("external_asset_path").orEmpty()
                if (ext.isNotBlank()) {
                    val mp = if (ext.startsWith("mp:")) ext else "mp:$ext"
                    synchronized(cacheLock) {
                        coverCache[url] = mp
                        coverFailAt.remove(url)
                    }
                    lastCoverStatus = "ok (proxy)"
                    log("ext-assets HTTP $code ok")
                    mp
                } else {
                    synchronized(cacheLock) { coverFailAt[url] = SystemClock.elapsedRealtime() }
                    lastCoverStatus = "HTTP $code kosong ($host)"
                    log("ext-assets HTTP $code empty path url=$url")
                    ""
                }
            } else {
                val err = try { conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty() } catch (_: Exception) { "" }
                synchronized(cacheLock) { coverFailAt[url] = SystemClock.elapsedRealtime() }
                val shortErr = err.replace(Regex("\\s+"), " ").trim().take(90)
                lastCoverStatus = "HTTP $code ($host) $shortErr".trim()
                log("ext-assets HTTP $code url=$url ${err.take(120)}")
                ""
            }
        } catch (e: Exception) {
            synchronized(cacheLock) { coverFailAt[url] = SystemClock.elapsedRealtime() }
            val msg = e.message ?: e.javaClass.simpleName
            lastCoverStatus = "err: ${msg.take(40)}"
            log("ext-assets err: $msg")
            ""
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun formatQualityText(snap: TrackSnapshot): String {
        val lbl = snap.qualityLabel.replace("•", "·").trim()
        if (lbl.isNotEmpty()) {
            val lowerLbl = lbl.lowercase(Locale.US)
            if (lowerLbl.contains("-bit") || lowerLbl.contains("kbps") || lowerLbl.contains("khz")) {
                return lbl
            }
        }
        val parts = ArrayList<String>(3)
        if (lbl.isNotEmpty()) parts.add(lbl)
        val lowerLbl = lbl.lowercase(Locale.US)
        val encTxt = when (snap.encoding) {
            2 -> "16-bit"
            21 -> "24-bit"
            22 -> "32-bit"
            else -> ""
        }
        if (encTxt.isNotEmpty() && !lowerLbl.contains("-bit")) parts.add(encTxt)
        if (snap.sampleRate > 0 && !lowerLbl.contains("khz")) {
            val srTxt = if (snap.sampleRate % 1000 == 0) {
                "${snap.sampleRate / 1000} kHz"
            } else {
                String.format(Locale.US, "%.1f kHz", snap.sampleRate / 1000.0)
            }
            parts.add(srTxt)
        }
        return parts.joinToString(" · ")
    }

    private fun buildTrackUrl(cfg: Config, trackId: String): String {
        val base = cleanHttpUrl(cfg.baseUrl).trimEnd('/').ifBlank { DEFAULT_BASE_URL }
        if (!cfg.deepLinkEnabled || trackId.isBlank()) return base
        val enc = try { URLEncoder.encode(trackId, "UTF-8") } catch (_: Exception) { trackId }
        return "$base/?track=$enc"
    }

    private fun expandUrlTemplate(tpl: String, baseUrl: String, trackUrl: String): String {
        return cleanHttpUrl(tpl.trim().replace("{track_url}", trackUrl).replace("{base_url}", baseUrl))
    }

    private fun expandLabelTemplate(tpl: String, song: String, artist: String): String {
        return tpl.trim().replace("{song_name}", song).replace("{artist}", artist).trim().take(32)
    }

    private fun fitDiscordText(raw: String, maxLen: Int = 128): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        val clipped = if (s.length > maxLen) s.take(maxLen - 1) + "…" else s
        return if (clipped.length < 2) "$clipped " else clipped
    }

    private fun cleanHttpUrl(raw: String): String {
        val u = raw.trim()
        return if (u.startsWith("https://") || u.startsWith("http://")) u else ""
    }

    private fun unwrapCoverUrl(raw: String): String {
        val u = raw.trim()
        if (u.isEmpty()) return ""
        if (u.startsWith("mp:")) return u
        return try {
            val parsed = android.net.Uri.parse(u)
            val path = parsed.path.orEmpty()
            if (path == "/api/web/cover") {
                val inner = parsed.getQueryParameter("url").orEmpty().trim()
                return cleanHttpUrl(inner)
            }
            if (path.endsWith("/static/ikon.png") ||
                path.endsWith("/static/icon-192.png") ||
                path.endsWith("/static/icon-512.png")
            ) {
                return ""
            }
            cleanHttpUrl(u)
        } catch (_: Exception) {
            cleanHttpUrl(u)
        }
    }

    private fun scheduleReconnect(fromGen: Int, customDelayMs: Long) {
        val ctx = appCtx ?: return
        if (fromGen != connGen.get() || stoppedByFatalClose) return
        val cfg = loadConfig()
        if (!cfg.enabled || cfg.token.isBlank()) return
        val delayMs = if (customDelayMs > 0L) {
            customDelayMs
        } else {
            val exp = (1L shl reconnectAttempt.coerceAtMost(4)) * 3000L
            reconnectAttempt++
            exp.coerceAtMost(60_000L)
        }
        connState = "connecting"
        reconnectFuture?.cancel(false)
        log("reconnect dijadwalkan ${delayMs}ms")
        reconnectFuture = worker.schedule({
            if (fromGen == connGen.get() && loadConfig().enabled && !stoppedByFatalClose) {
                startConnect(ctx)
            }
        }, delayMs, TimeUnit.MILLISECONDS)
    }

    private fun disconnectSocketOnly(sendClear: Boolean, newState: String) {
        val oldGen = connGen.get()
        if (sendClear && ready.get()) {
            val clearPayload = JSONObject()
                .put("op", 3)
                .put("d", JSONObject()
                    .put("since", JSONObject.NULL)
                    .put("activities", JSONArray())
                    .put("status", loadConfig().status)
                    .put("afk", false))
                .toString()
            worker.execute {
                sendWsText(oldGen, clearPayload)
            }
        }
        connGen.incrementAndGet()
        hbFuture?.cancel(false)
        ready.set(false)
        connState = newState
        closeSocketQuietly(oldGen)
    }

    private fun closeSocketQuietly(gen: Int) {
        val s: SSLSocket?
        synchronized(writeLock) {
            if (activeGen != gen && gen != 0) return
            s = activeSocket
            activeSocket = null
            activeOut = null
            activeGen = 0
        }
        try { s?.close() } catch (_: Exception) {}
    }

    private fun sendWsText(gen: Int, text: String): Boolean {
        return sendWsFrame(gen, 0x01, text.toByteArray(Charsets.UTF_8))
    }

    private fun sendWsFrame(gen: Int, opcode: Int, payload: ByteArray): Boolean {
        return try {
            synchronized(writeLock) {
                if (activeGen != gen) return false
                val out = activeOut ?: return false
                val len = payload.size
                val hdrLen = when {
                    len <= 125 -> 2
                    len <= 65_535 -> 4
                    else -> 10
                }
                val frame = ByteArray(hdrLen + 4 + len)
                frame[0] = (0x80 or (opcode and 0x0F)).toByte()
                var idx = 1
                when {
                    len <= 125 -> frame[idx++] = (0x80 or len).toByte()
                    len <= 65_535 -> {
                        frame[idx++] = (0x80 or 126).toByte()
                        frame[idx++] = ((len ushr 8) and 0xFF).toByte()
                        frame[idx++] = (len and 0xFF).toByte()
                    }
                    else -> {
                        frame[idx++] = (0x80 or 127).toByte()
                        val lv = len.toLong()
                        for (s in 56 downTo 0 step 8) frame[idx++] = ((lv ushr s) and 0xFFL).toByte()
                    }
                }
                val mask = ByteArray(4)
                rng.nextBytes(mask)
                System.arraycopy(mask, 0, frame, idx, 4)
                idx += 4
                for (i in 0 until len) {
                    frame[idx + i] = (payload[i].toInt() xor mask[i and 3].toInt()).toByte()
                }
                out.write(frame)
                out.flush()
            }
            true
        } catch (e: Exception) {
            log("WS write err gen=$gen: ${e.message ?: e.javaClass.simpleName}")
            false
        }
    }

    private fun clockNow(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    }

    private fun log(msg: String) {
        val ctx = appCtx ?: return
        try {
            DebugLog.i(ctx, "DRPC", msg)
        } catch (_: Exception) {}
    }
}
