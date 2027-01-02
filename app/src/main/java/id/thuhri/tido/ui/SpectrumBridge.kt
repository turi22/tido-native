package id.thuhri.tido.ui

import id.thuhri.tido.SpectrumTap

object SpectrumBridge {
    @Volatile private var hadSignal: Boolean = false

    fun readInto(out: FloatArray): Boolean {
        SpectrumTap.touchConsumer()
        val src = SpectrumTap.latestBands
        val n = minOf(out.size, src.size)
        if (n <= 0) return false
        var anyNonZero = false
        for (i in 0 until n) {
            val v = src[i]
            out[i] = v
            if (v > 0.002f) anyNonZero = true
        }
        val changed = anyNonZero || hadSignal
        hadSignal = anyNonZero
        return changed
    }
}
