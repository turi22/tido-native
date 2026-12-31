package id.thuhri.tido.util

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class AmbientBackdrop(
    val bitmap: Bitmap,
    val accentArgb: Int,
    val accentR: Int,
    val accentG: Int,
    val accentB: Int
)

/**
 * Mengekstrak warna aksen & membuat bitmap blur statis ukuran kecil (48x48)
 * satu kali per ganti lagu di Dispatchers.Default.
 * Saat diregangkan penuh layar dengan bilinear filter, tampilannya menyerupai blur(74px)
 * tanpa memaksa GPU melakukan blur pass per frame.
 */
object AmbientBlur {
    fun generate(source: Bitmap, size: Int = 48, radius: Int = 6, passes: Int = 3): AmbientBackdrop {
        val w = size.coerceIn(24, 96)
        val h = w
        val scaled = if (source.width == w && source.height == h) {
            source
        } else {
            Bitmap.createScaledBitmap(source, w, h, true)
        }

        val count = w * h
        val buf = IntArray(count)
        scaled.getPixels(buf, 0, w, 0, 0, w, h)
        if (scaled !== source) {
            scaled.recycle()
        }

        // Ambil warna aksen berbobot saturasi dari bitmap asli sebelum di-blur
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var sumW = 0L
        for (px in buf) {
            val r = Color.red(px)
            val g = Color.green(px)
            val b = Color.blue(px)
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            val sat = mx - mn
            val lum = (r + g + b) / 3
            if (lum in 20..235 && sat >= 18) {
                val wt = (sat + 10).toLong()
                sumR += r * wt
                sumG += g * wt
                sumB += b * wt
                sumW += wt
            }
        }
        val (accR, accG, accB) = if (sumW > 0L) {
            Triple(
                (sumR / sumW).toInt().coerceIn(0, 255),
                (sumG / sumW).toInt().coerceIn(0, 255),
                (sumB / sumW).toInt().coerceIn(0, 255)
            )
        } else {
            Triple(37, 99, 235)
        }

        val tmp = IntArray(count)
        val rad = radius.coerceIn(1, 12)
        val div = (rad * 2 + 1)

        repeat(passes.coerceIn(1, 4)) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOff = y * w
                for (x in 0 until w) {
                    var sr = 0
                    var sg = 0
                    var sb = 0
                    for (k in -rad..rad) {
                        val xi = (x + k).coerceIn(0, w - 1)
                        val px = buf[rowOff + xi]
                        sr += (px shr 16) and 0xFF
                        sg += (px shr 8) and 0xFF
                        sb += px and 0xFF
                    }
                    tmp[rowOff + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                for (y in 0 until h) {
                    var sr = 0
                    var sg = 0
                    var sb = 0
                    for (k in -rad..rad) {
                        val yi = (y + k).coerceIn(0, h - 1)
                        val px = tmp[yi * w + x]
                        sr += (px shr 16) and 0xFF
                        sg += (px shr 8) and 0xFF
                        sb += px and 0xFF
                    }
                    buf[y * w + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                }
            }
        }

        // Sedikit saturate (1.28x) & redam kecerahan (0.82x) agar teks putih tetap tajam
        val satBoost = 1.28f
        val dim = 0.82f
        for (i in 0 until count) {
            val px = buf[i]
            val r = ((px shr 16) and 0xFF).toFloat()
            val g = ((px shr 8) and 0xFF).toFloat()
            val b = (px and 0xFF).toFloat()
            val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
            val nr = ((lum + (r - lum) * satBoost) * dim).roundToInt().coerceIn(0, 255)
            val ng = ((lum + (g - lum) * satBoost) * dim).roundToInt().coerceIn(0, 255)
            val nb = ((lum + (b - lum) * satBoost) * dim).roundToInt().coerceIn(0, 255)
            buf[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
        }

        val outBmp = Bitmap.createBitmap(buf, w, h, Bitmap.Config.ARGB_8888)
        return AmbientBackdrop(
            bitmap = outBmp,
            accentArgb = Color.rgb(accR, accG, accB),
            accentR = accR,
            accentG = accG,
            accentB = accB
        )
    }
}
