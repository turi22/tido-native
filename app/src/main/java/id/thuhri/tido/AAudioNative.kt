package id.thuhri.tido

import android.os.Build

object AAudioMmapState {
    @Volatile var active: Boolean = false
    @Volatile var status: String = ""
    @Volatile var sampleRate: Int = 0
    @Volatile var formatLabel: String = ""
    @Volatile var modeLabel: String = ""
    @Volatile var xruns: Int = 0
}

object AAudioNative {
    private val loaded: Boolean = if (Build.VERSION.SDK_INT < 26) {
        false
    } else {
        try {
            System.loadLibrary("tido_aaudio")
            nativeProbe()
        } catch (_: Throwable) {
            false
        }
    }

    fun isSupported(): Boolean = loaded

    @JvmStatic external fun nativeProbe(): Boolean
    @JvmStatic external fun nativeOpen(inSampleRate: Int, inChannels: Int, mode: Int): Long
    @JvmStatic external fun nativeStart(handle: Long): Boolean
    @JvmStatic external fun nativePause(handle: Long)
    @JvmStatic external fun nativeFlush(handle: Long)
    @JvmStatic external fun nativeClose(handle: Long)
    @JvmStatic external fun nativeWriteFloat(handle: Long, data: FloatArray, frames: Int): Int
    @JvmStatic external fun nativeSetVolume(handle: Long, vol: Float)
    @JvmStatic external fun nativeGetPlayedFrames(handle: Long): Long
    @JvmStatic external fun nativeGetRingFrames(handle: Long): Int
    @JvmStatic external fun nativeGetOutSampleRate(handle: Long): Int
    @JvmStatic external fun nativeGetOutFormat(handle: Long): Int
    @JvmStatic external fun nativeGetSharingMode(handle: Long): Int
    @JvmStatic external fun nativeGetPerfMode(handle: Long): Int
    @JvmStatic external fun nativeIsDisconnected(handle: Long): Boolean
    @JvmStatic external fun nativeGetXRunCount(handle: Long): Int
    @JvmStatic external fun nativeGetLastError(): Int
}
