package id.thuhri.tido

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.*

@OptIn(UnstableApi::class)
class ParametricEqProcessor(
    private val onFormatChanged: ((Int, Int, Int) -> Unit)? = null
) : BaseAudioProcessor() {

    private class Biquad(val b0: Double, val b1: Double, val b2: Double, val a1: Double, val a2: Double)

    @Volatile private var pendingCfg: PeqConfig = PeqConfig.defaultConfig()
    private val cfgVersion = AtomicLong(0L)
    private var appliedVersion = -1L
    private var activeEnabled = false
    private var activeLimiter = true
    private var preampLin = 1.0
    private var filters = emptyArray<Biquad>()
    private var z1 = emptyArray<DoubleArray>()
    private var z2 = emptyArray<DoubleArray>()
    private var curSr = 0
    private var curCh = 0
    private var curEnc = C.ENCODING_INVALID
    private var loggedQueueInput = false

    fun updateConfig(cfg: PeqConfig) {
        pendingCfg = cfg
        cfgVersion.incrementAndGet()
    }

    override fun onConfigure(fmt: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val ok = fmt.encoding == C.ENCODING_PCM_16BIT || fmt.encoding == C.ENCODING_PCM_24BIT ||
            fmt.encoding == C.ENCODING_PCM_32BIT || fmt.encoding == C.ENCODING_PCM_FLOAT
        if (!ok || fmt.channelCount <= 0 || fmt.sampleRate <= 0) return AudioProcessor.AudioFormat.NOT_SET
        curSr = fmt.sampleRate; curCh = fmt.channelCount; curEnc = fmt.encoding
        appliedVersion = -1L
        syncIfNeeded()
        android.util.Log.d("TIDO_SPEC", "onConfigure sr=$curSr ch=$curCh enc=$curEnc")
        onFormatChanged?.invoke(curSr, curCh, curEnc)
        return fmt
    }

    private fun syncIfNeeded() {
        val v = cfgVersion.get()
        if (v == appliedVersion || curSr <= 0 || curCh <= 0) return
        val cfg = pendingCfg
        appliedVersion = v
        activeEnabled = cfg.enabled
        activeLimiter = cfg.limiter
        preampLin = if (cfg.preampDb == 0.0) 1.0 else 10.0.pow(cfg.preampDb / 20.0)
        val built = ArrayList<Biquad>(cfg.bands.size)
        for (b in cfg.bands) {
            if (!b.on || b.freq >= curSr * 0.48) continue
            if ((b.type == "PK" || b.type == "LS" || b.type == "HS") && abs(b.gain) < 0.01) continue
            makeBiquad(b, curSr.toDouble())?.let { built.add(it) }
        }
        val oldLen = filters.size
        filters = built.toTypedArray()
        if (oldLen != filters.size || z1.size != filters.size || z2.size != filters.size || (filters.isNotEmpty() && (z1[0].size != curCh || z2[0].size != curCh))) {
            z1 = Array(filters.size) { DoubleArray(curCh) }
            z2 = Array(filters.size) { DoubleArray(curCh) }
        }
    }

    private fun makeBiquad(b: PeqBand, fs: Double): Biquad? {
        val fc = b.freq.coerceIn(10.0, fs * 0.45)
        val q = b.q.coerceIn(0.1, 24.0)
        val w = 2.0 * PI * fc / fs; val sn = sin(w); val cs = cos(w)
        val alpha = sn / (2.0 * q); val a = 10.0.pow(b.gain / 40.0); val sa = 2.0 * sqrt(a) * alpha
        val b0: Double; val b1: Double; val b2: Double; val a0: Double; val a1: Double; val a2: Double
        when (b.type) {
            "LS" -> {
                b0 = a * ((a + 1) - (a - 1) * cs + sa); b1 = 2 * a * ((a - 1) - (a + 1) * cs); b2 = a * ((a + 1) - (a - 1) * cs - sa)
                a0 = (a + 1) + (a - 1) * cs + sa; a1 = -2 * ((a - 1) + (a + 1) * cs); a2 = (a + 1) + (a - 1) * cs - sa
            }
            "HS" -> {
                b0 = a * ((a + 1) + (a - 1) * cs + sa); b1 = -2 * a * ((a - 1) + (a + 1) * cs); b2 = a * ((a + 1) + (a - 1) * cs - sa)
                a0 = (a + 1) - (a - 1) * cs + sa; a1 = 2 * ((a - 1) - (a + 1) * cs); a2 = (a + 1) - (a - 1) * cs - sa
            }
            "HP" -> { b0 = (1 + cs) / 2; b1 = -(1 + cs); b2 = (1 + cs) / 2; a0 = 1 + alpha; a1 = -2 * cs; a2 = 1 - alpha }
            "LP" -> { b0 = (1 - cs) / 2; b1 = 1 - cs; b2 = (1 - cs) / 2; a0 = 1 + alpha; a1 = -2 * cs; a2 = 1 - alpha }
            else -> { b0 = 1 + alpha * a; b1 = -2 * cs; b2 = 1 - alpha * a; a0 = 1 + alpha / a; a1 = -2 * cs; a2 = 1 - alpha / a }
        }
        return if (abs(a0) < 1e-12) null else Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val rem = inputBuffer.remaining(); if (rem == 0) return
        syncIfNeeded()
        if (!loggedQueueInput) {
            loggedQueueInput = true
            android.util.Log.d("TIDO_SPEC", "queueInput FIRST HIT rem=$rem sr=$curSr ch=$curCh enc=$curEnc")
        }
        if (!activeEnabled || (preampLin == 1.0 && filters.isEmpty())) {
            SpectrumTap.setSampleRate(curSr)
            val bpsB = when (curEnc) { C.ENCODING_PCM_16BIT -> 2; C.ENCODING_PCM_24BIT -> 3; else -> 4 }
            val frameBytesB = bpsB * curCh
            val framesB = rem / frameBytesB
            val dup = inputBuffer.duplicate().order(inputBuffer.order())
            for (fr in 0 until framesB) {
                var monoSum = 0.0
                for (ch in 0 until curCh) {
                    monoSum += when (curEnc) {
                        C.ENCODING_PCM_16BIT -> dup.short.toDouble() / 32768.0
                        C.ENCODING_PCM_24BIT -> {
                            val b0 = dup.get().toInt() and 0xFF
                            val b1 = dup.get().toInt() and 0xFF
                            val b2 = dup.get().toInt()
                            ((b2 shl 16) or (b1 shl 8) or b0).toDouble() / 8388608.0
                        }
                        C.ENCODING_PCM_32BIT -> dup.int.toDouble() / 2147483648.0
                        else -> dup.float.toDouble()
                    }
                }
                SpectrumTap.pushMono(monoSum / curCh)
            }
            val out = replaceOutputBuffer(rem); out.put(inputBuffer); out.flip(); return
        }
        val bps = when (curEnc) { C.ENCODING_PCM_16BIT -> 2; C.ENCODING_PCM_24BIT -> 3; else -> 4 }
        SpectrumTap.setSampleRate(curSr)
        val frameBytes = bps * curCh; val frames = rem / frameBytes
        if (frames == 0) return
        val out = replaceOutputBuffer(frames * frameBytes)
        val fArr = filters; val s1 = z1; val s2 = z2; val fLen = fArr.size; val lim = activeLimiter; val pa = preampLin
        for (fr in 0 until frames) {
            var monoSum = 0.0
            for (ch in 0 until curCh) {
                var x = when (curEnc) {
                    C.ENCODING_PCM_16BIT -> inputBuffer.short.toDouble() / 32768.0
                    C.ENCODING_PCM_24BIT -> {
                        val b0 = inputBuffer.get().toInt() and 0xFF
                        val b1 = inputBuffer.get().toInt() and 0xFF
                        val b2 = inputBuffer.get().toInt()
                        ((b2 shl 16) or (b1 shl 8) or b0).toDouble() / 8388608.0
                    }
                    C.ENCODING_PCM_32BIT -> inputBuffer.int.toDouble() / 2147483648.0
                    else -> inputBuffer.float.toDouble()
                } * pa
                for (i in 0 until fLen) {
                    val f = fArr[i]
                    val y = f.b0 * x + s1[i][ch]
                    s1[i][ch] = f.b1 * x - f.a1 * y + s2[i][ch]
                    s2[i][ch] = f.b2 * x - f.a2 * y
                    x = y
                }
                if (lim && abs(x) > 0.95) {
                    val sg = if (x >= 0.0) 1.0 else -1.0
                    x = sg * (0.95 + 0.05 * tanh((abs(x) - 0.95) / 0.05))
                }
                when (curEnc) {
                    C.ENCODING_PCM_16BIT -> out.putShort(round(x * 32767.0).toInt().coerceIn(-32768, 32767).toShort())
                    C.ENCODING_PCM_24BIT -> {
                        val iv = round(x * 8388607.0).toInt().coerceIn(-8388608, 8388607)
                        out.put((iv and 0xFF).toByte()); out.put(((iv ushr 8) and 0xFF).toByte()); out.put(((iv ushr 16) and 0xFF).toByte())
                    }
                    C.ENCODING_PCM_32BIT -> out.putInt(round(x * 2147483647.0).toLong().coerceIn(-2147483648L, 2147483647L).toInt())
                    else -> out.putFloat(x.coerceIn(-1.0, 1.0).toFloat())
                }
                monoSum += x
            }
            SpectrumTap.pushMono(monoSum / curCh)
        }
        out.flip()
    }

    override fun onFlush() { for (i in z1.indices) { z1[i].fill(0.0); z2[i].fill(0.0) } }
    override fun onReset() { filters = emptyArray(); z1 = emptyArray(); z2 = emptyArray(); curSr = 0; curCh = 0; curEnc = C.ENCODING_INVALID; appliedVersion = -1L }
}

object SpectrumTap {
    const val BANDS = 32
    const val FFT_SIZE = 2048
    @Volatile var latestBands: FloatArray = FloatArray(BANDS)
    @Volatile var listener: ((FloatArray) -> Unit)? = null

    private val ring = DoubleArray(FFT_SIZE)
    private var ringPos = 0
    private var lastEmitMs = 0L
    @Volatile private var lastConsumerMs = 0L

    fun touchConsumer() {
        lastConsumerMs = android.os.SystemClock.uptimeMillis()
    }

    private fun isConsumerActive(now: Long): Boolean =
        listener != null || (lastConsumerMs > 0L && now - lastConsumerMs <= 800L)
    private var sampleRate = 48000

    private val re = DoubleArray(FFT_SIZE)
    private val im = DoubleArray(FFT_SIZE)
    private val window = DoubleArray(FFT_SIZE) { i ->
        0.5 * (1.0 - kotlin.math.cos(2.0 * Math.PI * i / (FFT_SIZE - 1)))
    }
    private val smooth = FloatArray(BANDS)

    fun setSampleRate(sr: Int) {
        if (sr > 0) sampleRate = sr
    }

    private var hopCount = 0

    fun pushMono(sample: Double) {
        ring[ringPos] = sample
        ringPos = (ringPos + 1) % FFT_SIZE
        hopCount++
        if (hopCount >= 512) {
            hopCount = 0
            val now = android.os.SystemClock.uptimeMillis()
            if (!isConsumerActive(now)) {
                if (lastEmitMs != 0L) {
                    lastEmitMs = 0L
                    smooth.fill(0f)
                    latestBands = FloatArray(BANDS)
                }
                return
            }
            if (now - lastEmitMs >= 38L) { // ~25 FPS
                lastEmitMs = now
                computeAndEmit()
            }
        }
    }

    fun clear() {
        smooth.fill(0f)
        latestBands = FloatArray(BANDS)
        listener?.invoke(latestBands)
    }

    private fun computeAndEmit() {
        for (i in 0 until FFT_SIZE) {
            re[i] = ring[(ringPos + i) % FFT_SIZE] * window[i]
            im[i] = 0.0
        }
        var j = 0
        for (i in 1 until FFT_SIZE) {
            var bit = FFT_SIZE shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= FFT_SIZE) {
            val ang = -2.0 * Math.PI / len
            val wlenR = kotlin.math.cos(ang)
            val wlenI = kotlin.math.sin(ang)
            var i = 0
            while (i < FFT_SIZE) {
                var wr = 1.0
                var wi = 0.0
                for (k in 0 until len / 2) {
                    val ur = re[i + k]
                    val ui = im[i + k]
                    val vr = re[i + k + len / 2] * wr - im[i + k + len / 2] * wi
                    val vi = re[i + k + len / 2] * wi + im[i + k + len / 2] * wr
                    re[i + k] = ur + vr
                    im[i + k] = ui + vi
                    re[i + k + len / 2] = ur - vr
                    im[i + k + len / 2] = ui - vi
                    val nwr = wr * wlenR - wi * wlenI
                    wi = wr * wlenI + wi * wlenR
                    wr = nwr
                }
                i += len
            }
            len = len shl 1
        }

        val half = FFT_SIZE / 2
        val minF = 40.0
        val maxF = minOf(16000.0, sampleRate / 2.0)
        val logMin = kotlin.math.ln(minF)
        val logMax = kotlin.math.ln(maxF)
        val out = FloatArray(BANDS)
        val invHalf = 2.0 / FFT_SIZE

        for (b in 0 until BANDS) {
            val f0 = kotlin.math.exp(logMin + (logMax - logMin) * b / BANDS)
            val f1 = kotlin.math.exp(logMin + (logMax - logMin) * (b + 1) / BANDS)
            val fk0 = (f0 * FFT_SIZE / sampleRate).coerceIn(1.0, (half - 1).toDouble())
            val fk1 = (f1 * FFT_SIZE / sampleRate).coerceIn(fk0, half.toDouble())
            val energy: Double
            if (fk1 - fk0 <= 1.0) {
                val fkc = kotlin.math.sqrt(fk0 * fk1).coerceIn(1.0, (half - 1).toDouble())
                val idx = fkc.toInt().coerceIn(1, half - 2)
                val frac = fkc - idx
                val m0 = kotlin.math.sqrt(re[idx] * re[idx] + im[idx] * im[idx]) * invHalf
                val m1 = kotlin.math.sqrt(re[idx + 1] * re[idx + 1] + im[idx + 1] * im[idx + 1]) * invHalf
                energy = m0 * (1.0 - frac) + m1 * frac
            } else {
                val kStart = kotlin.math.floor(fk0).toInt().coerceIn(1, half - 1)
                val kEnd = kotlin.math.ceil(fk1).toInt().coerceIn(kStart + 1, half)
                var sumSq = 0.0
                for (k in kStart until kEnd) {
                    val ov = minOf(k + 1.0, fk1) - maxOf(k.toDouble(), fk0)
                    if (ov > 0.0) {
                        val mag = kotlin.math.sqrt(re[k] * re[k] + im[k] * im[k]) * invHalf
                        sumSq += mag * mag * ov
                    }
                }
                energy = kotlin.math.sqrt(sumSq)
            }
            val tiltDb = (b.toDouble() / (BANDS - 1)) * 6.0 - 2.0
            val db = 20.0 * kotlin.math.log10(energy + 1e-6) + tiltDb
            val norm = ((db + 58.0) / 54.0).coerceIn(0.0, 1.0).toFloat()
            smooth[b] = if (norm > smooth[b]) norm else (smooth[b] * 0.78f + norm * 0.22f)
            out[b] = smooth[b]
        }
        latestBands = out
        listener?.invoke(out)
    }
}
