package id.thuhri.tido.download

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.StringReader
import java.net.URI
import java.nio.charset.StandardCharsets
import kotlin.math.ceil
import kotlin.math.max

data class DashManifest(
    val initUrl: String,
    val mediaUrls: List<String>,
    val codecs: String
)

object FlacDashAssembler {
    private const val MAX_SEGMENTS = 4000
    private const val MAX_COVER_BYTES = 15_000_000
    private const val COPY_BUF_SIZE = 64 * 1024

    private data class SegTemplateSpec(
        val initialization: String = "",
        val media: String = "",
        val timescale: Long = 1L,
        val startNumber: Long = 1L,
        val duration: Long = 0L,
        val timeline: MutableList<TimelineEntry> = mutableListOf()
    ) {
        fun copySpec(): SegTemplateSpec = copy(timeline = timeline.toMutableList())
    }

    private data class TimelineEntry(val t: Long?, val d: Long, val r: Long)

    private data class SegListSpec(
        var initialization: String = "",
        val mediaUrls: MutableList<String> = mutableListOf()
    ) {
        fun copySpec(): SegListSpec = copy(mediaUrls = mediaUrls.toMutableList())
    }

    private data class RepCandidate(
        val id: String,
        val bandwidth: Long,
        val codecs: String,
        val baseUrl: String,
        val segTemplate: SegTemplateSpec?,
        val segList: SegListSpec?
    )

    fun sanitizeFilename(raw: String): String {
        val cleaned = raw
            .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('.')
            .trim()
        return if (cleaned.isEmpty()) "Track" else cleaned.take(120).trim()
    }

    fun parseDashMpd(xml: String): DashManifest? {
        if (xml.isBlank()) return null
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var totalDurSec = 0.0
        var mpdBase = ""
        var periodBase = ""
        var adaptBase = ""
        var repBase = ""

        var adaptMime = ""
        var adaptContent = ""
        var adaptCodecs = ""
        var adaptTpl: SegTemplateSpec? = null
        var adaptList: SegListSpec? = null

        var inPeriod = false
        var inAdapt = false
        var inRep = false
        var inTpl = false
        var inList = false
        var inTimeline = false

        var repId = ""
        var repBw = 0L
        var repMime = ""
        var repCodecs = ""
        var repTpl: SegTemplateSpec? = null
        var repList: SegListSpec? = null
        var currentBaseTarget = ""
        var readingBaseUrl = false
        val baseText = StringBuilder()

        val reps = mutableListOf<RepCandidate>()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name.substringAfter(':')
                    when (name) {
                        "MPD" -> {
                            totalDurSec = parseIsoDurationSec(parser.getAttributeValue(null, "mediaPresentationDuration"))
                        }
                        "Period" -> {
                            inPeriod = true
                            periodBase = mpdBase
                        }
                        "AdaptationSet" -> {
                            inAdapt = true
                            adaptBase = if (inPeriod) periodBase else mpdBase
                            adaptMime = parser.getAttributeValue(null, "mimeType").orEmpty().lowercase()
                            adaptContent = parser.getAttributeValue(null, "contentType").orEmpty().lowercase()
                            adaptCodecs = parser.getAttributeValue(null, "codecs").orEmpty().lowercase()
                            adaptTpl = null
                            adaptList = null
                        }
                        "Representation" -> {
                            inRep = true
                            repBase = if (inAdapt) adaptBase else if (inPeriod) periodBase else mpdBase
                            repId = parser.getAttributeValue(null, "id").orEmpty()
                            repBw = parser.getAttributeValue(null, "bandwidth")?.toLongOrNull() ?: 0L
                            repMime = parser.getAttributeValue(null, "mimeType").orEmpty().lowercase()
                            repCodecs = parser.getAttributeValue(null, "codecs").orEmpty().lowercase()
                            repTpl = null
                            repList = null
                        }
                        "BaseURL" -> {
                            readingBaseUrl = true
                            baseText.setLength(0)
                            currentBaseTarget = when {
                                inRep -> "rep"
                                inAdapt -> "adapt"
                                inPeriod -> "period"
                                else -> "mpd"
                            }
                        }
                        "SegmentTemplate" -> {
                            inTpl = true
                            val baseSpec = if (inRep) adaptTpl?.copySpec() else null
                            val spec = SegTemplateSpec(
                                initialization = parser.getAttributeValue(null, "initialization")
                                    ?: baseSpec?.initialization.orEmpty(),
                                media = parser.getAttributeValue(null, "media")
                                    ?: baseSpec?.media.orEmpty(),
                                timescale = parser.getAttributeValue(null, "timescale")?.toLongOrNull()
                                    ?: baseSpec?.timescale ?: 1L,
                                startNumber = parser.getAttributeValue(null, "startNumber")?.toLongOrNull()
                                    ?: baseSpec?.startNumber ?: 1L,
                                duration = parser.getAttributeValue(null, "duration")?.toLongOrNull()
                                    ?: baseSpec?.duration ?: 0L,
                                timeline = baseSpec?.timeline ?: mutableListOf()
                            )
                            if (inRep) repTpl = spec else if (inAdapt) adaptTpl = spec
                        }
                        "SegmentTimeline" -> {
                            if (inTpl) {
                                inTimeline = true
                                val target = if (inRep) repTpl else adaptTpl
                                target?.timeline?.clear()
                            }
                        }
                        "S" -> {
                            if (inTimeline) {
                                val target = if (inRep) repTpl else adaptTpl
                                val d = parser.getAttributeValue(null, "d")?.toLongOrNull() ?: 0L
                                if (target != null && d > 0L) {
                                    val t = parser.getAttributeValue(null, "t")?.toLongOrNull()
                                    val r = parser.getAttributeValue(null, "r")?.toLongOrNull() ?: 0L
                                    target.timeline.add(TimelineEntry(t, d, r))
                                }
                            }
                        }
                        "SegmentList" -> {
                            inList = true
                            val spec = if (inRep) (adaptList?.copySpec() ?: SegListSpec()) else SegListSpec()
                            if (inRep) repList = spec else if (inAdapt) adaptList = spec
                        }
                        "Initialization" -> {
                            val src = parser.getAttributeValue(null, "sourceURL").orEmpty()
                            if (inList && src.isNotEmpty()) {
                                val target = if (inRep) repList else adaptList
                                target?.initialization = src
                            }
                        }
                        "SegmentURL" -> {
                            val media = parser.getAttributeValue(null, "media").orEmpty()
                            if (inList && media.isNotEmpty()) {
                                val target = if (inRep) repList else adaptList
                                target?.mediaUrls?.add(media)
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (readingBaseUrl) baseText.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name.substringAfter(':')
                    when (name) {
                        "BaseURL" -> {
                            val txt = baseText.toString().trim()
                            if (txt.isNotEmpty()) {
                                when (currentBaseTarget) {
                                    "mpd" -> {
                                        mpdBase = resolveDashUrl(mpdBase, txt)
                                        if (inPeriod) periodBase = resolveDashUrl(periodBase, txt)
                                    }
                                    "period" -> periodBase = resolveDashUrl(mpdBase, txt)
                                    "adapt" -> adaptBase = resolveDashUrl(if (inPeriod) periodBase else mpdBase, txt)
                                    "rep" -> repBase = resolveDashUrl(if (inAdapt) adaptBase else periodBase, txt)
                                }
                            }
                            readingBaseUrl = false
                        }
                        "SegmentTimeline" -> inTimeline = false
                        "SegmentTemplate" -> inTpl = false
                        "SegmentList" -> inList = false
                        "Representation" -> {
                            val effMime = repMime.ifEmpty { adaptMime }
                            val effContent = adaptContent
                            val isAudio = effContent.isEmpty() || effContent == "audio" ||
                                effMime.isEmpty() || effMime.startsWith("audio/")
                            if (isAudio) {
                                reps.add(
                                    RepCandidate(
                                        id = repId,
                                        bandwidth = repBw,
                                        codecs = repCodecs.ifEmpty { adaptCodecs },
                                        baseUrl = repBase,
                                        segTemplate = repTpl ?: adaptTpl,
                                        segList = repList ?: adaptList
                                    )
                                )
                            }
                            inRep = false
                        }
                        "AdaptationSet" -> {
                            inAdapt = false
                            adaptTpl = null
                            adaptList = null
                        }
                        "Period" -> {
                            inPeriod = false
                        }
                    }
                }
            }
            event = parser.next()
        }

        if (reps.isEmpty()) return null
        val chosen = reps.sortedWith { a, b ->
            val aFlac = if (a.codecs.contains("flac")) 1 else 0
            val bFlac = if (b.codecs.contains("flac")) 1 else 0
            if (aFlac != bFlac) bFlac - aFlac else b.bandwidth.compareTo(a.bandwidth)
        }.first()

        val segList = chosen.segList
        if (segList != null && segList.mediaUrls.isNotEmpty()) {
            val init = if (segList.initialization.isNotEmpty()) resolveDashUrl(chosen.baseUrl, segList.initialization) else ""
            val urls = segList.mediaUrls.map { resolveDashUrl(chosen.baseUrl, it) }
            return DashManifest(init, urls, chosen.codecs)
        }

        val tpl = chosen.segTemplate ?: return null
        if (tpl.media.isBlank()) return null

        val initUrl = if (tpl.initialization.isNotBlank()) {
            resolveDashUrl(
                chosen.baseUrl,
                expandTemplate(tpl.initialization, chosen.id, chosen.bandwidth, 0L, 0L)
            )
        } else {
            ""
        }

        val mediaUrls = mutableListOf<String>()
        val timescale = max(1L, tpl.timescale)
        if (tpl.timeline.isNotEmpty()) {
            var curTime = 0L
            var segNum = tpl.startNumber
            val maxTime = if (totalDurSec > 0.0) (totalDurSec * timescale.toDouble()) else 0.0
            for (s in tpl.timeline) {
                if (s.t != null) curTime = s.t
                val repeats = when {
                    s.r >= 0L -> s.r
                    maxTime > curTime && s.d > 0L -> (ceil((maxTime - curTime) / s.d.toDouble()).toLong() - 1L).coerceAtLeast(0L)
                    else -> 0L
                }
                val totalCount = (repeats + 1L).coerceAtMost((MAX_SEGMENTS - mediaUrls.size).toLong())
                for (k in 0L until totalCount) {
                    val rel = expandTemplate(tpl.media, chosen.id, chosen.bandwidth, segNum, curTime)
                    mediaUrls.add(resolveDashUrl(chosen.baseUrl, rel))
                    segNum++
                    curTime += s.d
                    if (mediaUrls.size >= MAX_SEGMENTS) break
                }
                if (mediaUrls.size >= MAX_SEGMENTS) break
            }
        } else if (tpl.duration > 0L && totalDurSec > 0.0) {
            val segDurSec = tpl.duration.toDouble() / timescale.toDouble()
            val count = ceil(totalDurSec / segDurSec).toInt().coerceIn(0, MAX_SEGMENTS)
            for (i in 0 until count) {
                val num = tpl.startNumber + i
                val time = i.toLong() * tpl.duration
                val rel = expandTemplate(tpl.media, chosen.id, chosen.bandwidth, num, time)
                mediaUrls.add(resolveDashUrl(chosen.baseUrl, rel))
            }
        }

        return if (mediaUrls.isEmpty()) null else DashManifest(initUrl, mediaUrls, chosen.codecs)
    }

    private fun parseIsoDurationSec(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val m = Regex("""PT(?:(\d+(?:\.\d+)?)H)?(?:(\d+(?:\.\d+)?)M)?(?:(\d+(?:\.\d+)?)S)?""").find(raw) ?: return 0.0
        val h = m.groupValues[1].toDoubleOrNull() ?: 0.0
        val min = m.groupValues[2].toDoubleOrNull() ?: 0.0
        val s = m.groupValues[3].toDoubleOrNull() ?: 0.0
        return h * 3600.0 + min * 60.0 + s
    }

    private fun expandTemplate(template: String, repId: String, bandwidth: Long, number: Long, time: Long): String {
        val sentinel = "\u0000"
        var out = template.replace("$$", sentinel)
        out = out.replace("\$RepresentationID\$", repId)
        out = out.replace("\$Bandwidth\$", bandwidth.toString())
        out = Regex("""\$(Number|Time)(?:%0(\d+)d)?\$""").replace(out) { m ->
            val v = if (m.groupValues[1] == "Number") number else time
            val width = m.groupValues[2].toIntOrNull()
            if (width != null && width > 0) v.toString().padStart(width, '0') else v.toString()
        }
        return out.replace(sentinel, "$")
    }

    private fun resolveDashUrl(base: String, rel: String): String {
        val r = rel.trim()
        if (r.startsWith("http://") || r.startsWith("https://")) return r
        if (r.startsWith("//")) return "https:$r"
        if (base.isBlank()) return r
        return try {
            URI(base).resolve(r).toString()
        } catch (_: Exception) {
            if (base.endsWith("/")) "$base$r" else "$base/$r"
        }
    }

    fun isFlacBytes(head: ByteArray): Boolean {
        return head.size >= 4 &&
            head[0] == 0x66.toByte() &&
            head[1] == 0x4C.toByte() &&
            head[2] == 0x61.toByte() &&
            head[3] == 0x43.toByte()
    }

    fun extractStreamInfoFromInit(initBytes: ByteArray): ByteArray? {
        val range = findDfLaPayload(initBytes, 0, initBytes.size) ?: return null
        val (s, e) = range
        if (s + 4 >= e) return null
        var off = s + 4 // skip FullBox version & flags
        while (off + 4 <= e) {
            val hdr = initBytes[off].toInt() and 0xFF
            val isLast = (hdr and 0x80) != 0
            val blockType = hdr and 0x7F
            val len = readU24BE(initBytes, off + 1)
            off += 4
            if (off + len > e) break
            if (blockType == 0 && len == 34) {
                return initBytes.copyOfRange(off, off + 34)
            }
            off += len
            if (isLast) break
        }
        return null
    }

    private fun findDfLaPayload(data: ByteArray, start: Int, end: Int): Pair<Int, Int>? {
        var pos = start
        while (pos + 8 <= end) {
            val size32 = readU32BE(data, pos)
            val type = String(data, pos + 4, 4, StandardCharsets.US_ASCII)
            var headerSize = 8
            val boxSize: Long = when (size32) {
                0L -> (end - pos).toLong()
                1L -> {
                    if (pos + 16 > end) return null
                    headerSize = 16
                    readU64BE(data, pos + 8)
                }
                else -> size32
            }
            if (boxSize < headerSize || pos + boxSize > end) return null
            val pStart = pos + headerSize
            val pEnd = (pos + boxSize).toInt()
            if (type == "dfLa") return pStart to pEnd
            val nested = when (type) {
                "moov", "trak", "mdia", "minf", "stbl" -> findDfLaPayload(data, pStart, pEnd)
                "stsd" -> if (pStart + 8 < pEnd) findDfLaPayload(data, pStart + 8, pEnd) else null
                "fLaC" -> if (pStart + 28 < pEnd) findDfLaPayload(data, pStart + 28, pEnd) else null
                else -> null
            }
            if (nested != null) return nested
            pos = pEnd
        }
        return null
    }

    fun segmentHasMdat(segFile: File): Boolean {
        if (!segFile.exists() || segFile.length() < 8L) return false
        BufferedInputStream(FileInputStream(segFile), 16 * 1024).use { inp ->
            val hdr = ByteArray(8)
            val ext = ByteArray(8)
            var pos = 0L
            val total = segFile.length()
            while (pos + 8L <= total) {
                if (!readFully(inp, hdr, 0, 8)) return false
                val size32 = readU32BE(hdr, 0)
                val type = String(hdr, 4, 4, StandardCharsets.US_ASCII)
                var headerSize = 8L
                val boxSize = when (size32) {
                    0L -> total - pos
                    1L -> {
                        if (!readFully(inp, ext, 0, 8)) return false
                        headerSize = 16L
                        readU64BE(ext, 0)
                    }
                    else -> size32
                }
                if (boxSize < headerSize || pos + boxSize > total) return false
                if (type == "mdat" && boxSize > headerSize) return true
                val skip = boxSize - headerSize
                if (!skipFully(inp, skip)) return false
                pos += boxSize
            }
        }
        return false
    }

    fun writeTaggedFlacFromDash(
        streamInfo: ByteArray,
        segFiles: List<File>,
        tags: Map<String, String>,
        coverBytes: ByteArray?,
        coverMime: String?,
        out: OutputStream
    ): Long {
        val vorbis = buildVorbisComment(tags)
        val pic = buildPictureBlock(coverBytes, coverMime)

        out.write(byteArrayOf(0x66, 0x4C, 0x61, 0x43)) // "fLaC"
        writeFlacMetaBlock(out, type = 0, isLast = false, payload = streamInfo)
        writeFlacMetaBlock(out, type = 4, isLast = (pic == null), payload = vorbis)
        if (pic != null) {
            writeFlacMetaBlock(out, type = 6, isLast = true, payload = pic)
        }

        val copyBuf = ByteArray(COPY_BUF_SIZE)
        var totalMdat = 0L
        for (sf in segFiles) {
            totalMdat += copyMdatPayloads(sf, out, copyBuf)
        }
        return totalMdat
    }

    private fun copyMdatPayloads(segFile: File, out: OutputStream, copyBuf: ByteArray): Long {
        val total = segFile.length()
        if (total < 8L) return 0L
        var written = 0L
        BufferedInputStream(FileInputStream(segFile), COPY_BUF_SIZE).use { inp ->
            val hdr = ByteArray(8)
            val ext = ByteArray(8)
            var pos = 0L
            while (pos + 8L <= total) {
                if (!readFully(inp, hdr, 0, 8)) break
                val size32 = readU32BE(hdr, 0)
                val type = String(hdr, 4, 4, StandardCharsets.US_ASCII)
                var headerSize = 8L
                val boxSize = when (size32) {
                    0L -> total - pos
                    1L -> {
                        if (!readFully(inp, ext, 0, 8)) break
                        headerSize = 16L
                        readU64BE(ext, 0)
                    }
                    else -> size32
                }
                if (boxSize < headerSize || pos + boxSize > total) break
                val payloadLen = boxSize - headerSize
                if (type == "mdat") {
                    var rem = payloadLen
                    while (rem > 0L) {
                        val toRead = minOf(rem, copyBuf.size.toLong()).toInt()
                        val n = inp.read(copyBuf, 0, toRead)
                        if (n <= 0) return written
                        out.write(copyBuf, 0, n)
                        written += n
                        rem -= n
                    }
                } else {
                    if (!skipFully(inp, payloadLen)) break
                }
                pos += boxSize
            }
        }
        return written
    }

    fun writeTaggedFlacFromDirectFile(
        srcFile: File,
        tags: Map<String, String>,
        coverBytes: ByteArray?,
        coverMime: String?,
        out: OutputStream
    ): Boolean {
        if (srcFile.length() < 42L) return false
        BufferedInputStream(FileInputStream(srcFile), COPY_BUF_SIZE).use { inp ->
            val magic = ByteArray(4)
            if (!readFully(inp, magic, 0, 4) || !isFlacBytes(magic)) return false

            val preserved = mutableListOf<Pair<Int, ByteArray>>()
            val hdr = ByteArray(4)
            var isLast = false
            while (!isLast) {
                if (!readFully(inp, hdr, 0, 4)) return false
                val b0 = hdr[0].toInt() and 0xFF
                isLast = (b0 and 0x80) != 0
                val blockType = b0 and 0x7F
                val len = ((hdr[1].toInt() and 0xFF) shl 16) or
                    ((hdr[2].toInt() and 0xFF) shl 8) or
                    (hdr[3].toInt() and 0xFF)
                if (len < 0 || len > 16_777_215) return false
                if (blockType == 1 || blockType == 4 || blockType == 6) {
                    if (!skipFully(inp, len.toLong())) return false
                } else {
                    val data = ByteArray(len)
                    if (len > 0 && !readFully(inp, data, 0, len)) return false
                    preserved.add(blockType to data)
                }
            }

            val vorbis = buildVorbisComment(tags)
            val pic = buildPictureBlock(coverBytes, coverMime)

            out.write(byteArrayOf(0x66, 0x4C, 0x61, 0x43))
            for ((bType, payload) in preserved) {
                writeFlacMetaBlock(out, bType, isLast = false, payload = payload)
            }
            writeFlacMetaBlock(out, type = 4, isLast = (pic == null), payload = vorbis)
            if (pic != null) {
                writeFlacMetaBlock(out, type = 6, isLast = true, payload = pic)
            }

            val buf = ByteArray(COPY_BUF_SIZE)
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
            }
        }
        return true
    }

    private fun writeFlacMetaBlock(out: OutputStream, type: Int, isLast: Boolean, payload: ByteArray) {
        out.write((if (isLast) 0x80 else 0) or (type and 0x7F))
        writeU24BE(out, payload.size)
        out.write(payload)
    }

    private fun buildVorbisComment(tags: Map<String, String>): ByteArray {
        val entries = mutableListOf<String>()
        fun add(vorbisKey: String, vararg tagKeys: String) {
            for (k in tagKeys) {
                val v = tags[k]?.trim().orEmpty()
                if (v.isNotEmpty() && !(vorbisKey in setOf("TRACKNUMBER", "DISCNUMBER", "TOTALTRACKS", "TOTALDISCS") && v == "0")) {
                    entries.add("$vorbisKey=$v")
                    return
                }
            }
        }
        add("TITLE", "title")
        add("ARTIST", "artist")
        add("ALBUM", "album")
        add("ALBUMARTIST", "album_artist", "albumartist")
        add("TRACKNUMBER", "track_number", "track", "tracknumber")
        add("TOTALTRACKS", "track_total", "total_tracks", "totaltracks")
        add("DISCNUMBER", "disc_number", "disc", "discnumber")
        add("TOTALDISCS", "disc_total", "total_discs", "totaldiscs")
        add("DATE", "date", "release_date", "year")
        add("ISRC", "isrc")
        add("GENRE", "genre")
        add("COPYRIGHT", "copyright")
        add("COMPOSER", "composer")
        add("LABEL", "label")
        add("LYRICS", "lyrics")
        add("COMMENT", "comment")
        add("REPLAYGAIN_TRACK_GAIN", "replaygain_track_gain")
        add("REPLAYGAIN_TRACK_PEAK", "replaygain_track_peak")

        val out = ByteArrayOutputStream()
        val vendor = "TidoNative".toByteArray(StandardCharsets.UTF_8)
        writeU32LE(out, vendor.size)
        out.write(vendor)
        writeU32LE(out, entries.size)
        for (e in entries) {
            val b = e.toByteArray(StandardCharsets.UTF_8)
            writeU32LE(out, b.size)
            out.write(b)
        }
        return out.toByteArray()
    }

    private fun buildPictureBlock(coverBytes: ByteArray?, fallbackMime: String?): ByteArray? {
        if (coverBytes == null || coverBytes.isEmpty() || coverBytes.size > MAX_COVER_BYTES) return null
        val mime = detectImageMime(coverBytes, fallbackMime).toByteArray(StandardCharsets.UTF_8)
        val out = ByteArrayOutputStream(32 + mime.size + coverBytes.size)
        writeU32BE(out, 3) // front cover
        writeU32BE(out, mime.size)
        out.write(mime)
        writeU32BE(out, 0) // description length
        writeU32BE(out, 0) // width
        writeU32BE(out, 0) // height
        writeU32BE(out, 0) // color depth
        writeU32BE(out, 0) // indexed colors
        writeU32BE(out, coverBytes.size)
        out.write(coverBytes)
        return out.toByteArray()
    }

    private fun detectImageMime(bytes: ByteArray, fallback: String?): String {
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        ) return "image/jpeg"
        if (bytes.size >= 8 &&
            (bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) return "image/png"
        if (bytes.size >= 12 &&
            String(bytes, 0, 4, StandardCharsets.US_ASCII) == "RIFF" &&
            String(bytes, 8, 4, StandardCharsets.US_ASCII) == "WEBP"
        ) return "image/webp"
        val fb = fallback?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        return if (fb.startsWith("image/")) fb else "image/jpeg"
    }

    private fun readU24BE(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0xFF) shl 16) or
            ((b[off + 1].toInt() and 0xFF) shl 8) or
            (b[off + 2].toInt() and 0xFF)

    private fun readU32BE(b: ByteArray, off: Int): Long =
        ((b[off].toLong() and 0xFFL) shl 24) or
            ((b[off + 1].toLong() and 0xFFL) shl 16) or
            ((b[off + 2].toLong() and 0xFFL) shl 8) or
            (b[off + 3].toLong() and 0xFFL)

    private fun readU64BE(b: ByteArray, off: Int): Long =
        (readU32BE(b, off) shl 32) or readU32BE(b, off + 4)

    private fun writeU24BE(out: OutputStream, v: Int) {
        out.write((v ushr 16) and 0xFF)
        out.write((v ushr 8) and 0xFF)
        out.write(v and 0xFF)
    }

    private fun writeU32BE(out: OutputStream, v: Int) {
        out.write((v ushr 24) and 0xFF)
        out.write((v ushr 16) and 0xFF)
        out.write((v ushr 8) and 0xFF)
        out.write(v and 0xFF)
    }

    private fun writeU32LE(out: OutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v ushr 8) and 0xFF)
        out.write((v ushr 16) and 0xFF)
        out.write((v ushr 24) and 0xFF)
    }

    private fun readFully(inp: InputStream, buf: ByteArray, off: Int, len: Int): Boolean {
        var total = 0
        while (total < len) {
            val n = inp.read(buf, off + total, len - total)
            if (n <= 0) return false
            total += n
        }
        return true
    }

    private fun skipFully(inp: InputStream, count: Long): Boolean {
        var rem = count
        val scratch = ByteArray(4096)
        while (rem > 0L) {
            val skipped = inp.skip(rem)
            if (skipped > 0L) {
                rem -= skipped
            } else {
                val n = inp.read(scratch, 0, minOf(rem, scratch.size.toLong()).toInt())
                if (n <= 0) return false
                rem -= n
            }
        }
        return true
    }
}
