package id.thuhri.tido

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import org.json.JSONArray
import org.json.JSONObject

@OptIn(UnstableApi::class)
object AudioPathHelper {
    private const val PREFS = "tido_audio_peq"
    private const val KEY_PEQ = "peq_json"
    private const val KEY_PRESETS = "peq_presets_json"
    private const val KEY_DEV_MAP = "peq_device_map_json"
    private const val KEY_AUTO = "peq_auto_switch"
    const val PRESET_OFF = "__OFF__"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadPeq(ctx: Context): PeqConfig =
        PeqConfig.fromJson(prefs(ctx).getString(KEY_PEQ, null))

    fun savePeq(ctx: Context, rawJson: String): PeqConfig {
        val cfg = PeqConfig.fromJson(rawJson)
        prefs(ctx).edit().putString(KEY_PEQ, cfg.toJson()).apply()
        return cfg
    }

    fun loadPresetsObj(ctx: Context): JSONObject = try {
        JSONObject(prefs(ctx).getString(KEY_PRESETS, "{}") ?: "{}")
    } catch (_: Exception) { JSONObject() }

    fun loadPresetsJson(ctx: Context): String = loadPresetsObj(ctx).toString()

    fun savePresetsJson(ctx: Context, rawJson: String): String {
        val clean = JSONObject()
        try {
            val src = JSONObject(rawJson)
            val keys = src.keys()
            while (keys.hasNext()) {
                val k = keys.next().trim()
                if (k.isEmpty() || k == PRESET_OFF) continue
                val v = src.optJSONObject(k) ?: continue
                clean.put(k, JSONObject(PeqConfig.fromJson(v.toString()).toJson()))
            }
        } catch (_: Exception) {}
        prefs(ctx).edit().putString(KEY_PRESETS, clean.toString()).apply()
        return clean.toString()
    }

    fun loadDeviceMapObj(ctx: Context): JSONObject = try {
        JSONObject(prefs(ctx).getString(KEY_DEV_MAP, "{}") ?: "{}")
    } catch (_: Exception) { JSONObject() }

    fun isAutoSwitchEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_AUTO, false)

    fun setAutoSwitchEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_AUTO, enabled).apply()
    }

    fun getBoundPreset(ctx: Context, devKey: String): String? {
        val v = loadDeviceMapObj(ctx).optString(devKey, "").trim()
        return v.ifEmpty { null }
    }

    fun bindDevicePreset(ctx: Context, devKey: String, presetName: String): String? {
        val k = devKey.trim()
        val p = presetName.trim()
        val map = loadDeviceMapObj(ctx)
        if (k.isNotEmpty()) {
            if (p.isEmpty()) map.remove(k) else map.put(k, p)
            prefs(ctx).edit().putString(KEY_DEV_MAP, map.toString()).apply()
        }
        val activeKey = deviceKey(findActiveOutput(ctx))
        return if (isAutoSwitchEnabled(ctx) && k == activeKey && p.isNotEmpty()) {
            applyPresetForDevice(ctx, activeKey)
        } else null
    }

    fun applyPresetForDevice(ctx: Context, devKey: String): String? {
        if (!isAutoSwitchEnabled(ctx)) return null
        val bound = getBoundPreset(ctx, devKey) ?: return null
        val cur = loadPeq(ctx)
        if (bound == PRESET_OFF) {
            savePeq(ctx, cur.copy(enabled = false).toJson())
            return "Bypass (PEQ OFF)"
        }
        val obj = loadPresetsObj(ctx).optJSONObject(bound) ?: return null
        val presetCfg = PeqConfig.fromJson(obj.toString())
        savePeq(ctx, presetCfg.copy(enabled = true, bitPerfectUsb = cur.bitPerfectUsb, aaudioMmap = cur.aaudioMmap, aaudioMode = cur.aaudioMode).toJson())
        return bound
    }

    fun encodingName(enc: Int): String = when (enc) {
        C.ENCODING_PCM_16BIT -> "PCM 16-bit"
        C.ENCODING_PCM_24BIT -> "PCM 24-bit"
        C.ENCODING_PCM_32BIT -> "PCM 32-bit"
        C.ENCODING_PCM_FLOAT -> "PCM 32-bit Float"
        else -> if (enc == 0) "-" else "enc=$enc"
    }

    fun androidEncodingName(enc: Int): String = when (enc) {
        AudioFormat.ENCODING_PCM_8BIT -> "PCM 8-bit"
        AudioFormat.ENCODING_PCM_16BIT -> "PCM 16-bit"
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> "PCM 24-bit"
        AudioFormat.ENCODING_PCM_32BIT -> "PCM 32-bit"
        AudioFormat.ENCODING_PCM_FLOAT -> "PCM 32-bit Float"
        AudioFormat.ENCODING_AC3 -> "AC3"
        AudioFormat.ENCODING_E_AC3 -> "E-AC3"
        AudioFormat.ENCODING_DTS -> "DTS"
        AudioFormat.ENCODING_MP3 -> "MP3"
        AudioFormat.ENCODING_AAC_LC -> "AAC-LC"
        else -> "enc=$enc"
    }

    private fun toAndroidEnc(enc: Int): Int = when (enc) {
        C.ENCODING_PCM_16BIT -> AudioFormat.ENCODING_PCM_16BIT
        C.ENCODING_PCM_24BIT -> if (Build.VERSION.SDK_INT >= 31) AudioFormat.ENCODING_PCM_24BIT_PACKED else AudioFormat.ENCODING_PCM_16BIT
        C.ENCODING_PCM_32BIT -> if (Build.VERSION.SDK_INT >= 31) AudioFormat.ENCODING_PCM_32BIT else AudioFormat.ENCODING_PCM_FLOAT
        C.ENCODING_PCM_FLOAT -> AudioFormat.ENCODING_PCM_FLOAT
        else -> AudioFormat.ENCODING_INVALID
    }

    fun isUsbType(t: Int) = t == AudioDeviceInfo.TYPE_USB_DEVICE || t == AudioDeviceInfo.TYPE_USB_HEADSET
    fun isBtType(t: Int) = t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == AudioDeviceInfo.TYPE_HEARING_AID ||
        t == AudioDeviceInfo.TYPE_BLE_HEADSET || t == AudioDeviceInfo.TYPE_BLE_SPEAKER || t == AudioDeviceInfo.TYPE_BLE_BROADCAST
    private fun isWiredType(t: Int) = t == AudioDeviceInfo.TYPE_WIRED_HEADSET || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
        t == AudioDeviceInfo.TYPE_LINE_ANALOG || t == AudioDeviceInfo.TYPE_LINE_DIGITAL

    private fun outputTypeLabel(t: Int): String = when {
        isUsbType(t) -> "USB DAC"
        t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
        t == AudioDeviceInfo.TYPE_BLE_HEADSET || t == AudioDeviceInfo.TYPE_BLE_SPEAKER || t == AudioDeviceInfo.TYPE_BLE_BROADCAST -> "Bluetooth LE Audio"
        t == AudioDeviceInfo.TYPE_HEARING_AID -> "Bluetooth Hearing Aid"
        t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_WIRED_HEADSET || t == AudioDeviceInfo.TYPE_LINE_ANALOG -> "DAC Internal (Jack/Wired)"
        t == AudioDeviceInfo.TYPE_LINE_DIGITAL -> "Digital Line Out"
        t == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "DAC Internal (Speaker)"
        t == AudioDeviceInfo.TYPE_HDMI || t == AudioDeviceInfo.TYPE_HDMI_ARC || t == AudioDeviceInfo.TYPE_HDMI_EARC -> "HDMI"
        else -> "Output ($t)"
    }

    fun deviceKey(dev: AudioDeviceInfo?): String {
        if (dev == null) return "unknown"
        val clean = dev.productName?.toString()?.trim()?.lowercase()
            ?.replace(Regex("[^a-z0-9]+"), "_")?.trim('_').orEmpty()
        return when {
            isUsbType(dev.type) -> "usb:" + clean.ifEmpty { "generic" }
            isBtType(dev.type) -> "bt:" + clean.ifEmpty { "generic" }
            isWiredType(dev.type) -> "wired:jack"
            dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "speaker:builtin"
            else -> "t${dev.type}:" + clean.ifEmpty { "out" }
        }
    }

    fun deviceLabel(dev: AudioDeviceInfo?): String {
        if (dev == null) return "Tidak diketahui"
        val tp = outputTypeLabel(dev.type)
        val nm = dev.productName?.toString()?.trim().orEmpty()
        return if ((isUsbType(dev.type) || isBtType(dev.type)) && nm.isNotEmpty()) "$tp • $nm" else tp
    }

    fun findUsbOut(ctx: Context): AudioDeviceInfo? {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { isUsbType(it.type) }
    }

    fun findActiveOutput(ctx: Context): AudioDeviceInfo? {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
                val routed = am.getAudioDevicesForAttributes(attrs)
                if (routed.isNotEmpty()) return routed.firstOrNull { it.isSink } ?: routed.first()
            } catch (_: Exception) {}
        }
        val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return outs.firstOrNull { isUsbType(it.type) }
            ?: outs.firstOrNull { isBtType(it.type) }
            ?: outs.firstOrNull { isWiredType(it.type) }
            ?: outs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            ?: outs.firstOrNull()
    }

    fun getDeviceConfigJson(ctx: Context): String {
        val active = findActiveOutput(ctx)
        return JSONObject()
            .put("autoSwitch", isAutoSwitchEnabled(ctx))
            .put("deviceKey", deviceKey(active))
            .put("deviceLabel", deviceLabel(active))
            .put("bindings", loadDeviceMapObj(ctx)).toString()
    }

    fun getAudioPathInfo(ctx: Context): String {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val usb = findUsbOut(ctx)
        val active = findActiveOutput(ctx)
        val key = deviceKey(active)
        val ratesArr = JSONArray()
        val encsArr = JSONArray()
        if (active != null) {
            active.sampleRates.distinct().sorted().forEach { ratesArr.put(it) }
            active.encodings.map { androidEncodingName(it) }.distinct().forEach { encsArr.put(it) }
        }
        val nativeSr = try { am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 0 } catch (_: Exception) { 0 }
        val bpArr = JSONArray()
        if (Build.VERSION.SDK_INT >= 34 && active != null && isUsbType(active.type)) {
            try {
                am.getSupportedMixerAttributes(active)
                    .filter { it.mixerBehavior == android.media.AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
                    .map { "${it.format.sampleRate} Hz / ${androidEncodingName(it.format.encoding)}" }
                    .distinct().take(12).forEach { bpArr.put(it) }
            } catch (_: Exception) {}
        }
        return JSONObject()
            .put("sampleRate", PlaybackService.lastSampleRate)
            .put("channels", PlaybackService.lastChannels)
            .put("encoding", encodingName(PlaybackService.lastEncoding))
            .put("mixerStatus", PlaybackService.lastMixerStatus)
            .put("usbConnected", usb != null)
            .put("usbName", usb?.productName?.toString() ?: "")
            .put("outputType", if (active != null) outputTypeLabel(active.type) else "Tidak diketahui")
            .put("outputName", active?.productName?.toString()?.trim().orEmpty())
            .put("outputSampleRates", ratesArr)
            .put("outputEncodings", encsArr)
            .put("nativeSampleRate", nativeSr)
            .put("bitPerfectFormats", bpArr)
            .put("deviceKey", key)
            .put("deviceLabel", deviceLabel(active))
            .put("autoSwitch", isAutoSwitchEnabled(ctx))
            .put("boundPreset", getBoundPreset(ctx, key) ?: "")
            .put("aaudioSupported", AAudioNative.isSupported())
            .put("aaudioActive", AAudioMmapState.active)
            .put("aaudioStatus", AAudioMmapState.status)
            .put("aaudioSampleRate", AAudioMmapState.sampleRate)
            .put("aaudioFormat", AAudioMmapState.formatLabel)
            .put("aaudioMode", AAudioMmapState.modeLabel)
            .put("aaudioXruns", AAudioMmapState.xruns)
            .put("aaudioDesiredMode", loadPeq(ctx).aaudioMode)
            .put("sdkInt", Build.VERSION.SDK_INT).toString()
    }

    fun applyUsbBitPerfect(ctx: Context, enable: Boolean, sampleRate: Int, media3Enc: Int): String {
        if (Build.VERSION.SDK_INT < 34) return "USB bit-perfect butuh Android 14+"
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val usb = findUsbOut(ctx) ?: return if (enable) "USB DAC tidak terdeteksi" else "Standar"
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        return try {
            if (!enable) {
                am.clearPreferredMixerAttributes(attrs, usb)
                "Standar (${usb.productName})"
            } else {
                val wantEnc = toAndroidEnc(media3Enc)
                val list = am.getSupportedMixerAttributes(usb)
                    .filter { it.mixerBehavior == android.media.AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
                val match = list.firstOrNull { it.format.sampleRate == sampleRate && it.format.encoding == wantEnc }
                    ?: list.firstOrNull { it.format.sampleRate == sampleRate }
                    ?: list.firstOrNull()
                if (match == null) "DAC tidak dukung bit-perfect (${usb.productName})"
                else if (am.setPreferredMixerAttributes(attrs, usb, match)) "USB bit-perfect ${match.format.sampleRate}Hz (${usb.productName})"
                else "Gagal set bit-perfect (${usb.productName})"
            }
        } catch (e: Exception) { "Bit-perfect err: ${e.javaClass.simpleName}" }
    }
}
