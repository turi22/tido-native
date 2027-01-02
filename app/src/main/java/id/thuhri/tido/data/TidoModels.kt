package id.thuhri.tido.data

enum class AudioQualityOption(
    val apiValue: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    LOW("low", "Low (AAC)", "LOW", "Hemat kuota (~96 kbps)"),
    HIGH("high", "High (AAC)", "HIGH", "Seimbang (~320 kbps)"),
    LOSSLESS("lossless", "Lossless (FLAC)", "FLAC", "Kualitas CD 16-bit / 44.1 kHz"),
    HI_RES("hi_res_lossless", "Hi-Res Lossless", "HI-RES", "Master hingga 24-bit / 192 kHz");

    companion object {
        fun fromApi(value: String?): AudioQualityOption =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: LOSSLESS
    }
}

data class UserProfile(
    val username: String,
    val displayName: String,
    val role: String,
    val unlimited: Boolean,
    val permanent: Boolean,
    val remaining: Int?,
    val dailyLimit: Int?,
    val expiresAt: String,
    val allowDownload: Boolean
)

data class TrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String = "",
    val album: String = "",
    val albumId: String = "",
    val durationSec: Int = 0,
    val cover: String = ""
)

data class AlbumItem(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String = "",
    val year: String = "",
    val cover: String = ""
)

data class ArtistItem(
    val id: String,
    val name: String,
    val picture: String = ""
)

data class PlaylistItem(
    val id: String,
    val name: String,
    val tracks: List<TrackItem> = emptyList(),
    val isLiked: Boolean = false
)

data class LibraryState(
    val playlists: List<PlaylistItem> = emptyList(),
    val albums: List<AlbumItem> = emptyList(),
    val artists: List<ArtistItem> = emptyList()
) {
    fun isLiked(trackId: String): Boolean =
        playlists.firstOrNull { it.isLiked || it.id == "liked" }
            ?.tracks?.any { it.id == trackId } == true

    fun isAlbumSaved(albumId: String): Boolean = albums.any { it.id == albumId }
    fun isArtistSaved(artistId: String): Boolean = artists.any { it.id == artistId }
}

enum class HomeCardKind { TRACK, ALBUM, ARTIST, PLAYLIST, MIX }

data class HomeCard(
    val id: String,
    val kind: HomeCardKind,
    val title: String,
    val subtitle: String,
    val cover: String,
    val track: TrackItem? = null,
    val album: AlbumItem? = null,
    val artist: ArtistItem? = null
)

data class HomeSection(
    val title: String,
    val items: List<HomeCard>
)

data class HomeData(
    val personalSeed: String = "",
    val personalTracks: List<TrackItem> = emptyList(),
    val sections: List<HomeSection> = emptyList(),
    val featuredTracks: List<TrackItem> = emptyList()
)

data class SearchResult(
    val tracks: List<TrackItem> = emptyList(),
    val albums: List<AlbumItem> = emptyList(),
    val artists: List<ArtistItem> = emptyList()
)

data class DetailPayload(
    val kind: String,
    val id: String,
    val title: String,
    val subtitle: String,
    val cover: String,
    val year: String = "",
    val artistId: String = "",
    val tracks: List<TrackItem> = emptyList(),
    val albums: List<AlbumItem> = emptyList()
)

data class StreamData(
    val trackId: String,
    val title: String,
    val artist: String,
    val audioQuality: String,
    val isAac: Boolean,
    val bitDepth: Int,
    val sampleRate: Int,
    val bitrateKbps: Int,
    val manifestMimeType: String,
    val urls: List<String>,
    val dashXml: String,
    val unlimited: Boolean,
    val remaining: Int?,
    val dailyLimit: Int?
)

data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val spaceAfter: Boolean = true
)

data class LyricLine(
    val text: String,
    val startMs: Long,
    val words: List<LyricWord> = emptyList()
)

data class LyricsData(
    val ok: Boolean = false,
    val trackId: String = "",
    val mode: String = "none",
    val source: String = "",
    val sourceLabel: String = "",
    val rtl: Boolean = false,
    val lines: List<LyricLine> = emptyList(),
    val plain: String = ""
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Unauthorized(val message: String = "Sesi berakhir, silakan login ulang") : ApiResult<Nothing>()
    data class Error(val message: String, val code: Int = 0) : ApiResult<Nothing>()
}

data class MotionCoverData(
    val url: String = "",
    val type: String = "",
    val source: String = ""
)

data class MotionPaletteData(
    val ok: Boolean = false,
    val mono: Boolean = false,
    val accentHex: String = "",
    val rgb: String = "",
    val softHex: String = "",
    val fgHex: String = "",
    val posterDataUrl: String = ""
)

data class DownloadPrepareData(
    val trackId: String,
    val url: String = "",
    val isDash: Boolean = false,
    val manifestXml: String = "",
    val isAac: Boolean = false,
    val audioQuality: String = "LOSSLESS",
    val bitDepth: Int = 16,
    val sampleRate: Int = 44100,
    val tags: Map<String, String> = emptyMap(),
    val unlimited: Boolean = false,
    val remaining: Int? = null,
    val dailyLimit: Int? = null
)
