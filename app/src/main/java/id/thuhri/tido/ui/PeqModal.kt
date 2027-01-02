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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.ceil
import kotlin.math.exp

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
    if (ambient == null) return Color(0xFF2563EB)
    return Color(
        ambient.accentR.coerceIn(0, 255),
        ambient.accentG.coerceIn(0, 255),
        ambient.accentB.coerceIn(0, 255)
    )
}

fun fpAccentSoftColor(ambient: AmbientBackdrop?): Color {
    if (ambient == null) return Color(0xFF93C5FD)
    return Color(ambient.softArgb)
}

fun fpAccentFgColor(ambient: AmbientBackdrop?): Color {
    if (ambient == null) return Color.White
    return Color(ambient.fgArgb)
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
    val fMin = 20.0
    val fMax = minOf(20000.0, fs * 0.45)
    for (i in 0..180) {
        val f = fMin * (fMax / fMin).pow(i / 180.0)
        val d = responseDbAt(f, bqs, 0.0, fs)
        if (d > maxDb) maxDb = d
    }
    return if (maxDb > 0.0) (-ceil(maxDb * 10.0) / 10.0).coerceIn(-24.0, 0.0) else 0.0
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
    var hasPreamp = false
    val parsedBands = ArrayList<PeqBand>()
    val preampRx = Regex("""^\s*Preamp\s*:\s*([+-]?\d+(?:[.,]\d+)?)\s*dB""", RegexOption.IGNORE_CASE)
    val filterRx = Regex(
        """^\s*Filter(?:\s+\d+)?\s*:\s*(ON|OFF)\s+([A-Z0-9]+)\s+Fc\s+([\d.,]+)\s*Hz(?:\s+Gain\s+([+-]?\d+(?:[.,]\d+)?)\s*dB)?(?:\s+Q\s+([\d.,]+))?""",
        RegexOption.IGNORE_CASE
    )
    for (line in raw.lines()) {
        val t = line.trim()
        if (t.isNotEmpty() && !t.startsWith("#")) {
            val pm = preampRx.find(t)
            if (pm != null) {
                preamp = (pm.groupValues[1].replace(',', '.').toDoubleOrNull() ?: preamp).coerceIn(-24.0, 12.0)
                hasPreamp = true
            } else if (parsedBands.size < 32) {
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
                        val defQ = if (type == "LS" || type == "HS" || type == "HP" || type == "LP") 0.71 else 1.41
                        val q = (fm.groupValues[5].replace(',', '.').toDoubleOrNull() ?: defQ).coerceIn(0.1, 24.0)
                        parsedBands.add(PeqBand(on = on, type = type, freq = fc, gain = gn, q = q))
                    }
                }
            }
        }
    }
    if (parsedBands.isEmpty() && !hasPreamp) return null
    return base.copy(
        enabled = true,
        preampDb = preamp,
        bands = if (parsedBands.isNotEmpty()) parsedBands else base.bands
    )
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

@OptIn(ExperimentalFoundationApi::class)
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
    val portraitListState = rememberLazyListState()
    val landScrollState = rememberScrollState()
    val accentSoft = remember(ambient) { fpAccentSoftColor(ambient) }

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

    val spectrumRaw = remember { FloatArray(32) }
    val spectrumBuf = remember { FloatArray(32) }
    val spectrumPeakBuf = remember { FloatArray(32) }
    val spectrumHoldMs = remember { LongArray(32) }
    val spectrumPeakVel = remember { FloatArray(32) }
    val spectrumTarget = remember { FloatArray(32) }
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
            var lastDataMs = 0L
            var lastFrameMs = 0L
            var wasAlive = false
            while (visible) {
                val now = System.currentTimeMillis()
                val hasNew = SpectrumBridge.readInto(spectrumRaw)
                if (hasNew) {
                    for (i in 0 until 32) {
                        spectrumTarget[i] = spectrumRaw[i].coerceIn(0f, 1f)
                    }
                    lastDataMs = now
                }
                val stale = (now - lastDataMs) > 650L
                val dt = if (lastFrameMs > 0L) ((now - lastFrameMs) / 1000f).coerceIn(0.001f, 0.05f) else (1f / 60f)
                lastFrameMs = now
                val atk = 1f - exp(-dt / 0.032f)
                val rel = 1f - exp(-dt / 0.135f)
                var alive = !stale
                for (i in 0 until 32) {
                    val tgt = if (stale) 0f else spectrumTarget[i]
                    val cur = spectrumBuf[i]
                    val k = if (tgt > cur) atk else rel
                    var nxt = cur + (tgt - cur) * k
                    if (nxt < 0.002f && tgt == 0f) nxt = 0f
                    spectrumBuf[i] = nxt

                    var pk = spectrumPeakBuf[i]
                    if (nxt >= pk) {
                        pk = nxt
                        spectrumHoldMs[i] = now + 220L
                        spectrumPeakVel[i] = 0f
                    } else if (now >= spectrumHoldMs[i]) {
                        val vel = spectrumPeakVel[i] + 1.5f * dt
                        spectrumPeakVel[i] = vel
                        pk = (pk - vel * dt).coerceAtLeast(nxt)
                        if (pk < 0.002f && nxt == 0f) pk = 0f
                    }
                    spectrumPeakBuf[i] = pk
                    if (nxt > 0.002f || pk > 0.002f) alive = true
                }
                if (alive || hasNew || wasAlive) {
                    spectrumTick += 1
                    wasAlive = alive
                    delay(16L)
                } else {
                    lastFrameMs = 0L
                    delay(50L)
                }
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

            val uiCfg = LocalConfiguration.current
            val isLandscape = uiCfg.screenWidthDp > uiCfg.screenHeightDp && uiCfg.screenWidthDp >= 580
            val layoutDir = LocalLayoutDirection.current
            val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()

            val outerPadMod = if (isLandscape) {
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = safeInsets.calculateStartPadding(layoutDir).coerceAtLeast(12.dp),
                        end = safeInsets.calculateEndPadding(layoutDir).coerceAtLeast(12.dp),
                        top = safeInsets.calculateTopPadding().coerceAtLeast(6.dp),
                        bottom = safeInsets.calculateBottomPadding().coerceAtLeast(6.dp)
                    )
                    .imePadding()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = 6.dp,
                        end = 6.dp,
                        top = safeInsets.calculateTopPadding().coerceAtLeast(6.dp),
                        bottom = safeInsets.calculateBottomPadding().coerceAtLeast(6.dp)
                    )
                    .imePadding()
            }

            val cardShape = RoundedCornerShape(if (isLandscape) 16.dp else 18.dp)
            val cardMaxW = if (isLandscape) 1020.dp else 560.dp

            val renderPathCard: @Composable () -> Unit = {
                AudioPathInfoCard(
                    snap = pathSnap,
                    accent = accent,
                    accentSoft = accentSoft,
                    onCheckClick = {
                        pathSnap = parseAudioPathSnap(ctx)
                        devPresetChoice = pathSnap.boundPreset
                        showBanner("Status jalur audio diperbarui")
                    }
                )
            }

            val renderTogglesRow: @Composable (Boolean) -> Unit = { landscape ->
                val usbDisabled = pathSnap.sdkInt < 34 && !cfg.bitPerfectUsb
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PeqToggleCard(
                        title = "PEQ",
                        subtitle = if (cfg.enabled) "Aktif" else "Mati",
                        checked = cfg.enabled,
                        enabled = true,
                        accent = accent,
                        accentSoft = accentSoft,
                        compact = landscape,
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
                        accentSoft = accentSoft,
                        compact = landscape,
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
                        accentSoft = accentSoft,
                        compact = landscape,
                        modifier = Modifier.weight(1f)
                    ) {
                        val nextVal = !cfg.bitPerfectUsb
                        commitImmediate(cfg.copy(bitPerfectUsb = nextVal))
                        isDirty = true
                        showBanner(if (nextVal) "USB bit-perfect diaktifkan" else "USB bit-perfect dimatikan")
                    }
                }
            }

            val renderDriverCard: @Composable (Boolean) -> Unit = { landscape ->
                DriverOutputCard(
                    selectedMode = cfg.aaudioMode,
                    aaSupported = pathSnap.aaudioSupported,
                    accent = accent,
                    accentSoft = accentSoft,
                    landscape = landscape,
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
            }

            val renderVizBlock: @Composable (Dp, Boolean) -> Unit = { graphHeight, compact ->
                PeqResponseGraphCard(
                    cfg = cfg,
                    selectedBandIdx = selectedBandIdx,
                    spectrumBuf = spectrumBuf,
                    spectrumPeakBuf = spectrumPeakBuf,
                    spectrumTick = spectrumTick,
                    accent = accent,
                    accentSoft = accentSoft,
                    canvasHeight = graphHeight,
                    onSelectBand = { idx -> selectedBandIdx = idx },
                    onDragBand = { idx, newFreq, newGain ->
                        if (idx in cfg.bands.indices) {
                            val nextBands = cfg.bands.toMutableList()
                            val b = nextBands[idx]
                            val roundedGain = ((newGain * 10.0).roundToInt() / 10.0).coerceIn(-24.0, 24.0)
                            nextBands[idx] = b.copy(
                                freq = newFreq.coerceIn(10.0, 24000.0),
                                gain = if (b.type == "HP" || b.type == "LP") b.gain else roundedGain
                            )
                            stageUpdate(cfg.copy(bands = nextBands))
                        }
                    }
                )
                Spacer(Modifier.height(if (compact) 5.dp else 7.dp))
                PeqPreampRow(
                    preampDb = cfg.preampDb,
                    accent = accent,
                    accentSoft = accentSoft,
                    compact = compact,
                    onChange = { r -> stageUpdate(cfg.copy(preampDb = r)) },
                    onAutoClick = {
                        val fs = if (pathSnap.sampleRate > 0) pathSnap.sampleRate.toDouble() else 48000.0
                        val auto = computeAutoPreampDb(cfg.bands, fs)
                        commitImmediate(cfg.copy(preampDb = auto))
                        isDirty = true
                        showBanner("Preamp otomatis: ${formatDb(auto)} dB")
                    }
                )
            }

            val addBandAction: () -> Unit = {
                if (cfg.bands.size >= 24) {
                    showBanner("Maksimal 24 band", warn = true)
                } else {
                    val nextBands = cfg.bands + PeqBand(true, "PK", 1000.0, 0.0, 1.41)
                    commitImmediate(cfg.copy(bands = nextBands))
                    isDirty = true
                    selectedBandIdx = nextBands.lastIndex
                    scope.launch { bandListState.animateScrollToItem(nextBands.lastIndex) }
                }
            }

            val renderSubbar: @Composable (Boolean) -> Unit = { compact ->
                val activeCount = cfg.bands.count { it.on }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.22f))
                            .border(1.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(8.dp))
                            .clickable(onClick = addBandAction)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+ Band", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accentSoft, maxLines = 1)
                    }
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x0FFFFFFF))
                            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(8.dp))
                            .clickable {
                                val defBands = PeqConfig.defaultConfig().bands
                                commitImmediate(cfg.copy(preampDb = 0.0, bands = defBands))
                                curPreset = ""
                                isDirty = false
                                selectedBandIdx = 0
                                scope.launch { bandListState.animateScrollToItem(0) }
                                showBanner("Band & preamp di-reset ke flat (10 band)")
                            }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Reset Flat", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE2E8F0), maxLines = 1)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "$activeCount/${cfg.bands.size} band aktif",
                        fontSize = 10.5.sp,
                        color = Color(0xD994A3B8),
                        maxLines = 1
                    )
                }
            }

            val renderBandCarousel: @Composable (Dp, Dp, Dp, Dp, Dp, Boolean) -> Unit = { cardW, cardH, addW, cardGap, sidePad, compact ->
                LazyRow(
                    state = bandListState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cardGap),
                    contentPadding = PaddingValues(horizontal = sidePad, vertical = 2.dp)
                ) {
                    itemsIndexed(cfg.bands, key = { i, _ -> "peq_band_$i" }) { idx, band ->
                        PeqBandCard(
                            index = idx,
                            band = band,
                            selected = idx == selectedBandIdx,
                            canRemove = cfg.bands.size > 1,
                            accent = accent,
                            accentSoft = accentSoft,
                            cardWidth = cardW,
                            cardHeight = cardH,
                            compact = compact,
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
                                next[idx] = band.copy(gain = ((g * 10.0).roundToInt() / 10.0).coerceIn(-24.0, 24.0))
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
                    item(key = "peq_add_band") {
                        PeqAddBandCard(
                            width = addW,
                            height = cardH,
                            enabled = cfg.bands.size < 24,
                            accent = accent,
                            accentSoft = accentSoft,
                            compact = compact,
                            onClick = addBandAction
                        )
                    }
                }
            }

            val renderMiniNav: @Composable (Dp, Dp, Dp, Boolean) -> Unit = { cardW, addW, cardGap, compact ->
                PeqMiniMapNavigator(
                    listState = bandListState,
                    cfg = cfg,
                    sampleRate = if (pathSnap.sampleRate > 0) pathSnap.sampleRate.toDouble() else 48000.0,
                    cardWidth = cardW,
                    addCardWidth = addW,
                    cardGap = cardGap,
                    accent = accent,
                    compact = compact
                )
            }

            val renderBottomSections: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PeqSectionBox {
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
                    PeqSectionBox {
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
                    PeqSectionBox {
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
                }
            }

            BoxWithConstraints(
                modifier = outerPadMod,
                contentAlignment = if (isLandscape) Alignment.Center else Alignment.BottomCenter
            ) {
                val availH = maxHeight
                val cardMaxH = (availH * (if (isLandscape) 0.94f else 0.94f)).coerceAtLeast(260.dp)

                Column(
                    modifier = Modifier
                        .widthIn(max = cardMaxW)
                        .fillMaxWidth()
                        .heightIn(max = cardMaxH)
                        .clip(cardShape)
                        .background(Color(0xFF0B0E14))
                        .background(
                            Brush.verticalGradient(
                                0.00f to accent.copy(alpha = 0.16f),
                                0.34f to Color(0xF70D1118),
                                1.00f to Color(0xFF0B0E14)
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.26f), cardShape)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xA60B0E14))
                            .padding(
                                horizontal = if (isLandscape) 12.dp else 14.dp,
                                vertical = if (isLandscape) 6.dp else 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Parametric EQ & Audio Path",
                                fontSize = if (isLandscape) 13.5.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = when {
                                curPreset.isNotBlank() && isDirty -> "$curPreset • Diubah"
                                curPreset.isNotBlank() -> curPreset
                                else -> "Preset kustom"
                            }
                            Text(
                                sub,
                                fontSize = if (isLandscape) 9.5.sp else 10.5.sp,
                                color = Color(0x9EE2E8F0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x0FFFFFFF))
                                .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(8.dp))
                                .clickable(onClick = onClose)
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Tutup", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE2E8F0))
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x12FFFFFF)))

                    if (isLandscape) {
                        // Urutan landscape (M3): Main Split -> Toggles -> Driver -> Path -> Bottom Boxes
                        val rawGraphH = (cardMaxH - 152.dp).coerceIn(148.dp, 232.dp)
                        val bandCardH = (rawGraphH - 25.dp).coerceAtLeast(166.dp)
                        val graphH = bandCardH + 25.dp
                        val cardW = 118.dp
                        val addW = 76.dp
                        val cardGap = 6.dp

                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(landScrollState)
                                .padding(start = 12.dp, end = 12.dp, top = 7.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Kolom kiri: Grafik EQ + Spektrum + Preamp
                                Column(
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x7304060A))
                                        .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    renderVizBlock(graphH, true)
                                }
                                // Kolom kanan: Subbar + Carousel Band + Mini-Map
                                Column(
                                    modifier = Modifier.weight(0.56f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    renderSubbar(true)
                                    renderBandCarousel(cardW, bandCardH, addW, cardGap, 0.dp, true)
                                    renderMiniNav(cardW, addW, cardGap, true)
                                }
                            }
                            renderTogglesRow(true)
                            renderDriverCard(true)
                            renderPathCard()
                            renderBottomSections()
                        }
                    } else {
                        // Urutan portrait: Path -> Toggles -> Driver -> Sticky Viz+Preamp -> Subbar -> Bands -> Mini-Map -> Bottom Boxes
                        val cardW = 124.dp
                        val addW = 84.dp
                        val cardGap = 7.dp

                        LazyColumn(
                            state = portraitListState,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            item(key = "p_path") {
                                Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp)) {
                                    renderPathCard()
                                }
                            }
                            item(key = "p_toggles") {
                                Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp)) {
                                    renderTogglesRow(false)
                                }
                            }
                            item(key = "p_driver") {
                                Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp)) {
                                    renderDriverCard(false)
                                }
                            }
                            stickyHeader(key = "p_sticky_viz") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0C1017))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    renderVizBlock(138.dp, false)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x12FFFFFF)))
                            }
                            item(key = "p_subbar") {
                                Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 7.dp)) {
                                    renderSubbar(false)
                                }
                            }
                            item(key = "p_bands") {
                                renderBandCarousel(cardW, 232.dp, addW, cardGap, 14.dp, false)
                            }
                            item(key = "p_minimap") {
                                Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 10.dp)) {
                                    renderMiniNav(cardW, addW, cardGap, false)
                                }
                            }
                            item(key = "p_bottom") {
                                Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                                    renderBottomSections()
                                }
                            }
                        }
                    }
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
    accentSoft: Color,
    onCheckClick: () -> Unit
) {
    val pillLabel: String
    val pillDotColor: Color
    val pillBg: Color
    val pillBorder: Color
    val pillText: Color
    val isFallback = snap.aaudioStatus.contains("Fallback", ignoreCase = true) ||
        snap.aaudioStatus.contains("gagal", ignoreCase = true)

    when {
        snap.aaudioActive -> {
            val srTxt = if (snap.aaudioSampleRate > 0) "${snap.aaudioSampleRate / 1000} kHz" else ""
            pillLabel = listOf(snap.aaudioMode.ifBlank { "AAudio" }, srTxt, snap.aaudioFormat)
                .filter { it.isNotBlank() }.joinToString(" • ")
            pillDotColor = accentSoft
            pillBg = accent.copy(alpha = 0.20f)
            pillBorder = accent.copy(alpha = 0.55f)
            pillText = accentSoft
        }
        isFallback -> {
            pillLabel = snap.aaudioStatus
            pillDotColor = Color(0xFFFCD34D)
            pillBg = Color(0x26F59E0B)
            pillBorder = Color(0x66FBBF24)
            pillText = Color(0xFFFCD34D)
        }
        else -> {
            pillLabel = if (snap.aaudioStatus.isNotBlank()) snap.aaudioStatus else "Mixer Standar"
            pillDotColor = Color(0xFFCBD5E1)
            pillBg = Color(0x12FFFFFF)
            pillBorder = Color(0x1FFFFFFF)
            pillText = Color(0xFFCBD5E1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x8C04060A))
            .border(1.dp, Color(0x17FFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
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
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(pillDotColor))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        pillLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x0FFFFFFF))
                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(8.dp))
                    .clickable(onClick = onCheckClick)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Cek", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE2E8F0))
            }
        }
        Spacer(Modifier.height(6.dp))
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
    accentSoft: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.40f)
            .clip(RoundedCornerShape(if (compact) 10.dp else 11.dp))
            .background(if (checked) accent.copy(alpha = 0.20f) else Color(0x0BFFFFFF))
            .border(
                1.dp,
                if (checked) accent.copy(alpha = 0.62f) else Color(0x1AFFFFFF),
                RoundedCornerShape(if (compact) 10.dp else 11.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .drawBehind {
                    if (checked) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.00f to accent.copy(alpha = 0.65f),
                                0.55f to accent.copy(alpha = 0.22f),
                                1.00f to Color.Transparent,
                                radius = 9.dp.toPx()
                            ),
                            radius = 9.dp.toPx()
                        )
                    }
                }
                .clip(CircleShape)
                .background(if (checked) accent else Color(0x5994A3B8))
                .border(1.dp, if (checked) accentSoft else Color(0x38FFFFFF), CircleShape)
        )
        Spacer(Modifier.width(if (compact) 6.dp else 8.dp))
        Column {
            Text(
                title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (checked) Color(0xFFF8FAFC) else Color(0xD1E2E8F0),
                maxLines = 1
            )
            Text(
                subtitle,
                fontSize = 9.5.sp,
                color = if (checked) accentSoft else Color(0xD994A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DriverOutputCard(
    selectedMode: Int,
    aaSupported: Boolean,
    accent: Color,
    accentSoft: Color,
    landscape: Boolean = false,
    onSelectMode: (Int) -> Unit
) {
    val caption = when {
        !aaSupported && selectedMode > 0 -> "AAudio tidak didukung"
        selectedMode == 1 -> "Shared • Low-Latency (tanpa eksklusif)"
        selectedMode == 2 -> "Exclusive • MMAP ketat (tanpa fallback)"
        else -> "AudioTrack • Rekam layar aman"
    }
    val opts = listOf(
        Triple(0, "Standar", "AudioTrack"),
        Triple(1, "Shared", "AAudio Fast"),
        Triple(2, "Exclusive", "AAudio MMAP")
    )
    val renderSegs: @Composable (Modifier) -> Unit = { segMod ->
        Row(modifier = segMod, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((mode, top, sub) in opts) {
                val active = selectedMode == mode
                val enabled = mode == 0 || aaSupported || active
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 36.dp)
                        .alpha(if (enabled) 1f else 0.38f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) accent.copy(alpha = 0.22f) else Color(0x0AFFFFFF))
                        .border(
                            1.dp,
                            if (active) accent.copy(alpha = 0.64f) else Color(0x1AFFFFFF),
                            RoundedCornerShape(9.dp)
                        )
                        .clickable(enabled = enabled) { if (!active) onSelectMode(mode) }
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                ) {
                    Text(
                        top,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color(0xFFF8FAFC) else Color(0xD1E2E8F0),
                        maxLines = 1
                    )
                    Text(
                        sub,
                        fontSize = 9.sp,
                        color = if (active) accentSoft else Color(0xDB94A3B8),
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (landscape) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0x7504060A))
                .border(1.dp, Color(0x16FFFFFF), RoundedCornerShape(11.dp))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.width(136.dp)) {
                Text("Driver Output", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xDBE2E8F0), maxLines = 1)
                Spacer(Modifier.height(1.dp))
                Text(
                    caption,
                    fontSize = 9.5.sp,
                    color = Color(0xE094A3B8),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            renderSegs(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0x7504060A))
                .border(1.dp, Color(0x16FFFFFF), RoundedCornerShape(11.dp))
                .padding(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Driver Output", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xDBE2E8F0))
                Spacer(Modifier.width(8.dp))
                Text(
                    caption,
                    fontSize = 9.5.sp,
                    color = Color(0xE094A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            renderSegs(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PeqResponseGraphCard(
    cfg: PeqConfig,
    selectedBandIdx: Int,
    spectrumBuf: FloatArray,
    spectrumPeakBuf: FloatArray,
    spectrumTick: Int,
    accent: Color,
    accentSoft: Color,
    canvasHeight: Dp = 138.dp,
    onSelectBand: (Int) -> Unit,
    onDragBand: (Int, Double, Double) -> Unit
) {
    val minFreq = 20.0
    val maxFreq = 20000.0
    val minLog = log10(minFreq)
    val maxLog = log10(maxFreq)
    val dbMax = 18.0

    val curCfg by rememberUpdatedState(cfg)
    val curOnSelect by rememberUpdatedState(onSelectBand)
    val curOnDrag by rememberUpdatedState(onDragBand)

    var draggingIdx by remember { mutableIntStateOf(-1) }
    val biquads = remember(cfg.bands) { cfg.bands.mapNotNull { buildBiquad(it) } }
    val freqTicks = listOf(30.0 to "30", 60.0 to "60", 125.0 to "125", 250.0 to "250", 500.0 to "500", 1000.0 to "1k", 2000.0 to "2k", 5000.0 to "5k", 10000.0 to "10k")
    val dbTicks = listOf(12, 6, 0, -6, -12)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(canvasHeight)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFF06080D))
            .border(1.dp, accent.copy(alpha = 0.20f), RoundedCornerShape(11.dp))
    ) {
        val padL = 29.dp
        val padR = 9.dp
        val padT = 9.dp
        val padB = 18.dp

        // Sumbu Y (selaras persis dgn garis dB)
        Layout(
            content = {
                dbTicks.forEach { d ->
                    Text(
                        if (d > 0) "+$d" else "$d",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (d == 0) Color(0xE0F1F5F9) else Color(0x9ECBD5E1),
                        maxLines = 1
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = padT, bottom = padB)
                .width(padL - 5.dp)
                .fillMaxHeight()
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
            val h = constraints.maxHeight.toFloat()
            val innerH = (h / 2f - 4.dp.toPx()).coerceAtLeast(1f)
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeables.forEachIndexed { idx, p ->
                    val d = dbTicks[idx].toDouble()
                    val y = (h / 2f - (d / dbMax).toFloat() * innerH)
                    p.placeRelative(
                        x = (constraints.maxWidth - p.width).coerceAtLeast(0),
                        y = (y - p.height / 2f).roundToInt().coerceIn(0, (constraints.maxHeight - p.height).coerceAtLeast(0))
                    )
                }
            }
        }

        // Area plot interaktif + spektrum + kurva
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = padL, end = padR, top = padT, bottom = padB)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val innerH = (h / 2f - 4.dp.toPx()).coerceAtLeast(1f)
                            var best = -1
                            var bestDist = 52f
                            curCfg.bands.forEachIndexed { idx, b ->
                                val nx = (((log10(b.freq.coerceIn(minFreq, maxFreq)) - minLog) / (maxLog - minLog)) * w).toFloat()
                                val g = if (b.type == "HP" || b.type == "LP") 0.0 else b.gain.coerceIn(-dbMax, dbMax)
                                val ny = h / 2f - (g / dbMax).toFloat() * innerH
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
                                val innerH = (h / 2f - 4.dp.toPx()).coerceAtLeast(1f)
                                val fracX = (change.position.x / w).coerceIn(0f, 1f)
                                val freq = 10.0.pow(minLog + (maxLog - minLog) * fracX)
                                val gain = (((h / 2f - change.position.y) / innerH) * dbMax).coerceIn(-24.0, 24.0)
                                curOnDrag(draggingIdx, freq, gain)
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val innerH = (h / 2f - 4.dp.toPx()).coerceAtLeast(1f)
                val yOf: (Double) -> Float = { d -> h / 2f - (d.coerceIn(-dbMax, dbMax) / dbMax).toFloat() * innerH }
                val xOf: (Double) -> Float = { f -> (((log10(f.coerceIn(minFreq, maxFreq)) - minLog) / (maxLog - minLog)) * w).toFloat() }
                val y0 = yOf(0.0)

                // Garis frekuensi vertikal
                for ((hz, _) in freqTicks) {
                    val x = xOf(hz)
                    drawLine(color = Color(0x0FFFFFFF), start = Offset(x, 0f), end = Offset(x, h), strokeWidth = 1f)
                }
                // Garis dB horizontal
                for (d in dbTicks) {
                    val y = yOf(d.toDouble())
                    drawLine(
                        color = if (d == 0) Color(0x38FFFFFF) else Color(0x0FFFFFFF),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                // Spektrum live di belakang kurva (match _drawTidoSpectrumBars isEqBg=true)
                clipRect(left = 0f, top = 0f, right = w, bottom = h) {
                    if (spectrumTick >= 0) {
                        val bands = spectrumBuf.size
                        val eqGap = 2.dp.toPx()
                        val eqBw = ((w - eqGap * (bands - 1)) / bands).coerceAtLeast(2f)
                        val eqBaseY = (h - 10.dp.toPx()).coerceAtLeast(10f)
                        val eqUsableH = (h - 12.dp.toPx()).coerceAtLeast(10f)
                        val capH = 1.8.dp.toPx()
                        val barGrad = Brush.verticalGradient(
                            colors = listOf(accentSoft.copy(alpha = 0.40f), accent.copy(alpha = 0.40f)),
                            startY = (eqBaseY - eqUsableH).coerceAtLeast(0f),
                            endY = eqBaseY
                        )
                        for (i in 0 until bands) {
                            val ev = spectrumBuf[i].coerceIn(0f, 1f)
                            val ebh = ev * eqUsableH
                            val ex = i * (eqBw + eqGap)
                            if (ebh > 0.6f) {
                                drawRoundRect(
                                    brush = barGrad,
                                    topLeft = Offset(ex, eqBaseY - ebh),
                                    size = Size(eqBw, ebh),
                                    cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx())
                                )
                            }
                            val epv = spectrumPeakBuf[i].coerceIn(0f, 1f)
                            if (epv > 0.03f) {
                                val py = (eqBaseY - epv * eqUsableH - capH).coerceAtLeast(0f)
                                drawRect(
                                    color = Color(0xA6FFFFFF),
                                    topLeft = Offset(ex, py),
                                    size = Size(eqBw, capH)
                                )
                            }
                        }
                    }

                    // Kurva respons biquad (160 titik log)
                    val steps = 160
                    val curvePath = Path()
                    val fillPath = Path()
                    for (i in 0..steps) {
                        val frac = i / steps.toFloat()
                        val f = minFreq * (maxFreq / minFreq).pow(frac.toDouble())
                        val x = xOf(f)
                        val y = yOf(responseDbAt(f, biquads, cfg.preampDb))
                        if (i == 0) {
                            curvePath.moveTo(x, y)
                            fillPath.moveTo(x, y0)
                            fillPath.lineTo(x, y)
                        } else {
                            curvePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(w, y0)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        color = if (cfg.enabled) accent.copy(alpha = 0.16f) else Color(0x1494A3B8)
                    )
                    drawPath(
                        path = curvePath,
                        color = if (cfg.enabled) accent else Color(0xB394A3B8),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Titik kontrol band halus agar tetap bisa di-drag langsung
                    cfg.bands.forEachIndexed { idx, b ->
                        val bx = xOf(b.freq)
                        val g = if (b.type == "HP" || b.type == "LP") 0.0 else b.gain
                        val by = yOf(g).coerceIn(4.dp.toPx(), (h - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                        val isDrag = idx == draggingIdx
                        val isSel = idx == selectedBandIdx
                        if (isDrag) {
                            drawCircle(accent.copy(alpha = 0.36f), radius = 10.dp.toPx(), center = Offset(bx, by))
                            drawCircle(Color.White, radius = 4.6.dp.toPx(), center = Offset(bx, by))
                        } else if (isSel && b.on) {
                            drawCircle(accent.copy(alpha = 0.28f), radius = 7.dp.toPx(), center = Offset(bx, by))
                            drawCircle(accentSoft.copy(alpha = 0.90f), radius = 3.2.dp.toPx(), center = Offset(bx, by))
                        } else {
                            drawCircle(
                                color = if (b.on) accentSoft.copy(alpha = 0.38f) else Color(0x3894A3B8),
                                radius = 2.3.dp.toPx(),
                                center = Offset(bx, by)
                            )
                        }
                    }
                }
            }

            if (draggingIdx in cfg.bands.indices) {
                val b = cfg.bands[draggingIdx]
                val gLbl = if (b.type == "HP" || b.type == "LP") b.type else "${formatDb(b.gain)} dB"
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xD80A0E16))
                        .border(0.8.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "#${draggingIdx + 1} ${b.type} • ${formatFreqShort(b.freq)} Hz • $gLbl",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Sumbu X (logaritmik tepat di bawah garis grid)
        Layout(
            content = {
                freqTicks.forEach { (_, lbl) ->
                    Text(
                        lbl,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xADCBD5E1),
                        maxLines = 1
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = padL, end = padR, bottom = 3.dp)
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
            val h = placeables.maxOfOrNull { it.height } ?: 0
            val w = constraints.maxWidth.toFloat()
            layout(constraints.maxWidth, h) {
                placeables.forEachIndexed { idx, p ->
                    val hz = freqTicks[idx].first
                    val fx = ((log10(hz) - minLog) / (maxLog - minLog)).toFloat() * w
                    p.placeRelative(
                        x = (fx - p.width / 2f).roundToInt().coerceIn(0, (constraints.maxWidth - p.width).coerceAtLeast(0)),
                        y = (h - p.height) / 2
                    )
                }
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
    accentSoft: Color,
    cardWidth: Dp = 124.dp,
    cardHeight: Dp = 232.dp,
    compact: Boolean = false,
    onSelect: () -> Unit,
    onToggleOn: () -> Unit,
    onChangeType: (String) -> Unit,
    onChangeGain: (Double) -> Unit,
    onEditGain: () -> Unit,
    onEditFreq: () -> Unit,
    onEditQ: () -> Unit,
    onRemove: () -> Unit
) {
    var typeMenuOpen by remember { mutableStateOf(false) }
    val isPassFilter = band.type == "HP" || band.type == "LP"
    val corner = if (compact) 12.dp else 13.dp
    val borderCol = when {
        selected && band.on -> accent.copy(alpha = 0.68f)
        band.on -> accent.copy(alpha = 0.24f)
        else -> Color(0x18FFFFFF)
    }

    Column(
        modifier = Modifier
            .size(width = cardWidth, height = cardHeight)
            .alpha(if (band.on) 1f else 0.50f)
            .clip(RoundedCornerShape(corner))
            .background(Color(0xFF0E131D))
            .background(
                Brush.verticalGradient(
                    0.00f to accent.copy(alpha = if (band.on) 0.11f else 0.04f),
                    0.45f to Color(0x0BFFFFFF),
                    1.00f to Color(0x08FFFFFF)
                )
            )
            .border(width = if (selected && band.on) 1.2.dp else 1.dp, color = borderCol, shape = RoundedCornerShape(corner))
            .clickable(onClick = onSelect)
            .padding(
                horizontal = if (compact) 7.dp else 8.dp,
                vertical = if (compact) 6.dp else 7.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        // Header kartu: checkbox + #N + tombol hapus kotak
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (band.on) accent else Color.Transparent)
                    .border(1.3.dp, if (band.on) accent else Color(0x8094A3B8), RoundedCornerShape(4.dp))
                    .clickable(onClick = onToggleOn),
                contentAlignment = Alignment.Center
            ) {
                if (band.on) {
                    Icon(TidoIcons.Check, null, tint = Color(0xFF06080D), modifier = Modifier.size(11.dp))
                }
            }
            Text(
                "#${index + 1}",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xC7CBD5E1),
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            if (canRemove) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 20.dp else 22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0x0DFFFFFF))
                        .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(7.dp))
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TidoIcons.Close, "Hapus band", tint = Color(0xB8E2E8F0), modifier = Modifier.size(11.dp))
                }
            }
        }

        // Dropdown tipe filter
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 24.dp else 26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x9904060A))
                    .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(8.dp))
                    .clickable { typeMenuOpen = true }
                    .padding(horizontal = if (compact) 7.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    band.type,
                    fontSize = if (compact) 10.5.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Icon(TidoIcons.ChevronDown, null, tint = Color(0xA6F1F5F9), modifier = Modifier.size(13.dp))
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

        // Body: 1 fader vertikal GAIN di kiri + kolom GAIN / FREQ (HZ) / Q di kanan
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PeqVerticalGainFader(
                gainDb = band.gain,
                enabled = !isPassFilter,
                accent = accent,
                compact = compact,
                onGainChange = onChangeGain,
                modifier = Modifier
                    .width(if (compact) 32.dp else 34.dp)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isPassFilter, onClick = onEditGain),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text("GAIN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xD194A3B8), maxLines = 1)
                    Text(
                        if (isPassFilter) "—" else "${formatDb(band.gain)} dB",
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPassFilter) Color(0x9994A3B8) else accentSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("FREQ (HZ)", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xD194A3B8), maxLines = 1)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 24.dp else 27.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x9E04060A))
                            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(8.dp))
                            .clickable(onClick = onEditFreq)
                            .padding(horizontal = if (compact) 5.dp else 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            formatFreqInput(band.freq),
                            fontSize = if (compact) 11.sp else 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF1F5F9),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Q", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xD194A3B8), maxLines = 1)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 24.dp else 27.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x9E04060A))
                            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(8.dp))
                            .clickable(onClick = onEditQ)
                            .padding(horizontal = if (compact) 5.dp else 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            String.format(Locale.US, "%.2f", band.q),
                            fontSize = if (compact) 11.sp else 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF1F5F9),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeqSectionBox(
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun PeqPreampRow(
    preampDb: Double,
    accent: Color,
    accentSoft: Color,
    compact: Boolean,
    onChange: (Double) -> Unit,
    onAutoClick: () -> Unit
) {
    val minDb = -24f
    val maxDb = 12f
    val span = maxDb - minDb
    val zeroFrac = (0f - minDb) / span
    val curFrac = ((preampDb.toFloat().coerceIn(minDb, maxDb) - minDb) / span).coerceIn(0f, 1f)
    var trackW by remember { mutableIntStateOf(1) }
    val curOnChange by rememberUpdatedState(onChange)

    val applyX: (Float) -> Unit = { x ->
        val f = (x / trackW.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
        val raw = minDb + f * span
        val rounded = ((raw * 10f).roundToInt() / 10.0).coerceIn(-24.0, 12.0)
        curOnChange(rounded)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        Row(modifier = Modifier.widthIn(min = if (compact) 86.dp else 98.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Preamp: ", fontSize = if (compact) 11.sp else 11.5.sp, color = Color(0xD1E2E8F0), maxLines = 1)
            Text(
                "${formatDb(preampDb)} dB",
                fontSize = if (compact) 11.sp else 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = accentSoft,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .onSizeChanged { trackW = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures { pos -> applyX(pos.x) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        applyX(change.position.x)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                val padX = 8.dp.toPx()
                val usableW = (w - padX * 2f).coerceAtLeast(1f)
                val cy = h / 2f
                val trackH = 5.dp.toPx()
                val ty = cy - trackH / 2f
                val zx = padX + zeroFrac * usableW
                val tx = padX + curFrac * usableW

                drawRoundRect(
                    color = Color(0x1FFFFFFF),
                    topLeft = Offset(padX, ty),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                val left = minOf(zx, tx)
                val segW = abs(tx - zx)
                if (segW > 0.5f) {
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(left, ty),
                        size = Size(segW, trackH),
                        cornerRadius = CornerRadius(trackH, trackH)
                    )
                }
                // Tanda 0 dB
                drawRect(
                    color = Color(0x73FFFFFF),
                    topLeft = Offset(zx - 0.75.dp.toPx(), cy - 5.dp.toPx()),
                    size = Size(1.5.dp.toPx(), 10.dp.toPx())
                )
                // Thumb putih + ring aksen
                drawCircle(color = accent.copy(alpha = 0.24f), radius = 10.dp.toPx(), center = Offset(tx, cy))
                drawCircle(color = Color(0xFFF8FAFC), radius = 7.dp.toPx(), center = Offset(tx, cy))
                drawCircle(
                    color = accent,
                    radius = 7.dp.toPx(),
                    center = Offset(tx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x0FFFFFFF))
                .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(8.dp))
                .clickable(onClick = onAutoClick)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Auto", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE2E8F0), maxLines = 1)
        }
    }
}

@Composable
private fun PeqVerticalGainFader(
    gainDb: Double,
    enabled: Boolean,
    accent: Color,
    compact: Boolean,
    onGainChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxH by remember { mutableIntStateOf(1) }
    val curEnabled by rememberUpdatedState(enabled)
    val curCb by rememberUpdatedState(onGainChange)
    val padDp = if (compact) 9.dp else 11.dp
    val density = LocalDensity.current
    val padPx = with(density) { padDp.toPx() }
    val t = ((gainDb + 18.0) / 36.0).toFloat().coerceIn(0f, 1f)

    val applyY: (Float) -> Unit = { y ->
        if (curEnabled) {
            val usable = (boxH.toFloat() - padPx * 2f).coerceAtLeast(1f)
            val frac = (1f - ((y - padPx) / usable)).coerceIn(0f, 1f)
            curCb(frac * 36.0 - 18.0)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 9.dp else 10.dp))
            .background(Color(0x6B04060A))
            .border(1.dp, Color(0x12FFFFFF), RoundedCornerShape(if (compact) 9.dp else 10.dp))
            .onSizeChanged { boxH = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { pos -> applyY(pos.y) }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    if (curEnabled) {
                        change.consume()
                        applyY(change.position.y)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (!enabled) {
            Text(
                "NO GAIN",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xB894A3B8),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth(unbounded = true)
                    .rotate(-90f)
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pad = padDp.toPx()
                val usableH = (size.height - pad * 2f).coerceAtLeast(1f)
                val railW = 5.dp.toPx()
                val midY = pad + usableH * 0.5f
                val thumbY = pad + (1f - t) * usableH

                // Rail latar
                drawRoundRect(
                    color = Color(0x24FFFFFF),
                    topLeft = Offset(cx - railW / 2f, pad),
                    size = Size(railW, usableH),
                    cornerRadius = CornerRadius(railW, railW)
                )
                // Garis tengah 0 dB
                drawRoundRect(
                    color = Color(0x73FFFFFF),
                    topLeft = Offset(cx - 7.dp.toPx(), midY - 0.75.dp.toPx()),
                    size = Size(14.dp.toPx(), 1.5.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
                // Fill aktif dari 0 dB ke thumb
                val topY = minOf(midY, thumbY)
                val fillH = abs(midY - thumbY)
                if (fillH > 0.5f) {
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - railW / 2f, topY),
                        size = Size(railW, fillH),
                        cornerRadius = CornerRadius(railW, railW)
                    )
                }
                // Thumb bulat putih + ring aksen
                drawCircle(color = accent.copy(alpha = 0.26f), radius = 10.dp.toPx(), center = Offset(cx, thumbY))
                drawCircle(color = Color(0xFFF8FAFC), radius = 8.dp.toPx(), center = Offset(cx, thumbY))
                drawCircle(
                    color = accent,
                    radius = 8.dp.toPx(),
                    center = Offset(cx, thumbY),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun PeqAddBandCard(
    width: Dp,
    height: Dp,
    enabled: Boolean,
    accent: Color,
    accentSoft: Color,
    compact: Boolean,
    onClick: () -> Unit
) {
    val corner = if (compact) 12.dp else 13.dp
    Column(
        modifier = Modifier
            .size(width = width, height = height)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(corner))
            .background(Color(0x06FFFFFF))
            .drawBehind {
                val r = corner.toPx()
                drawRoundRect(
                    color = accent.copy(alpha = 0.35f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                )
            }
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.20f))
                .border(1.dp, accent.copy(alpha = 0.50f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accentSoft)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (enabled) "Tambah\nBand" else "Maks\n24 Band",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accentSoft,
            textAlign = TextAlign.Center,
            lineHeight = 13.5.sp
        )
    }
}

@Composable
private fun PeqMiniMapNavigator(
    listState: androidx.compose.foundation.lazy.LazyListState,
    cfg: PeqConfig,
    sampleRate: Double,
    cardWidth: Dp,
    addCardWidth: Dp,
    cardGap: Dp,
    accent: Color,
    compact: Boolean
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val navH = if (compact) 32.dp else 38.dp
    val stepW = if (compact) 26.dp else 28.dp
    val cardWPx = with(density) { cardWidth.toPx() }
    val addWPx = with(density) { addCardWidth.toPx() }
    val gapPx = with(density) { cardGap.toPx() }
    val unitPx = (cardWPx + gapPx).coerceAtLeast(1f)

    val info = listState.layoutInfo
    val n = cfg.bands.size
    val totalContentPx = (n * (cardWPx + gapPx) + addWPx + info.beforeContentPadding + info.afterContentPadding).coerceAtLeast(1f)
    val viewportPx = (info.viewportEndOffset - info.viewportStartOffset).toFloat().coerceAtLeast(1f)
    val maxScrollPx = (totalContentPx - viewportPx).coerceAtLeast(0f)
    val curScrollPx = (listState.firstVisibleItemIndex * unitPx + listState.firstVisibleItemScrollOffset).coerceIn(0f, maxScrollPx)
    val visibleFrac = (viewportPx / totalContentPx).coerceIn(0.14f, 1f)
    val scrollFrac = if (maxScrollPx <= 1f) 0f else (curScrollPx / maxScrollPx).coerceIn(0f, 1f)
    val isFull = maxScrollPx <= 1f

    val canPrev = !isFull && curScrollPx > 2f
    val canNext = !isFull && curScrollPx < maxScrollPx - 2f

    var trackWPx by remember { mutableIntStateOf(1) }
    var scrubbing by remember { mutableStateOf(false) }
    var dragOff by remember { mutableFloatStateOf(0f) }

    val maxThumbPx = trackWPx.toFloat().coerceAtLeast(1f)
    val minThumbPx = minOf(with(density) { 40.dp.toPx() }, maxThumbPx)
    val thumbWPx = (trackWPx * visibleFrac).coerceIn(minThumbPx, maxThumbPx)
    val maxTx = (trackWPx - thumbWPx).coerceAtLeast(0f)
    val thumbTx = if (isFull) 0f else scrollFrac * maxTx

    val curMaxScroll by rememberUpdatedState(maxScrollPx)
    val curMaxTx by rememberUpdatedState(maxTx)
    val curThumbW by rememberUpdatedState(thumbWPx)
    val curThumbTx by rememberUpdatedState(thumbTx)
    val curUnitPx by rememberUpdatedState(unitPx)
    val curMaxIdx by rememberUpdatedState(n)

    val biquads = remember(cfg.bands, sampleRate) { cfg.bands.mapNotNull { buildBiquad(it, sampleRate) } }

    val scrollToPx: (Float, Boolean) -> Unit = { targetPx, animate ->
        val clamped = targetPx.coerceIn(0f, curMaxScroll)
        val tIdx = (clamped / curUnitPx).toInt().coerceIn(0, curMaxIdx)
        val tOff = (clamped - tIdx * curUnitPx).roundToInt().coerceAtLeast(0)
        scope.launch {
            if (animate) listState.animateScrollToItem(tIdx, tOff) else listState.scrollToItem(tIdx, tOff)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = stepW, height = navH)
                .alpha(if (canPrev) 1f else 0.30f)
                .clip(RoundedCornerShape(if (compact) 9.dp else 10.dp))
                .background(Color(0x0EFFFFFF))
                .border(1.dp, Color(0x1CFFFFFF), RoundedCornerShape(if (compact) 9.dp else 10.dp))
                .clickable(enabled = canPrev) {
                    val step = maxOf(unitPx, viewportPx * 0.65f)
                    scrollToPx(curScrollPx - step, true)
                },
            contentAlignment = Alignment.Center
        ) {
            Text("‹", fontSize = if (compact) 16.sp else 18.sp, color = Color(0xFFE2E8F0))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(navH)
                .clip(RoundedCornerShape(if (compact) 10.dp else 11.dp))
                .background(Color(0xFF06080D))
                .border(
                    1.dp,
                    if (scrubbing) accent.copy(alpha = 0.58f) else accent.copy(alpha = 0.26f),
                    RoundedCornerShape(if (compact) 10.dp else 11.dp)
                )
                .onSizeChanged { trackWPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        if (curMaxScroll > 1f && curMaxTx > 0f) {
                            val tx = (pos.x - curThumbW / 2f).coerceIn(0f, curMaxTx)
                            scrollToPx((tx / curMaxTx) * curMaxScroll, false)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { pos ->
                            if (curMaxScroll > 1f) {
                                scrubbing = true
                                dragOff = if (pos.x >= curThumbTx && pos.x <= curThumbTx + curThumbW) {
                                    pos.x - curThumbTx
                                } else {
                                    curThumbW / 2f
                                }
                            }
                        },
                        onDragEnd = { scrubbing = false },
                        onDragCancel = { scrubbing = false },
                        onHorizontalDrag = { change, _ ->
                            if (curMaxScroll > 1f && curMaxTx > 0f) {
                                change.consume()
                                val tx = (change.position.x - dragOff).coerceIn(0f, curMaxTx)
                                scrollToPx((tx / curMaxTx) * curMaxScroll, false)
                            }
                        }
                    )
                }
        ) {
            // Mini-map canvas: garis 0 dB + bar & dot band + kurva respons
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h / 2f
                drawLine(Color(0x24FFFFFF), Offset(0f, midY), Offset(w, midY), strokeWidth = 1f)

                val denom = totalContentPx.coerceAtLeast(1f)
                val startPad = info.beforeContentPadding.toFloat()
                for (i in 0 until cfg.bands.size) {
                    val b = cfg.bands[i]
                    val cx = ((startPad + i * unitPx + cardWPx / 2f) / denom) * w
                    val bw = ((cardWPx / denom) * w * 0.55f).coerceIn(4.dp.toPx(), 18.dp.toPx())
                    val g = if (b.type == "HP" || b.type == "LP") 0.0 else b.gain.coerceIn(-18.0, 18.0)
                    val bh = ((abs(g) / 18.0) * (midY - 5.dp.toPx())).toFloat()
                    if (bh > 1f) {
                        val topY = if (g >= 0.0) midY - bh else midY
                        drawRect(
                            color = if (b.on) accent.copy(alpha = 0.32f) else Color(0x2E94A3B8),
                            topLeft = Offset(cx - bw / 2f, topY),
                            size = Size(bw, bh)
                        )
                    }
                    val dotY = (midY - (g / 18.0) * (midY - 6.dp.toPx())).toFloat()
                    drawCircle(
                        color = if (b.on) accent.copy(alpha = 0.85f) else Color(0x7394A3B8),
                        radius = 2.2.dp.toPx(),
                        center = Offset(cx, dotY)
                    )
                }

                // Kurva respons mini
                val steps = 80
                val fMin = 20.0
                val fMax = 20000.0
                val dbMax = 18.0
                val path = Path()
                for (k in 0..steps) {
                    val f = fMin * (fMax / fMin).pow(k / steps.toDouble())
                    val x = (k / steps.toFloat()) * w
                    val d = responseDbAt(f, biquads, cfg.preampDb, sampleRate).coerceIn(-dbMax, dbMax)
                    val y = midY - ((d / dbMax).toFloat() * (midY - 5.dp.toPx()))
                    if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = if (cfg.enabled) accent.copy(alpha = 0.72f) else Color(0x6E94A3B8),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Viewport thumb dgn grip '||'
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbTx.roundToInt(), 0) }
                    .padding(vertical = 2.dp)
                    .fillMaxHeight()
                    .width(with(density) { thumbWPx.toDp() })
                    .alpha(if (isFull) 0.35f else 1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.5.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(modifier = Modifier.size(width = 2.dp, height = 14.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x8CFFFFFF)))
                    Box(modifier = Modifier.size(width = 2.dp, height = 14.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x8CFFFFFF)))
                }
            }
        }

        Box(
            modifier = Modifier
                .size(width = stepW, height = navH)
                .alpha(if (canNext) 1f else 0.30f)
                .clip(RoundedCornerShape(if (compact) 9.dp else 10.dp))
                .background(Color(0x0EFFFFFF))
                .border(1.dp, Color(0x1CFFFFFF), RoundedCornerShape(if (compact) 9.dp else 10.dp))
                .clickable(enabled = canNext) {
                    val step = maxOf(unitPx, viewportPx * 0.65f)
                    scrollToPx(curScrollPx + step, true)
                },
            contentAlignment = Alignment.Center
        ) {
            Text("›", fontSize = if (compact) 16.sp else 18.sp, color = Color(0xFFE2E8F0))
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
