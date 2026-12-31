package id.thuhri.tido.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import id.thuhri.tido.AudioPathHelper
import id.thuhri.tido.PeqBand
import id.thuhri.tido.PeqConfig
import id.thuhri.tido.ui.components.TidoIcons
import id.thuhri.tido.ui.theme.TidoColors
import id.thuhri.tido.util.AmbientBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object PeqIcons {
    val Equalizer: ImageVector by lazy {
        ImageVector.Builder(
            name = "TidoEqualizer",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6f, 4f); lineTo(6f, 8f)
                moveTo(6f, 12f); lineTo(6f, 20f)
                moveTo(12f, 4f); lineTo(12f, 14f)
                moveTo(12f, 18f); lineTo(12f, 20f)
                moveTo(18f, 4f); lineTo(18f, 6f)
                moveTo(18f, 10f); lineTo(18f, 20f)
            }
            path(
                fill = SolidColor(Color.White)
            ) {
                moveTo(4f, 10f); arcToRelative(2f, 2f, 0f, true, true, 4f, 0f); arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                moveTo(10f, 16f); arcToRelative(2f, 2f, 0f, true, true, 4f, 0f); arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                moveTo(16f, 8f); arcToRelative(2f, 2f, 0f, true, true, 4f, 0f); arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
            }
        }.build()
    }
}

fun eqAccentColor(ambient: AmbientBackdrop?): Color {
    if (ambient == null) return Color(0xFF60A5FA)
    val r = ambient.accentR.coerceIn(0, 255)
    val g = ambient.accentG.coerceIn(0, 255)
    val b = ambient.accentB.coerceIn(0, 255)
    val lum = 0.299 * r + 0.587 * g + 0.114 * b
    val boost = if (lum < 120.0) 120.0 / lum.coerceAtLeast(1.0) else 1.0
    val nr = (r * boost * 0.80 + 255.0 * 0.20).toInt().coerceIn(95, 255)
    val ng = (g * boost * 0.80 + 255.0 * 0.20).toInt().coerceIn(95, 255)
    val nb = (b * boost * 0.80 + 255.0 * 0.20).toInt().coerceIn(95, 255)
    return Color(nr, ng, nb)
}

private data class AudioPathSnap(
    val sampleRate: Int = 0,
    val channels: Int = 0,
    val encoding: String = "-",
    val mixerStatus: String = "Standar",
    val usbConnected: Boolean = false,
    val usbName: String = "",
    val outputType: String = "Tidak diketahui",
    val outputName: String = "",
    val outputRatesText: String = "",
    val outputEncsText: String = "",
    val nativeSampleRate: Int = 0,
    val bitPerfectFormats: List<String> = emptyList(),
    val deviceKey: String = "unknown",
    val deviceLabel: String = "Tidak diketahui",
    val autoSwitch: Boolean = false,
    val boundPreset: String = "",
    val aaudioSupported: Boolean = false,
    val aaudioActive: Boolean = false,
    val aaudioStatus: String = "",
    val aaudioSampleRate: Int = 0,
    val aaudioFormat: String = "",
    val aaudioMode: String = "",
    val aaudioXruns: Int = 0,
    val aaudioDesiredMode: Int = 0,
    val sdkInt: Int = android.os.Build.VERSION.SDK_INT
)

private fun parseAudioPathSnap(ctx: Context): AudioPathSnap {
    return try {
        val o = JSONObject(AudioPathHelper.getAudioPathInfo(ctx))
        val ratesArr = o.optJSONArray("outputSampleRates")
        val rates = ArrayList<Int>()
        if (ratesArr != null) {
            for (i in 0 until ratesArr.length()) {
                val v = ratesArr.optInt(i, 0)
                if (v > 0) rates.add(v)
            }
        }
        val ratesTxt = when {
            rates.isEmpty() -> ""
            rates.size == 1 -> "${rates.first() / 1000} kHz"
            else -> "${rates.first() / 1000}–${rates.last() / 1000} kHz"
        }
        val encsArr = o.optJSONArray("outputEncodings")
        val encs = ArrayList<String>()
        if (encsArr != null) {
            for (i in 0 until encsArr.length()) {
                val v = encsArr.optString(i, "")
                if (v.isNotBlank()) encs.add(v)
            }
        }
        val bpArr = o.optJSONArray("bitPerfectFormats")
        val bps = ArrayList<String>()
        if (bpArr != null) {
            for (i in 0 until bpArr.length()) {
                val v = bpArr.optString(i, "")
                if (v.isNotBlank()) bps.add(v)
            }
        }
        AudioPathSnap(
            sampleRate = o.optInt("sampleRate", 0),
            channels = o.optInt("channels", 0),
            encoding = o.optString("encoding", "-"),
            mixerStatus = o.optString("mixerStatus", "Standar"),
            usbConnected = o.optBoolean("usbConnected", false),
            usbName = o.optString("usbName", ""),
            outputType = o.optString("outputType", "Tidak diketahui"),
            outputName = o.optString("outputName", ""),
            outputRatesText = ratesTxt,
            outputEncsText = encs.take(3).joinToString(" / "),
            nativeSampleRate = o.optInt("nativeSampleRate", 0),
            bitPerfectFormats = bps,
            deviceKey = o.optString("deviceKey", "unknown"),
            deviceLabel = o.optString("deviceLabel", "Tidak diketahui"),
            autoSwitch = o.optBoolean("autoSwitch", false),
            boundPreset = o.optString("boundPreset", ""),
            aaudioSupported = o.optBoolean("aaudioSupported", false),
            aaudioActive = o.optBoolean("aaudioActive", false),
            aaudioStatus = o.optString("aaudioStatus", ""),
            aaudioSampleRate = o.optInt("aaudioSampleRate", 0),
            aaudioFormat = o.optString("aaudioFormat", ""),
            aaudioMode = o.optString("aaudioMode", ""),
            aaudioXruns = o.optInt("aaudioXruns", 0),
            aaudioDesiredMode = o.optInt("aaudioDesiredMode", 0),
            sdkInt = o.optInt("sdkInt", android.os.Build.VERSION.SDK_INT)
        )
    } catch (_: Exception) {
        AudioPathSnap()
    }
}

private data class PeqBiquad(
    val b0: Double,
    val b1: Double,
    val b2: Double,
    val a1: Double,
    val a2: Double
)

private fun buildBiquad(b: PeqBand, fs: Double = 48000.0): PeqBiquad? {
    if (!b.on) return null
    val fc = b.freq.coerceIn(10.0, fs * 0.45)
    val q = b.q.coerceIn(0.1, 24.0)
    val w = 2.0 * PI * fc / fs
    val sn = sin(w)
    val cs = cos(w)
    val alpha = sn / (2.0 * q)
    val a = 10.0.pow(b.gain / 40.0)
    val sa = 2.0 * sqrt(a) * alpha
    val b0: Double
    val b1: Double
    val b2: Double
    val a0: Double
    val a1: Double
    val a2: Double
    when (b.type.uppercase(Locale.US)) {
        "LS" -> {
            b0 = a * ((a + 1.0) - (a - 1.0) * cs + sa)
            b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cs)
            b2 = a * ((a + 1.0) - (a - 1.0) * cs - sa)
            a0 = (a + 1.0) + (a - 1.0) * cs + sa
            a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cs)
            a2 = (a + 1.0) + (a - 1.0) * cs - sa
        }
        "HS" -> {
            b0 = a * ((a + 1.0) + (a - 1.0) * cs + sa)
            b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cs)
            b2 = a * ((a + 1.0) + (a - 1.0) * cs - sa)
            a0 = (a + 1.0) - (a - 1.0) * cs + sa
            a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cs)
            a2 = (a + 1.0) - (a - 1.0) * cs - sa
        }
        "HP" -> {
            b0 = (1.0 + cs) / 2.0
            b1 = -(1.0 + cs)
            b2 = (1.0 + cs) / 2.0
            a0 = 1.0 + alpha
            a1 = -2.0 * cs
            a2 = 1.0 - alpha
        }
        "LP" -> {
            b0 = (1.0 - cs) / 2.0
            b1 = 1.0 - cs
            b2 = (1.0 - cs) / 2.0
            a0 = 1.0 + alpha
            a1 = -2.0 * cs
            a2 = 1.0 - alpha
        }
        else -> {
            b0 = 1.0 + alpha * a
            b1 = -2.0 * cs
            b2 = 1.0 - alpha * a
            a0 = 1.0 + alpha / a
            a1 = -2.0 * cs
            a2 = 1.0 - alpha / a
        }
    }
    if (abs(a0) < 1e-12) return null
    return PeqBiquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
}

private fun responseDbAt(freq: Double, biquads: List<PeqBiquad>, preampDb: Double, fs: Double = 48000.0): Double {
    val w = 2.0 * PI * freq / fs
    val cw = cos(w)
    val sw = sin(w)
    val cw2 = cos(2.0 * w)
    val sw2 = sin(2.0 * w)
    var pwr = 1.0
    for (bq in biquads) {
        val nr = bq.b0 + bq.b1 * cw + bq.b2 * cw2
        val ni = -bq.b1 * sw - bq.b2 * sw2
        val dr = 1.0 + bq.a1 * cw + bq.a2 * cw2
        val di = -bq.a1 * sw - bq.a2 * sw2
        val num = nr * nr + ni * ni
        val den = (dr * dr + di * di).coerceAtLeast(1e-18)
        pwr *= (num / den)
    }
    return preampDb + 10.0 * log10(pwr.coerceAtLeast(1e-12))
}

private fun computeAutoPreampDb(bands: List<PeqBand>, fs: Double = 48000.0): Double {
    val bqs = bands.mapNotNull { buildBiquad(it, fs) }
    if (bqs.isEmpty()) return 0.0
    var maxDb = 0.0
    val minLog = log10(20.0)
    val maxLog = log10(20000.0)
    for (i in 0..220) {
        val f = 10.0.pow(minLog + (maxLog - minLog) * (i / 220.0))
        val d = responseDbAt(f, bqs, 0.0, fs)
        if (d > maxDb) maxDb = d
    }
    val rounded = ((-maxDb) * 10.0).roundToInt() / 10.0
    return rounded.coerceIn(-24.0, 12.0)
}

private fun formatFreqShort(hz: Double): String {
    return if (hz >= 1000.0) {
        val k = hz / 1000.0
        if (abs(k - k.roundToInt()) < 0.05) "${k.roundToInt()}k" else String.format(Locale.US, "%.1fk", k)
    } else {
        "${hz.roundToInt()}"
    }
}

private fun formatFreqInput(hz: Double): String {
    return if (hz >= 100.0 || abs(hz - hz.roundToInt()) < 0.05) {
        "${hz.roundToInt()}"
    } else {
        String.format(Locale.US, "%.1f", hz)
    }
}

private fun formatDb(db: Double): String = String.format(Locale.US, "%.1f", db)

private fun exportApoText(cfg: PeqConfig): String {
    val sb = StringBuilder()
    sb.append("Preamp: ").append(String.format(Locale.US, "%.1f", cfg.preampDb)).append(" dB\n")
    cfg.bands.forEachIndexed { idx, b ->
        val state = if (b.on) "ON" else "OFF"
        val fc = formatFreqInput(b.freq)
        val gn = String.format(Locale.US, "%.1f", b.gain)
        val qv = String.format(Locale.US, "%.2f", b.q)
        if (b.type == "HP" || b.type == "LP") {
            sb.append("Filter ${idx + 1}: $state ${b.type} Fc $fc Hz Q $qv\n")
        } else {
            sb.append("Filter ${idx + 1}: $state ${b.type} Fc $fc Hz Gain $gn dB Q $qv\n")
        }
    }
    return sb.toString().trimEnd()
}

private fun parseApoText(raw: String, base: PeqConfig): PeqConfig? {
    var preamp = base.preampDb
    val parsedBands = ArrayList<PeqBand>()
    val preampRx = Regex("""^\s*Preamp\s*:\s*([+-]?\d+(?:[.,]\d+)?)\s*dB""", RegexOption.IGNORE_CASE)
    val filterRx = Regex(
        """^\s*Filter(?:\s+\d+)?\s*:\s*(ON|OFF)\s+([A-Z]+)\s+Fc\s+([\d.,]+)\s*Hz(?:\s+Gain\s+([+-]?\d+(?:[.,]\d+)?)\s*dB)?(?:\s+Q\s+([\d.,]+))?""",
        RegexOption.IGNORE_CASE
    )
    val lines = raw.lines()
    for (line in lines) {
        val t = line.trim()
        if (t.isNotEmpty() && !t.startsWith("#")) {
            val pm = preampRx.find(t)
            if (pm != null) {
                preamp = (pm.groupValues[1].replace(',', '.').toDoubleOrNull() ?: preamp).coerceIn(-24.0, 12.0)
            } else {
                val fm = filterRx.find(t)
                if (fm != null) {
                    val on = fm.groupValues[1].equals("ON", ignoreCase = true)
                    val rawType = fm.groupValues[2].uppercase(Locale.US)
                    val type = when {
                        rawType.startsWith("PK") || rawType == "PEQ" -> "PK"
                        rawType.startsWith("LS") -> "LS"
                        rawType.startsWith("HS") -> "HS"
                        rawType.startsWith("HP") -> "HP"
                        rawType.startsWith("LP") -> "LP"
                        rawType == "NO" || rawType == "NONE" -> ""
                        else -> "PK"
                    }
                    if (type.isNotEmpty()) {
                        val fc = (fm.groupValues[3].replace(',', '.').toDoubleOrNull() ?: 1000.0).coerceIn(10.0, 24000.0)
                        val gn = (fm.groupValues[4].replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(-24.0, 24.0)
                        val q = (fm.groupValues[5].replace(',', '.').toDoubleOrNull() ?: if (type == "LS" || type == "HS" || type == "HP" || type == "LP") 0.71 else 1.41).coerceIn(0.1, 24.0)
                        parsedBands.add(PeqBand(on = on, type = type, freq = fc, gain = gn, q = q))
                    }
                }
            }
        }
    }
    if (parsedBands.isEmpty()) return null
    return base.copy(preampDb = preamp, bands = parsedBands)
}

private fun loadPresetsMap(ctx: Context): LinkedHashMap<String, PeqConfig> {
    val obj = AudioPathHelper.loadPresetsObj(ctx)
    val out = LinkedHashMap<String, PeqConfig>()
    val names = ArrayList<String>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        if (k.isNotBlank() && k != AudioPathHelper.PRESET_OFF) names.add(k)
    }
    names.sortBy { it.lowercase(Locale.US) }
    for (k in names) {
        val v = obj.optJSONObject(k)
        if (v != null) out[k] = PeqConfig.fromJson(v.toString())
    }
    return out
}

private fun persistPresetsMap(ctx: Context, map: Map<String, PeqConfig>) {
    val obj = JSONObject()
    for ((k, v) in map) {
        obj.put(k, JSONObject(v.toJson()))
    }
    AudioPathHelper.savePresetsJson(ctx, obj.toString())
}

private fun loadBindingsList(ctx: Context): List<Pair<String, String>> {
    val obj = AudioPathHelper.loadDeviceMapObj(ctx)
    val list = ArrayList<Pair<String, String>>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        val v = obj.optString(k, "").trim()
        if (k.isNotBlank() && v.isNotBlank()) list.add(k to v)
    }
    list.sortBy { it.first.lowercase(Locale.US) }
    return list
}

private data class BandNumberEdit(
    val index: Int,
    val field: String, // "GAIN", "FREQ", "Q"
    val label: String,
    val initialText: String
)

@Composable
fun PeqModalOverlay(
    visible: Boolean,
    ambient: AmbientBackdrop?,
    solidLite: Boolean,
    audioPathTick: Int,
    onApplyToService: () -> Unit,
    onPeqEnabledChanged: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = remember(ambient) { eqAccentColor(ambient) }
    val bandListState = rememberLazyListState()

    var cfg by remember { mutableStateOf(AudioPathHelper.loadPeq(ctx)) }
    var pathSnap by remember { mutableStateOf(parseAudioPathSnap(ctx)) }
    var presetsMap by remember { mutableStateOf(loadPresetsMap(ctx)) }
    var curPreset by remember { mutableStateOf("") }
    var isDirty by remember { mutableStateOf(false) }
    var autoSwitch by remember { mutableStateOf(AudioPathHelper.isAutoSwitchEnabled(ctx)) }
    var bindings by remember { mutableStateOf(loadBindingsList(ctx)) }
    var devPresetChoice by remember { mutableStateOf("") }
    var selectedBandIdx by remember { mutableIntStateOf(0) }
    var apoText by remember { mutableStateOf("") }
    var pendingPersistTick by remember { mutableIntStateOf(0) }

    var bannerText by remember { mutableStateOf<String?>(null) }
    var bannerIsWarn by remember { mutableStateOf(false) }
    var bannerSeq by remember { mutableIntStateOf(0) }

    var showPresetPicker by remember { mutableStateOf(false) }
    var showDevPresetPicker by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var numEdit by remember { mutableStateOf<BandNumberEdit?>(null) }

    val spectrumBuf = remember { FloatArray(32) }
    var spectrumTick by remember { mutableIntStateOf(0) }

    fun showBanner(msg: String, warn: Boolean = false) {
        bannerText = msg
        bannerIsWarn = warn
        bannerSeq += 1
    }

    fun refreshAllFromPrefs() {
        cfg = AudioPathHelper.loadPeq(ctx)
        onPeqEnabledChanged(cfg.enabled)
        presetsMap = loadPresetsMap(ctx)
        autoSwitch = AudioPathHelper.isAutoSwitchEnabled(ctx)
        bindings = loadBindingsList(ctx)
        pathSnap = parseAudioPathSnap(ctx)
        devPresetChoice = pathSnap.boundPreset
        if (selectedBandIdx >= cfg.bands.size) selectedBandIdx = (cfg.bands.size - 1).coerceAtLeast(0)
    }

    fun commitImmediate(next: PeqConfig) {
        val saved = AudioPathHelper.savePeq(ctx, next.toJson())
        cfg = saved
        onPeqEnabledChanged(saved.enabled)
        onApplyToService()
        pathSnap = parseAudioPathSnap(ctx)
    }

    fun stageUpdate(next: PeqConfig) {
        cfg = next
        onPeqEnabledChanged(next.enabled)
        isDirty = true
        pendingPersistTick += 1
    }

    LaunchedEffect(visible) {
        if (visible) {
            refreshAllFromPrefs()
            while (visible) {
                if (SpectrumBridge.readInto(spectrumBuf)) {
                    spectrumTick += 1
                }
                delay(48L)
            }
        }
    }

    LaunchedEffect(audioPathTick, visible) {
        if (visible && audioPathTick > 0) {
            refreshAllFromPrefs()
        }
    }

    LaunchedEffect(pendingPersistTick) {
        if (visible && pendingPersistTick > 0) {
            delay(85L)
            AudioPathHelper.savePeq(ctx, cfg.toJson())
            onApplyToService()
        }
    }

    LaunchedEffect(bannerSeq) {
        if (bannerSeq > 0) {
            delay(2600L)
            bannerText = null
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(240)) { it / 3 } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(200)) { it / 3 } + fadeOut(tween(150))
    ) {
        val consume = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD806080E))
                .clickable(interactionSource = consume, indication = null) {}
        ) {
            AmbientBackdropLayer(ambient = ambient, solidLite = solidLite)
            Box(modifier = Modifier.fillMaxSize().background(Color(0xC2090B11)))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Parametric EQ & Audio Path",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TidoColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = when {
                            curPreset.isNotBlank() && isDirty -> "$curPreset • Diubah"
                            curPreset.isNotBlank() -> curPreset
                            else -> "Preset kustom"
                        }
                        Text(sub, fontSize = 12.sp, color = TidoColors.TextMuted)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x22FFFFFF))
                            .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(999.dp))
                            .clickable(onClick = onClose)
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Text("Tutup", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    // 1. Audio Path Info Card
                    AudioPathInfoCard(
                        snap = pathSnap,
                        accent = accent,
                        onCheckClick = {
                            pathSnap = parseAudioPathSnap(ctx)
                            devPresetChoice = pathSnap.boundPreset
                            showBanner("Status jalur audio diperbarui")
                        }
                    )

                    // 2. Three Toggle Cards: PEQ / Limiter / USB BP
                    val usbDisabled = pathSnap.sdkInt < 34 && !cfg.bitPerfectUsb
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PeqToggleCard(
                            title = "PEQ",
                            subtitle = if (cfg.enabled) "Aktif" else "Mati",
                            checked = cfg.enabled,
                            enabled = true,
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        ) {
                            commitImmediate(cfg.copy(enabled = !cfg.enabled))
                            isDirty = true
                        }
                        PeqToggleCard(
                            title = "Limiter",
                            subtitle = if (cfg.limiter) "Aktif" else "Mati",
                            checked = cfg.limiter,
                            enabled = true,
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        ) {
                            commitImmediate(cfg.copy(limiter = !cfg.limiter))
                            isDirty = true
                        }
                        PeqToggleCard(
                            title = "USB BP",
                            subtitle = when {
                                cfg.bitPerfectUsb -> "Aktif • API 34+"
                                pathSnap.sdkInt < 34 -> "Butuh API 34+"
                                else -> "API 34+"
                            },
                            checked = cfg.bitPerfectUsb,
                            enabled = !usbDisabled,
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        ) {
                            val nextVal = !cfg.bitPerfectUsb
                            commitImmediate(cfg.copy(bitPerfectUsb = nextVal))
                            isDirty = true
                            showBanner(if (nextVal) "USB bit-perfect diaktifkan" else "USB bit-perfect dimatikan")
                        }
                    }

                    // 3. Driver Output Card
                    DriverOutputCard(
                        selectedMode = cfg.aaudioMode,
                        accent = accent,
                        onSelectMode = { mode ->
                            commitImmediate(cfg.copy(aaudioMode = mode, aaudioMmap = mode != 0))
                            val msg = when (mode) {
                                1 -> "AAudio Shared (Low-Latency) dipilih"
                                2 -> "AAudio Exclusive (MMAP) dipilih — pastikan volume kecil saat tes"
                                else -> "Driver Standar (AudioTrack) dipilih"
                            }
                            showBanner(msg, warn = mode == 2)
                            scope.launch {
                                delay(450L)
                                pathSnap = parseAudioPathSnap(ctx)
                                delay(750L)
                                pathSnap = parseAudioPathSnap(ctx)
                            }
                        }
                    )

                    // 4. Interactive PEQ Curve + Live Spectrum Graph
                    PeqResponseGraphCard(
                        cfg = cfg,
                        selectedBandIdx = selectedBandIdx,
                        spectrumBuf = spectrumBuf,
                        spectrumTick = spectrumTick,
                        accent = accent,
                        onSelectBand = { idx -> selectedBandIdx = idx },
                        onDragBand = { idx, newFreq, newGain ->
                            if (idx in cfg.bands.indices) {
                                val nextBands = cfg.bands.toMutableList()
                                val b = nextBands[idx]
                                nextBands[idx] = b.copy(
                                    freq = newFreq.coerceIn(10.0, 24000.0),
                                    gain = if (b.type == "HP" || b.type == "LP") b.gain else newGain.coerceIn(-24.0, 24.0)
                                )
                                stageUpdate(cfg.copy(bands = nextBands))
                            }
                        }
                    )

                    // 5. Preamp Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Preamp: ", fontSize = 13.sp, color = TidoColors.TextMuted)
                        Text(
                            "${formatDb(cfg.preampDb)} dB",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Slider(
                            value = cfg.preampDb.toFloat().coerceIn(-24f, 12f),
                            onValueChange = { v ->
                                val r = (v * 10f).roundToInt() / 10.0
                                stageUpdate(cfg.copy(preampDb = r))
                            },
                            valueRange = -24f..12f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color(0x30FFFFFF)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x1EFFFFFF))
                                .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(999.dp))
                                .clickable {
                                    val auto = computeAutoPreampDb(cfg.bands)
                                    commitImmediate(cfg.copy(preampDb = auto))
                                    isDirty = true
                                    showBanner("Preamp otomatis: ${formatDb(auto)} dB")
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Auto", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    // 6. Band Action Bar
                    val activeCount = cfg.bands.count { it.on }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallGlassButton(label = "+ Band", onClick = {
                            if (cfg.bands.size >= 20) {
                                showBanner("Maksimal 20 band", warn = true)
                            } else {
                                val nextBands = cfg.bands + PeqBand(true, "PK", 1000.0, 0.0, 1.41)
                                commitImmediate(cfg.copy(bands = nextBands))
                                isDirty = true
                                selectedBandIdx = nextBands.lastIndex
                                scope.launch { bandListState.animateScrollToItem(nextBands.lastIndex) }
                            }
                        })
                        SmallGlassButton(label = "Reset Flat", onClick = {
                            val flatBands = cfg.bands.map { it.copy(gain = 0.0) }
                            commitImmediate(cfg.copy(preampDb = 0.0, bands = flatBands))
                            curPreset = ""
                            isDirty = false
                            showBanner("Semua gain di-reset ke 0.0 dB")
                        })
                        Spacer(Modifier.weight(1f))
                        Text(
                            "$activeCount/${cfg.bands.size} band aktif",
                            fontSize = 11.5.sp,
                            color = TidoColors.TextMuted
                        )
                    }

                    // 7. Horizontal Band Cards
                    LazyRow(
                        state = bandListState,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        itemsIndexed(cfg.bands, key = { i, _ -> "peq_band_$i" }) { idx, band ->
                            PeqBandCard(
                                index = idx,
                                band = band,
                                selected = idx == selectedBandIdx,
                                canRemove = cfg.bands.size > 1,
                                accent = accent,
                                onSelect = { selectedBandIdx = idx },
                                onToggleOn = {
                                    val next = cfg.bands.toMutableList()
                                    next[idx] = band.copy(on = !band.on)
                                    commitImmediate(cfg.copy(bands = next))
                                    isDirty = true
                                },
                                onChangeType = { t ->
                                    val next = cfg.bands.toMutableList()
                                    next[idx] = band.copy(type = t)
                                    commitImmediate(cfg.copy(bands = next))
                                    isDirty = true
                                },
                                onChangeGain = { g ->
                                    val next = cfg.bands.toMutableList()
                                    next[idx] = band.copy(gain = (g * 10.0).roundToInt() / 10.0)
                                    stageUpdate(cfg.copy(bands = next))
                                },
                                onChangeFreq = { f ->
                                    val next = cfg.bands.toMutableList()
                                    next[idx] = band.copy(freq = f.coerceIn(10.0, 24000.0))
                                    stageUpdate(cfg.copy(bands = next))
                                },
                                onChangeQ = { q ->
                                    val next = cfg.bands.toMutableList()
                                    next[idx] = band.copy(q = ((q * 100.0).roundToInt() / 100.0).coerceIn(0.1, 24.0))
                                    stageUpdate(cfg.copy(bands = next))
                                },
                                onEditGain = {
                                    numEdit = BandNumberEdit(idx, "GAIN", "Gain #${idx + 1} (dB)", formatDb(band.gain))
                                },
                                onEditFreq = {
                                    numEdit = BandNumberEdit(idx, "FREQ", "Freq #${idx + 1} (Hz)", formatFreqInput(band.freq))
                                },
                                onEditQ = {
                                    numEdit = BandNumberEdit(idx, "Q", "Q Factor #${idx + 1}", String.format(Locale.US, "%.2f", band.q))
                                },
                                onRemove = {
                                    val next = cfg.bands.toMutableList()
                                    next.removeAt(idx)
                                    commitImmediate(cfg.copy(bands = next))
                                    isDirty = true
                                    selectedBandIdx = selectedBandIdx.coerceIn(0, next.lastIndex)
                                }
                            )
                        }
                    }

                    // 8. Horizontal Frequency Overview Rail
                    PeqFreqRail(
                        bands = cfg.bands,
                        selectedBandIdx = selectedBandIdx,
                        accent = accent,
                        onSelectAndMove = { idx, newFreq ->
                            selectedBandIdx = idx
                            if (idx in cfg.bands.indices) {
                                val next = cfg.bands.toMutableList()
                                next[idx] = next[idx].copy(freq = newFreq.coerceIn(10.0, 24000.0))
                                stageUpdate(cfg.copy(bands = next))
                                scope.launch { bandListState.animateScrollToItem(idx) }
                            }
                        }
                    )

                    // 9. Preset Lokal Card
                    PeqGlassCard {
                        Text("Preset Lokal", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            PeqPickerField(
                                text = curPreset.ifBlank { "Pilih preset…" },
                                isEmpty = curPreset.isBlank(),
                                onClick = { showPresetPicker = true },
                                modifier = Modifier.weight(1f)
                            )
                            if (curPreset.isNotBlank()) {
                                SmallAccentButton(label = "Perbarui", accent = accent) {
                                    val m = LinkedHashMap(presetsMap)
                                    m[curPreset] = cfg.copy(
                                        bitPerfectUsb = cfg.bitPerfectUsb,
                                        aaudioMode = cfg.aaudioMode,
                                        aaudioMmap = cfg.aaudioMode != 0
                                    )
                                    persistPresetsMap(ctx, m)
                                    presetsMap = m
                                    isDirty = false
                                    showBanner("Preset \"$curPreset\" diperbarui")
                                }
                            }
                            SmallGlassButton(label = "Simpan") {
                                showSavePresetDialog = true
                            }
                            SmallDangerButton(
                                label = "Hapus",
                                enabled = curPreset.isNotBlank(),
                                onClick = {
                                    val target = curPreset
                                    val m = LinkedHashMap(presetsMap)
                                    m.remove(target)
                                    persistPresetsMap(ctx, m)
                                    presetsMap = m
                                    curPreset = ""
                                    isDirty = false
                                    showBanner("Preset \"$target\" dihapus")
                                }
                            )
                        }
                    }

                    // 10. Auto Preset per Perangkat Card
                    PeqGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Auto Preset per Perangkat",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (autoSwitch) accent.copy(alpha = 0.22f) else Color(0x18FFFFFF))
                                    .border(
                                        1.dp,
                                        if (autoSwitch) accent.copy(alpha = 0.7f) else TidoColors.BorderSoft,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable {
                                        val next = !autoSwitch
                                        AudioPathHelper.setAutoSwitchEnabled(ctx, next)
                                        autoSwitch = next
                                        onApplyToService()
                                        showBanner(if (next) "Auto preset diaktifkan" else "Auto preset dimatikan")
                                    }
                                    .padding(horizontal = 11.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (autoSwitch) accent else TidoColors.TextDim)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        if (autoSwitch) "Aktif" else "Mati",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (autoSwitch) accent else TidoColors.TextMuted
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Perangkat aktif: ${pathSnap.deviceLabel} (${pathSnap.deviceKey})",
                            fontSize = 11.5.sp,
                            color = TidoColors.TextMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val choiceLabel = when (devPresetChoice) {
                                "" -> "Lepas ikatan"
                                AudioPathHelper.PRESET_OFF -> "Bypass (PEQ OFF)"
                                else -> devPresetChoice
                            }
                            PeqPickerField(
                                text = choiceLabel,
                                isEmpty = devPresetChoice.isBlank(),
                                onClick = { showDevPresetPicker = true },
                                modifier = Modifier.weight(1f)
                            )
                            SmallGlassButton(label = "Pasang") {
                                val applied = AudioPathHelper.bindDevicePreset(ctx, pathSnap.deviceKey, devPresetChoice)
                                bindings = loadBindingsList(ctx)
                                if (applied != null) {
                                    onApplyToService()
                                    cfg = AudioPathHelper.loadPeq(ctx)
                                    onPeqEnabledChanged(cfg.enabled)
                                    showBanner("Dipasang & aktif: $applied")
                                } else {
                                    showBanner(
                                        if (devPresetChoice.isBlank()) "Ikatan perangkat dilepas"
                                        else "Disimpan untuk ${pathSnap.deviceKey}"
                                    )
                                }
                            }
                        }
                        if (bindings.isNotEmpty()) {
                            Spacer(Modifier.height(9.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for ((k, v) in bindings) {
                                    val vLabel = if (v == AudioPathHelper.PRESET_OFF) "Bypass (OFF)" else v
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0x14FFFFFF))
                                            .border(0.7.dp, TidoColors.BorderSoft, RoundedCornerShape(10.dp))
                                            .padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "$k  →  $vLabel",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TidoColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                AudioPathHelper.bindDevicePreset(ctx, k, "")
                                                bindings = loadBindingsList(ctx)
                                                if (k == pathSnap.deviceKey) devPresetChoice = ""
                                                showBanner("Ikatan $k dihapus")
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(TidoIcons.Close, "Hapus ikatan", tint = TidoColors.TextDim, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 11. Import / Export AutoEQ (Equalizer APO)
                    PeqGlassCard {
                        Text(
                            "Import / Export AutoEQ (Equalizer APO)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apoText,
                            onValueChange = { apoText = it },
                            placeholder = {
                                Text(
                                    "Preamp: -6.2 dB\nFilter 1: ON PK Fc 105 Hz Gain 3.5 dB Q 0.70",
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TidoColors.TextDim
                                )
                            },
                            textStyle = TextStyle(
                                color = TidoColors.TextPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 17.sp
                            ),
                            minLines = 3,
                            maxLines = 7,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0x55080B14),
                                unfocusedContainerColor = Color(0x45080B14),
                                focusedBorderColor = accent.copy(alpha = 0.65f),
                                unfocusedBorderColor = TidoColors.BorderSoft
                            )
                        )
                        Spacer(Modifier.height(9.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallGlassButton(label = "Terapkan Teks") {
                                val parsed = parseApoText(apoText, cfg)
                                if (parsed == null) {
                                    showBanner("Format AutoEQ tidak dikenali", warn = true)
                                } else {
                                    commitImmediate(parsed)
                                    curPreset = ""
                                    isDirty = true
                                    selectedBandIdx = 0
                                    showBanner("Berhasil impor ${parsed.bands.size} band AutoEQ")
                                }
                            }
                            SmallGlassButton(label = "Export ke Kotak") {
                                apoText = exportApoText(cfg)
                                showBanner("Konfigurasi diekspor ke kotak teks")
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                }
            }

            // Floating status pill banner at top (matching video_1.mp4)
            AnimatedVisibility(
                visible = bannerText != null,
                enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { -it },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(160)) { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (bannerIsWarn) Color(0xEB3B250A) else Color(0xEB151A24))
                        .border(
                            1.dp,
                            if (bannerIsWarn) Color(0xAAF59E0B) else accent.copy(alpha = 0.65f),
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        bannerText.orEmpty(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (bannerIsWarn) Color(0xFFFDE68A) else Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Dialog: Preset Lokal Picker
            if (showPresetPicker) {
                SimpleListPickerDialog(
                    title = "Pilih Preset Lokal",
                    items = presetsMap.keys.map { it to it },
                    selectedValue = curPreset,
                    emptyText = "Belum ada preset tersimpan.",
                    accent = accent,
                    onPick = { name ->
                        showPresetPicker = false
                        val p = presetsMap[name]
                        if (p != null) {
                            val merged = p.copy(
                                enabled = cfg.enabled,
                                bitPerfectUsb = cfg.bitPerfectUsb,
                                aaudioMode = cfg.aaudioMode,
                                aaudioMmap = cfg.aaudioMode != 0
                            )
                            commitImmediate(merged)
                            curPreset = name
                            isDirty = false
                            selectedBandIdx = 0
                            showBanner("Preset \"$name\" dimuat")
                        }
                    },
                    onDismiss = { showPresetPicker = false }
                )
            }

            // Dialog: Auto Preset Device Picker
            if (showDevPresetPicker) {
                val options = ArrayList<Pair<String, String>>()
                options.add("" to "Lepas ikatan")
                options.add(AudioPathHelper.PRESET_OFF to "Bypass (PEQ OFF)")
                for (name in presetsMap.keys) {
                    options.add(name to name)
                }
                SimpleListPickerDialog(
                    title = "Preset untuk ${pathSnap.deviceLabel}",
                    items = options,
                    selectedValue = devPresetChoice,
                    emptyText = "",
                    accent = accent,
                    onPick = { v ->
                        showDevPresetPicker = false
                        devPresetChoice = v
                    },
                    onDismiss = { showDevPresetPicker = false }
                )
            }

            // Dialog: Save New Preset
            if (showSavePresetDialog) {
                SavePresetNameDialog(
                    initialName = curPreset,
                    accent = accent,
                    onSave = { rawName ->
                        showSavePresetDialog = false
                        val name = rawName.trim()
                        if (name.isNotEmpty() && name != AudioPathHelper.PRESET_OFF) {
                            val m = LinkedHashMap(presetsMap)
                            m[name] = cfg.copy(
                                bitPerfectUsb = cfg.bitPerfectUsb,
                                aaudioMode = cfg.aaudioMode,
                                aaudioMmap = cfg.aaudioMode != 0
                            )
                            persistPresetsMap(ctx, m)
                            presetsMap = m
                            curPreset = name
                            isDirty = false
                            showBanner("Preset \"$name\" disimpan")
                        }
                    },
                    onDismiss = { showSavePresetDialog = false }
                )
            }

            // Dialog: Edit Band Numeric Value
            numEdit?.let { edit ->
                NumberEditDialog(
                    title = edit.label,
                    initialText = edit.initialText,
                    accent = accent,
                    onApply = { typed ->
                        numEdit = null
                        val num = typed.trim().replace(',', '.').toDoubleOrNull()
                        if (num != null && edit.index in cfg.bands.indices) {
                            val next = cfg.bands.toMutableList()
                            val b = next[edit.index]
                            next[edit.index] = when (edit.field) {
                                "GAIN" -> b.copy(gain = num.coerceIn(-24.0, 24.0))
                                "FREQ" -> b.copy(freq = num.coerceIn(10.0, 24000.0))
                                "Q" -> b.copy(q = num.coerceIn(0.1, 24.0))
                                else -> b
                            }
                            commitImmediate(cfg.copy(bands = next))
                            isDirty = true
                        } else {
                            Toast.makeText(ctx, "Angka tidak valid", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDismiss = { numEdit = null }
                )
            }
        }
    }
}

@Composable
private fun PeqGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xB811151E))
            .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(15.dp))
            .padding(13.dp)
    ) {
        content()
    }
}

@Composable
private fun AudioPathInfoCard(
    snap: AudioPathSnap,
    accent: Color,
    onCheckClick: () -> Unit
) {
    val pillLabel: String
    val pillDotColor: Color
    val pillBg: Color
    val pillBorder: Color
    val isFallback = snap.aaudioStatus.contains("Fallback", ignoreCase = true) ||
        snap.aaudioStatus.contains("gagal", ignoreCase = true)

    when {
        snap.aaudioActive -> {
            val srTxt = if (snap.aaudioSampleRate > 0) "${snap.aaudioSampleRate / 1000} kHz" else ""
            pillLabel = listOf(snap.aaudioMode.ifBlank { "AAudio" }, srTxt, snap.aaudioFormat)
                .filter { it.isNotBlank() }.joinToString(" • ")
            pillDotColor = Color(0xFF22C55E)
            pillBg = Color(0x2210B981)
            pillBorder = Color(0x6622C55E)
        }
        isFallback -> {
            pillLabel = snap.aaudioStatus
            pillDotColor = Color(0xFFF59E0B)
            pillBg = Color(0x28F59E0B)
            pillBorder = Color(0x77F59E0B)
        }
        else -> {
            pillLabel = if (snap.aaudioStatus.isNotBlank()) snap.aaudioStatus else "Mixer Standar"
            pillDotColor = accent
            pillBg = Color(0x1AFFFFFF)
            pillBorder = Color(0x28FFFFFF)
        }
    }

    PeqGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(pillDotColor))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        pillLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x1FFFFFFF))
                    .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(999.dp))
                    .clickable(onClick = onCheckClick)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text("Cek", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Spacer(Modifier.height(9.dp))
        val decTxt = if (snap.sampleRate > 0) "${snap.sampleRate} Hz • ${snap.channels}ch • ${snap.encoding}" else "Belum memutar (${snap.encoding})"
        InfoKvLine("Decoder", decTxt)
        val outNamePart = if (snap.outputName.isNotBlank()) " (${snap.outputName})" else ""
        InfoKvLine("Output", "${snap.outputType}$outNamePart • ${snap.mixerStatus} • API ${snap.sdkInt}")
        val natTxt = if (snap.nativeSampleRate > 0) "${snap.nativeSampleRate / 1000} kHz" else "-"
        val capParts = listOfNotNull(
            if (snap.outputRatesText.isNotBlank()) "$natTxt (${snap.outputRatesText})" else natTxt,
            snap.outputEncsText.ifBlank { null }
        ).joinToString(" • ")
        InfoKvLine("Kemampuan", capParts)
        if (snap.bitPerfectFormats.isNotEmpty()) {
            InfoKvLine("USB BP", snap.bitPerfectFormats.take(2).joinToString(", "))
        }
        if (snap.aaudioActive && snap.aaudioXruns > 0) {
            InfoKvLine("XRuns", "${snap.aaudioXruns}")
        }
    }
}

@Composable
private fun InfoKvLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.5.dp)) {
        Text("$label: ", fontSize = 11.5.sp, color = TidoColors.TextDim)
        Text(
            value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = TidoColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PeqToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.48f)
            .clip(RoundedCornerShape(13.dp))
            .background(if (checked) accent.copy(alpha = 0.16f) else Color(0xB811151E))
            .border(
                1.dp,
                if (checked) accent.copy(alpha = 0.72f) else Color(0x1EFFFFFF),
                RoundedCornerShape(13.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) Color.White else Color.Transparent)
                .border(1.4.dp, if (checked) Color.White else TidoColors.TextMuted, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(TidoIcons.Check, null, tint = TidoColors.BgDeep, modifier = Modifier.size(12.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Text(subtitle, fontSize = 10.sp, color = if (checked) accent else TidoColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DriverOutputCard(
    selectedMode: Int,
    accent: Color,
    onSelectMode: (Int) -> Unit
) {
    val caption = when (selectedMode) {
        1 -> "Shared • Low-Latency (tanpa eksklusif)"
        2 -> "Exclusive • MMAP ketat (tanpa fallback)"
        else -> "AudioTrack • Relaks layar aman"
    }
    PeqGlassCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Driver Output", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.width(8.dp))
            Text(
                caption,
                fontSize = 10.5.sp,
                color = TidoColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(9.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            val opts = listOf(
                Triple(0, "Standar", "AudioTrack"),
                Triple(1, "Shared", "AAudio Fast"),
                Triple(2, "Exclusive", "AAudio MMAP")
            )
            for ((mode, top, sub) in opts) {
                val active = selectedMode == mode
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) accent.copy(alpha = 0.22f) else Color(0x14FFFFFF))
                        .border(
                            1.dp,
                            if (active) accent.copy(alpha = 0.85f) else TidoColors.BorderSoft,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { if (!active) onSelectMode(mode) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Text(top, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else TidoColors.TextSecondary)
                    Text(sub, fontSize = 10.sp, color = if (active) accent else TidoColors.TextDim)
                }
            }
        }
    }
}

@Composable
private fun PeqResponseGraphCard(
    cfg: PeqConfig,
    selectedBandIdx: Int,
    spectrumBuf: FloatArray,
    spectrumTick: Int,
    accent: Color,
    onSelectBand: (Int) -> Unit,
    onDragBand: (Int, Double, Double) -> Unit
) {
    val minFreq = 20.0
    val maxFreq = 20000.0
    val minLog = log10(minFreq)
    val maxLog = log10(maxFreq)
    val dbSpan = 15.0 // shows -15..+15 dB, labels at +12,+6,0,-6,-12

    val curCfg by rememberUpdatedState(cfg)
    val curOnSelect by rememberUpdatedState(onSelectBand)
    val curOnDrag by rememberUpdatedState(onDragBand)

    var draggingIdx by remember { mutableIntStateOf(-1) }
    var canvasW by remember { mutableIntStateOf(1) }
    var canvasH by remember { mutableIntStateOf(1) }

    val biquads = remember(cfg.bands) { cfg.bands.mapNotNull { buildBiquad(it) } }
    val activeFreqTicks = listOf(30.0 to "30", 60.0 to "60", 125.0 to "125", 250.0 to "250", 500.0 to "500", 1000.0 to "1k", 2000.0 to "2k", 5000.0 to "5k", 10000.0 to "10k")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xC20B0E16))
            .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(15.dp))
            .padding(start = 26.dp, end = 10.dp, top = 12.dp, bottom = 22.dp)
    ) {
        // Y axis dB labels
        Column(
            modifier = Modifier
                .height(148.dp)
                .align(Alignment.TopStart)
                .padding(top = 0.dp)
                .width(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            listOf("+12", "+6", "0", "-6", "-12").forEach { lbl ->
                Text(lbl, fontSize = 9.sp, color = TidoColors.TextDim)
            }
        }

        // Actual interactive graph area (offset right of labels)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .padding(start = 4.dp)
                .onSizeChanged {
                    canvasW = it.width.coerceAtLeast(1)
                    canvasH = it.height.coerceAtLeast(1)
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            var best = -1
                            var bestDist = 48f
                            curCfg.bands.forEachIndexed { idx, b ->
                                val nx = (((log10(b.freq.coerceIn(minFreq, maxFreq)) - minLog) / (maxLog - minLog)) * w).toFloat()
                                val ny = ((0.5 - b.gain.coerceIn(-dbSpan, dbSpan) / (2.0 * dbSpan)) * h).toFloat()
                                val d = hypot(pos.x - nx, pos.y - ny)
                                if (d < bestDist) {
                                    bestDist = d
                                    best = idx
                                }
                            }
                            draggingIdx = best
                            if (best >= 0) curOnSelect(best)
                        },
                        onDragEnd = { draggingIdx = -1 },
                        onDragCancel = { draggingIdx = -1 },
                        onDrag = { change, _ ->
                            if (draggingIdx in curCfg.bands.indices) {
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val fracX = (change.position.x / w).coerceIn(0f, 1f)
                                val fracY = (change.position.y / h).coerceIn(0f, 1f)
                                val freq = 10.0.pow(minLog + (maxLog - minLog) * fracX)
                                val gain = ((0.5 - fracY) * 2.0 * dbSpan).coerceIn(-24.0, 24.0)
                                curOnDrag(draggingIdx, freq, gain)
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h / 2f

                // Reference horizontal dB lines
                for (db in listOf(12.0, 6.0, 0.0, -6.0, -12.0)) {
                    val y = ((0.5 - db / (2.0 * dbSpan)) * h).toFloat()
                    drawLine(
                        color = if (db == 0.0) Color(0x40FFFFFF) else Color(0x16FFFFFF),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (db == 0.0) 1.2f else 0.8f,
                        pathEffect = if (db == 0.0) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null
                    )
                }

                // Vertical frequency ticks
                for ((hz, _) in activeFreqTicks) {
                    val x = (((log10(hz) - minLog) / (maxLog - minLog)) * w).toFloat()
                    drawLine(
                        color = Color(0x12FFFFFF),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 0.8f
                    )
                }

                // Live spectrum bars behind curve (read spectrumTick to invalidate)
                if (spectrumTick >= 0) {
                    val bars = spectrumBuf.size
                    val gap = 3f
                    val bw = ((w - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                    for (i in 0 until bars) {
                        val mag = spectrumBuf[i].coerceIn(0f, 1f)
                        if (mag > 0.01f) {
                            val bh = (mag * h * 0.88f).coerceAtLeast(2f)
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(accent.copy(alpha = 0.40f), accent.copy(alpha = 0.06f)),
                                    startY = h - bh,
                                    endY = h
                                ),
                                topLeft = Offset(i * (bw + gap), h - bh),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }

                // Response curve
                val steps = 110
                val curvePath = Path()
                val fillPath = Path()
                for (i in 0..steps) {
                    val frac = i / steps.toFloat()
                    val f = 10.0.pow(minLog + (maxLog - minLog) * frac)
                    val db = if (cfg.enabled) responseDbAt(f, biquads, cfg.preampDb) else 0.0
                    val x = frac * w
                    val y = (((0.5 - db / (2.0 * dbSpan)) * h).toFloat()).coerceIn(2f, h - 2f)
                    if (i == 0) {
                        curvePath.moveTo(x, y)
                        fillPath.moveTo(x, midY)
                        fillPath.lineTo(x, y)
                    } else {
                        curvePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(w, midY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(accent.copy(alpha = if (cfg.enabled) 0.24f else 0.06f), Color.Transparent)
                    )
                )
                drawPath(
                    path = curvePath,
                    color = if (cfg.enabled) accent else Color(0x66FFFFFF),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Band control dots
                cfg.bands.forEachIndexed { idx, b ->
                    val x = (((log10(b.freq.coerceIn(minFreq, maxFreq)) - minLog) / (maxLog - minLog)) * w).toFloat()
                    val y = (((0.5 - b.gain.coerceIn(-dbSpan, dbSpan) / (2.0 * dbSpan)) * h).toFloat()).coerceIn(5f, h - 5f)
                    val isSel = idx == selectedBandIdx
                    val dotColor = when {
                        !b.on -> Color(0x55FFFFFF)
                        isSel -> Color.White
                        else -> accent
                    }
                    if (isSel) {
                        drawCircle(accent.copy(alpha = 0.35f), radius = 11f, center = Offset(x, y))
                    }
                    drawCircle(dotColor, radius = if (isSel) 5.5f else 4f, center = Offset(x, y))
                }
            }

            if (draggingIdx in cfg.bands.indices) {
                val b = cfg.bands[draggingIdx]
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xD80A0E16))
                        .border(0.8.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "#${draggingIdx + 1} ${b.type} • ${formatFreqShort(b.freq)} Hz • ${formatDb(b.gain)} dB",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // X axis frequency labels aligned below canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for ((_, lbl) in activeFreqTicks) {
                Text(lbl, fontSize = 9.sp, color = TidoColors.TextDim)
            }
        }
    }
}

@Composable
private fun PeqBandCard(
    index: Int,
    band: PeqBand,
    selected: Boolean,
    canRemove: Boolean,
    accent: Color,
    onSelect: () -> Unit,
    onToggleOn: () -> Unit,
    onChangeType: (String) -> Unit,
    onChangeGain: (Double) -> Unit,
    onChangeFreq: (Double) -> Unit,
    onChangeQ: (Double) -> Unit,
    onEditGain: () -> Unit,
    onEditFreq: () -> Unit,
    onEditQ: () -> Unit,
    onRemove: () -> Unit
) {
    var typeMenuOpen by remember { mutableStateOf(false) }
    val isPassFilter = band.type == "HP" || band.type == "LP"

    Column(
        modifier = Modifier
            .width(122.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xC211151E))
            .border(
                width = if (selected) 1.3.dp else 0.9.dp,
                color = if (selected) accent.copy(alpha = 0.85f) else Color(0x20FFFFFF),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onSelect)
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Card header: checkbox + #index + delete
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (band.on) Color.White else Color.Transparent)
                    .border(1.3.dp, if (band.on) Color.White else TidoColors.TextMuted, RoundedCornerShape(4.dp))
                    .clickable(onClick = onToggleOn),
                contentAlignment = Alignment.Center
            ) {
                if (band.on) {
                    Icon(TidoIcons.Check, null, tint = TidoColors.BgDeep, modifier = Modifier.size(11.dp))
                }
            }
            Spacer(Modifier.width(7.dp))
            Text(
                "#${index + 1}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (canRemove) {
                Icon(
                    TidoIcons.Close,
                    "Hapus band",
                    tint = TidoColors.TextDim,
                    modifier = Modifier.size(14.dp).clickable(onClick = onRemove)
                )
            }
        }

        // Filter type dropdown selector
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x55080B14))
                    .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(8.dp))
                    .clickable { typeMenuOpen = true }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(band.type, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                Icon(TidoIcons.ChevronDown, null, tint = TidoColors.TextMuted, modifier = Modifier.size(14.dp))
            }
            DropdownMenu(
                expanded = typeMenuOpen,
                onDismissRequest = { typeMenuOpen = false },
                modifier = Modifier.background(TidoColors.SheetTop)
            ) {
                listOf(
                    "PK" to "PK (Peaking)",
                    "LS" to "LS (Low Shelf)",
                    "HS" to "HS (High Shelf)",
                    "HP" to "HP (High Pass)",
                    "LP" to "LP (Low Pass)"
                ).forEach { (code, lbl) ->
                    DropdownMenuItem(
                        text = { Text(lbl, color = Color.White, fontSize = 12.5.sp) },
                        onClick = {
                            typeMenuOpen = false
                            onChangeType(code)
                        }
                    )
                }
            }
        }

        // GAIN vertical slider + value box
        BandParamRow(
            label = "GAIN",
            valueText = "${formatDb(band.gain)} dB",
            fraction = ((band.gain + 24.0) / 48.0).toFloat().coerceIn(0f, 1f),
            bipolar = true,
            enabled = !isPassFilter,
            accent = accent,
            onFractionChange = { f -> onChangeGain(f * 48.0 - 24.0) },
            onValueClick = onEditGain
        )

        // FREQ (HZ) log vertical slider + value box
        val minFLog = log10(10.0)
        val maxFLog = log10(24000.0)
        val fFrac = ((log10(band.freq.coerceIn(10.0, 24000.0)) - minFLog) / (maxFLog - minFLog)).toFloat().coerceIn(0f, 1f)
        BandParamRow(
            label = "FREQ (HZ)",
            valueText = formatFreqInput(band.freq),
            fraction = fFrac,
            bipolar = false,
            enabled = true,
            accent = accent,
            onFractionChange = { f -> onChangeFreq(10.0.pow(minFLog + (maxFLog - minFLog) * f)) },
            onValueClick = onEditFreq
        )

        // Q log vertical slider + value box
        val minQLog = log10(0.1)
        val maxQLog = log10(16.0)
        val qFrac = ((log10(band.q.coerceIn(0.1, 16.0)) - minQLog) / (maxQLog - minQLog)).toFloat().coerceIn(0f, 1f)
        BandParamRow(
            label = "Q",
            valueText = String.format(Locale.US, "%.2f", band.q),
            fraction = qFrac,
            bipolar = false,
            enabled = true,
            accent = accent,
            onFractionChange = { f -> onChangeQ(10.0.pow(minQLog + (maxQLog - minQLog) * f)) },
            onValueClick = onEditQ
        )
    }
}

@Composable
private fun BandParamRow(
    label: String,
    valueText: String,
    fraction: Float,
    bipolar: Boolean,
    enabled: Boolean,
    accent: Color,
    onFractionChange: (Float) -> Unit,
    onValueClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .alpha(if (enabled) 1f else 0.35f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VerticalCapsuleSlider(
            fraction = fraction,
            bipolar = bipolar,
            enabled = enabled,
            accent = accent,
            onFractionChange = onFractionChange,
            modifier = Modifier.width(24.dp).fillMaxHeight()
        )
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TidoColors.TextDim, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x66080B14))
                    .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                    .clickable(enabled = enabled, onClick = onValueClick)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Text(
                    valueText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VerticalCapsuleSlider(
    fraction: Float,
    bipolar: Boolean,
    enabled: Boolean,
    accent: Color,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableIntStateOf(1) }
    val curCb by rememberUpdatedState(onFractionChange)
    val curEnabled by rememberUpdatedState(enabled)

    Box(
        modifier = modifier
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    if (curEnabled) {
                        val f = (1f - (pos.y / heightPx.toFloat())).coerceIn(0f, 1f)
                        curCb(f)
                    }
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    if (curEnabled) {
                        change.consume()
                        val f = (1f - (change.position.y / heightPx.toFloat())).coerceIn(0f, 1f)
                        curCb(f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val pad = 7f
            val usableH = (size.height - pad * 2f).coerceAtLeast(1f)
            val thumbY = pad + (1f - fraction.coerceIn(0f, 1f)) * usableH

            // Track background
            drawRoundRect(
                color = Color(0x3805070C),
                topLeft = Offset(cx - 5f, pad - 2f),
                size = Size(10f, usableH + 4f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                color = Color(0x22FFFFFF),
                topLeft = Offset(cx - 5f, pad - 2f),
                size = Size(10f, usableH + 4f),
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(width = 1f)
            )

            // Active fill
            val baseY = if (bipolar) pad + usableH * 0.5f else pad + usableH
            val topY = minOf(baseY, thumbY)
            val fillH = abs(baseY - thumbY).coerceAtLeast(1f)
            drawRoundRect(
                color = accent.copy(alpha = 0.85f),
                topLeft = Offset(cx - 3.5f, topY),
                size = Size(7f, fillH),
                cornerRadius = CornerRadius(3.5f, 3.5f)
            )

            // Thumb
            drawCircle(color = Color.White, radius = 6.5f, center = Offset(cx, thumbY))
        }
    }
}

@Composable
private fun PeqFreqRail(
    bands: List<PeqBand>,
    selectedBandIdx: Int,
    accent: Color,
    onSelectAndMove: (Int, Double) -> Unit
) {
    val minLog = log10(20.0)
    val maxLog = log10(20000.0)
    val curBands by rememberUpdatedState(bands)
    val curCb by rememberUpdatedState(onSelectAndMove)
    var activeDrag by remember { mutableIntStateOf(-1) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xA611151E))
            .border(0.8.dp, Color(0x1EFFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { pos ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        var best = -1
                        var bestDx = 42f
                        curBands.forEachIndexed { idx, b ->
                            val bx = (((log10(b.freq.coerceIn(20.0, 20000.0)) - minLog) / (maxLog - minLog)) * w).toFloat()
                            val d = abs(pos.x - bx)
                            if (d < bestDx) {
                                bestDx = d
                                best = idx
                            }
                        }
                        activeDrag = best
                    },
                    onDragEnd = { activeDrag = -1 },
                    onDragCancel = { activeDrag = -1 },
                    onHorizontalDrag = { change, _ ->
                        if (activeDrag in curBands.indices) {
                            change.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val frac = (change.position.x / w).coerceIn(0f, 1f)
                            val freq = 10.0.pow(minLog + (maxLog - minLog) * frac)
                            curCb(activeDrag, freq)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    var best = -1
                    var bestDx = 48f
                    curBands.forEachIndexed { idx, b ->
                        val bx = (((log10(b.freq.coerceIn(20.0, 20000.0)) - minLog) / (maxLog - minLog)) * w).toFloat()
                        val d = abs(pos.x - bx)
                        if (d < bestDx) {
                            bestDx = d
                            best = idx
                        }
                    }
                    if (best >= 0) curCb(best, curBands[best].freq)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f
            drawLine(
                color = Color(0x28FFFFFF),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            bands.forEachIndexed { idx, b ->
                val x = (((log10(b.freq.coerceIn(20.0, 20000.0)) - minLog) / (maxLog - minLog)) * size.width).toFloat()
                val sel = idx == selectedBandIdx
                if (sel) {
                    drawCircle(color = accent.copy(alpha = 0.28f), radius = 14f, center = Offset(x, midY))
                    drawCircle(color = Color.White, radius = 6.5f, center = Offset(x, midY))
                } else {
                    drawCircle(
                        color = if (b.on) accent.copy(alpha = 0.78f) else Color(0x40FFFFFF),
                        radius = 4f,
                        center = Offset(x, midY)
                    )
                }
            }
        }
    }
}

@Composable
private fun PeqPickerField(
    text: String,
    isEmpty: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x55080B14))
            .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (isEmpty) TidoColors.TextDim else Color.White,
            fontWeight = if (isEmpty) FontWeight.Normal else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(TidoIcons.ChevronDown, null, tint = TidoColors.TextMuted, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun SmallGlassButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0x1CFFFFFF))
            .border(0.9.dp, TidoColors.BorderGlass, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun SmallAccentButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(accent.copy(alpha = 0.28f))
            .border(0.9.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun SmallDangerButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0x28EF4444))
            .border(0.9.dp, Color(0x66EF4444), RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5), maxLines = 1)
    }
}

@Composable
private fun SimpleListPickerDialog(
    title: String,
    items: List<Pair<String, String>>,
    selectedValue: String,
    emptyText: String,
    accent: Color,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(TidoColors.SheetTop)
                .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Spacer(Modifier.height(10.dp))
            if (items.isEmpty()) {
                Text(emptyText, fontSize = 13.sp, color = TidoColors.TextMuted, modifier = Modifier.padding(vertical = 12.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items, key = { "pk_${it.first}" }) { (value, label) ->
                        val active = value == selectedValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent.copy(alpha = 0.22f) else Color(0x14FFFFFF))
                                .border(0.8.dp, if (active) accent.copy(alpha = 0.7f) else TidoColors.BorderSoft, RoundedCornerShape(10.dp))
                                .clickable { onPick(value) }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (active) Icon(TidoIcons.Check, null, tint = accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Tutup", color = TidoColors.TextMuted) }
            }
        }
    }
}

@Composable
private fun SavePresetNameDialog(
    initialName: String,
    accent: Color,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(TidoColors.SheetTop)
                .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text("Simpan Preset PEQ", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                placeholder = { Text("Contoh: TRN ST1 Harman") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = TidoColors.BorderGlass
                )
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Batal", color = TidoColors.TextMuted) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSave(name) },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) { Text("Simpan", color = TidoColors.BgDeep, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun NumberEditDialog(
    title: String,
    initialText: String,
    accent: Color,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(TidoColors.SheetTop)
                .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(12) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = TidoColors.BorderGlass
                )
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Batal", color = TidoColors.TextMuted) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onApply(text) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) { Text("Terapkan", color = TidoColors.BgDeep, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
