package id.thuhri.tido.ui

import id.thuhri.tido.SpectrumTap

object SpectrumBridge {
    fun readInto(out: FloatArray): Boolean {
        return try {
            val arr = SpectrumTap.out
            val n = minOf(arr.size, out.size)
            System.arraycopy(arr, 0, out, 0, n)
            n > 0
        } catch (_: Throwable) { false }
    }
}
