package id.thuhri.tido.util

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

data class AmbientBackdrop(
    val bitmap: Bitmap,
    val accentArgb: Int,
    val accentR: Int,
    val accentG: Int,
    val accentB: Int,
    val softArgb: Int = accentArgb,
    val fgArgb: Int = Color.WHITE,
    val glowBitmap: Bitmap = bitmap
)

/**
 * Porting exact extractFromImage (48x48, 24 bin hue) dari web_player.html
 * + 2 bitmap blur statis:
 *   - bitmap     -> .fp-amb-img  (blur ~36px, saturate 1.32, brightness 0.72)
 *   - glowBitmap -> .fp-amb-glow (blur ~74px, saturate 1.20, brightness 0.68)
 */
object AmbientBlur {
    private data class WebPalette(
        val accentR: Int,
        val accentG: Int,
        val accentB: Int,
        val softArgb: Int,
        val fgArgb: Int
    )

    private val DEFAULT_PALETTE = WebPalette(
        accentR = 37, accentG = 99, accentB = 235,
        softArgb = Color.rgb(147, 197, 253),
        fgArgb = Color.WHITE
    )

    private val MONO_PALETTE = WebPalette(
        accentR = 203, accentG = 213, accentB = 225,
        softArgb = Color.rgb(226, 232, 240),
        fgArgb = Color.rgb(15, 23, 42)
    )

    private fun rgbToHsl(rInt: Int, gInt: Int, bInt: Int): DoubleArray {
        val r = rInt / 255.0
        val g = gInt / 255.0
        val b = bInt / 255.0
        val maxV = max(r, max(g, b))
        val minV = min(r, min(g, b))
        val d = maxV - minV
        var h = 0.0
        var s = 0.0
        val l = (maxV + minV) * 0.5
        if (d != 0.0) {
            s = if (l > 0.5) d / (2.0 - maxV - minV) else d / (maxV + minV)
            h = when (maxV) {
                r -> (g - b) / d + (if (g < b) 6.0 else 0.0)
                g -> (b - r) / d + 2.0
                else -> (r - g) / d + 4.0
            }
            h *= 60.0
        }
        return doubleArrayOf(h, s, l)
    }

    private fun hslToRgb(hIn: Double, s: Double, l: Double): IntArray {
        val h = ((hIn % 360.0) + 360.0) % 360.0
        val c = (1.0 - abs(2.0 * l - 1.0)) * s
        val x = c * (1.0 - abs(((h / 60.0) % 2.0) - 1.0))
        val m = l - c * 0.5
        var r1 = 0.0
        var g1 = 0.0
        var b1 = 0.0
        when {
            h < 60.0 -> { r1 = c; g1 = x }
            h < 120.0 -> { r1 = x; g1 = c }
            h < 180.0 -> { g1 = c; b1 = x }
            h < 240.0 -> { g1 = x; b1 = c }
            h < 300.0 -> { r1 = x; b1 = c }
            else -> { r1 = c; b1 = x }
        }
        return intArrayOf(
            ((r1 + m) * 255.0).roundToInt().coerceIn(0, 255),
            ((g1 + m) * 255.0).roundToInt().coerceIn(0, 255),
            ((b1 + m) * 255.0).roundToInt().coerceIn(0, 255)
        )
    }

    private fun relLum(rgb: IntArray): Double {
        fun lin(c: Int): Double {
            val v = c / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(rgb[0]) + 0.7152 * lin(rgb[1]) + 0.0722 * lin(rgb[2])
    }

    private fun extractPalette(pixels: IntArray): WebPalette {
        val binW = DoubleArray(24)
        val binS = DoubleArray(24)
        val binL = DoubleArray(24)
        val binCos = DoubleArray(24)
        val binSin = DoubleArray(24)
        var validCount = 0
        var chromCount = 0

        for (px in pixels) {
            if (Color.alpha(px) < 180) continue
            val hsl = rgbToHsl(Color.red(px), Color.green(px), Color.blue(px))
            val h = hsl[0]
            val s = hsl[1]
            val l = hsl[2]
            if (l < 0.07 || l > 0.94) continue
            validCount++
            if (s < 0.14) continue
            chromCount++
            val w = (0.35 + s * 1.15) * max(0.15, 1.0 - abs(l - 0.50) * 1.05)
            val bin = floor(h / 15.0).toInt().mod(24)
            val rad = h * PI / 180.0
            binW[bin] += w
            binS[bin] += s * w
            binL[bin] += l * w
            binCos[bin] += cos(rad) * w
            binSin[bin] += sin(rad) * w
        }

        if (validCount == 0) return DEFAULT_PALETTE
        if (chromCount < max(24.0, validCount * 0.045)) return MONO_PALETTE

        var bestBin = 0
        var bestScore = -1.0
        for (k in 0 until 24) {
            val score = binW[k] + 0.45 * (binW[(k + 23) % 24] + binW[(k + 1) % 24])
            if (score > bestScore) {
                bestScore = score
                bestBin = k
            }
        }

        val baseW = binW[bestBin]
        if (baseW <= 0.0) return MONO_PALETTE

        var sumW = 0.0
        var sumS = 0.0
        var sumL = 0.0
        var sumC = 0.0
        var sumSi = 0.0
        val neighborIdx = intArrayOf((bestBin + 23) % 24, bestBin, (bestBin + 1) % 24)
        val neighborMul = doubleArrayOf(0.55, 1.0, 0.55)
        for (n in neighborIdx.indices) {
            val idx = neighborIdx[n]
            val mul = neighborMul[n]
            if (idx != bestBin && binW[idx] < baseW * 0.15) continue
            sumW += binW[idx] * mul
            sumS += binS[idx] * mul
            sumL += binL[idx] * mul
            sumC += binCos[idx] * mul
            sumSi += binSin[idx] * mul
        }
        if (sumW <= 0.0) return MONO_PALETTE

        val meanH = (atan2(sumSi, sumC) * 180.0 / PI + 360.0) % 360.0
        val meanS = sumS / sumW
        val meanL = sumL / sumW

        val accentS = (meanS * 1.08).coerceIn(0.36, 0.72)
        val accentL = meanL.coerceIn(0.44, 0.56)
        val accentRgb = hslToRgb(meanH, accentS, accentL)

        val lum = relLum(accentRgb)
        val cWhite = 1.05 / (lum + 0.05)
        val cDark = (lum + 0.05) / 0.055
        val fgArgb = if (cWhite >= cDark || cWhite >= 3.8) Color.WHITE else Color.rgb(0x0B, 0x10, 0x20)

        val softRgb = hslToRgb(meanH, accentS.coerceIn(0.36, 0.74), 0.78)
        return WebPalette(
            accentR = accentRgb[0],
            accentG = accentRgb[1],
            accentB = accentRgb[2],
            softArgb = Color.rgb(softRgb[0], softRgb[1], softRgb[2]),
            fgArgb = fgArgb
        )
    }

    private fun blurAndTone(
        input: IntArray,
        w: Int,
        h: Int,
        radius: Int,
        passes: Int,
        satBoost: Float,
        brightness: Float
    ): Bitmap {
        val count = w * h
        val buf = input.clone()
        val tmp = IntArray(count)
        val rad = radius.coerceIn(1, 12)
        val div = rad * 2 + 1

        repeat(passes.coerceIn(1, 4)) {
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

        for (i in 0 until count) {
            val px = buf[i]
            val r = ((px shr 16) and 0xFF).toFloat()
            val g = ((px shr 8) and 0xFF).toFloat()
            val b = (px and 0xFF).toFloat()
            val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
            val nr = ((lum + (r - lum) * satBoost) * brightness).roundToInt().coerceIn(0, 255)
            val ng = ((lum + (g - lum) * satBoost) * brightness).roundToInt().coerceIn(0, 255)
            val nb = ((lum + (b - lum) * satBoost) * brightness).roundToInt().coerceIn(0, 255)
            buf[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        return Bitmap.createBitmap(buf, w, h, Bitmap.Config.ARGB_8888)
    }

    fun generate(source: Bitmap, size: Int = 72, radius: Int = 2, passes: Int = 2): AmbientBackdrop {
        // 1. Ekstrak palet dari 48x48 persis seperti web_player.html
        val palSize = 48
        val palScaled = if (source.width == palSize && source.height == palSize) {
            source
        } else {
            Bitmap.createScaledBitmap(source, palSize, palSize, true)
        }
        val palBuf = IntArray(palSize * palSize)
        palScaled.getPixels(palBuf, 0, palSize, 0, 0, palSize, palSize)
        if (palScaled !== source) {
            palScaled.recycle()
        }
        val pal = extractPalette(palBuf)

        // 2. .fp-amb-img: blur ~36px, saturate(1.32), brightness(0.72)
        val imgW = size.coerceIn(48, 96)
        val imgBuf = if (imgW == palSize) {
            palBuf
        } else {
            val imgScaled = if (source.width == imgW && source.height == imgW) {
                source
            } else {
                Bitmap.createScaledBitmap(source, imgW, imgW, true)
            }
            val arr = IntArray(imgW * imgW)
            imgScaled.getPixels(arr, 0, imgW, 0, 0, imgW, imgW)
            if (imgScaled !== source) {
                imgScaled.recycle()
            }
            arr
        }
        val mainBmp = blurAndTone(
            input = imgBuf,
            w = imgW,
            h = imgW,
            radius = radius,
            passes = passes,
            satBoost = 1.32f,
            brightness = 0.72f
        )

        // 3. .fp-amb-glow: blur ~74px, saturate(1.20), brightness(0.68)
        val glowBmp = blurAndTone(
            input = palBuf,
            w = palSize,
            h = palSize,
            radius = 4,
            passes = 3,
            satBoost = 1.20f,
            brightness = 0.68f
        )

        return AmbientBackdrop(
            bitmap = mainBmp,
            accentArgb = Color.rgb(pal.accentR, pal.accentG, pal.accentB),
            accentR = pal.accentR,
            accentG = pal.accentG,
            accentB = pal.accentB,
            softArgb = pal.softArgb,
            fgArgb = pal.fgArgb,
            glowBitmap = glowBmp
        )
    }
}
