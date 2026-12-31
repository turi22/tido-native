package id.thuhri.tido

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebugLog {
    private const val FILE_NAME = "tido_debug.log"
    private const val MAX_BYTES = 120_000L
    private const val KEEP_LINES = 250
    private val lock = Any()
    private val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    fun i(ctx: Context, tag: String, msg: String) {
        val line = "${fmt.format(Date())} [$tag] $msg\n"
        synchronized(lock) {
            try {
                val f = File(ctx.filesDir, FILE_NAME)
                if (f.exists() && f.length() > MAX_BYTES) {
                    val tail = f.readLines().takeLast(KEEP_LINES).joinToString("\n")
                    f.writeText(if (tail.isNotEmpty()) "$tail\n" else "")
                }
                f.appendText(line)
            } catch (_: Exception) {}
        }
    }

    fun read(ctx: Context): String {
        synchronized(lock) {
            return try {
                val f = File(ctx.filesDir, FILE_NAME)
                if (f.exists()) f.readText() else "(log kosong)"
            } catch (e: Exception) {
                "(gagal baca log: ${e.message})"
            }
        }
    }

    fun clear(ctx: Context) {
        synchronized(lock) {
            try {
                File(ctx.filesDir, FILE_NAME).writeText("")
            } catch (_: Exception) {}
        }
    }
}
