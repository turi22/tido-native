package id.thuhri.tido.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.max
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class TidoApiClient(context: Context) {
    private val appCtx = context.applicationContext
    val cookieJar = PersistentCookieJar(appCtx)

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val noRedirectClient: OkHttpClient = httpClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun hasSessionCookie(): Boolean = cookieJar.hasAnyCookieFor(ALLOWED_HOST)

    suspend fun login(username: String, password: String): ApiResult<Pair<UserProfile, LibraryState>> =
        withContext(Dispatchers.IO) {
            try {
                val form = FormBody.Builder()
                    .add("username", username.trim())
                    .add("password", password)
                    .build()
                val req = Request.Builder()
                    .url("$BASE_URL/login")
                    .post(form)
                    .header("User-Agent", USER_AGENT)
                    .build()
                noRedirectClient.newCall(req).execute().use { resp ->
                    val loc = resp.header("Location").orEmpty()
                    val err = extractQueryParam(loc, "err")
                    if (!err.isNullOrBlank()) {
                        return@withContext ApiResult.Error(err, resp.code)
                    }
                    if (resp.code >= 400) {
                        return@withContext ApiResult.Error("Login gagal (${resp.code})", resp.code)
                    }
                }
                fetchMeAndLibraryInternal()
            } catch (e: Exception) {
                ApiResult.Error("Gagal menghubungi server: ${e.message ?: "kesalahan jaringan"}")
            }
        }

    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$BASE_URL/logout")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().close()
        }
        cookieJar.clearAll()
    }

    suspend fun fetchMeAndLibrary(): ApiResult<Pair<UserProfile, LibraryState>> =
        withContext(Dispatchers.IO) { fetchMeAndLibraryInternal() }

    private fun fetchMeAndLibraryInternal(): ApiResult<Pair<UserProfile, LibraryState>> {
        return when (val r = execJson("GET", "/api/web/me", null)) {
            is ApiResult.Success -> {
                val o = r.data
                val user = UserProfile(
                    username = o.optString("username", ""),
                    displayName = o.optString("display_name", o.optString("username", "")),
                    role = o.optString("role", "user"),
                    unlimited = o.optBoolean("unlimited", false),
                    permanent = o.optBoolean("permanent", false),
                    remaining = if (o.isNull("remaining")) null else o.optInt("remaining", 0),
                    dailyLimit = if (o.isNull("daily_limit")) null else o.optInt("daily_limit", 0),
                    expiresAt = o.optString("expires_at", ""),
                    allowDownload = o.optBoolean("allow_download", true)
                )
                val lib = parseLibrary(o.optJSONObject("library"))
                ApiResult.Success(user to lib)
            }
            is ApiResult.Unauthorized -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun fetchRecommendations(
        savedTracks: List<TrackItem> = emptyList(),
        forceRefresh: Boolean = false
    ): ApiResult<HomeData> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("force_refresh", forceRefresh)
            if (savedTracks.isNotEmpty()) {
                val arr = JSONArray()
                savedTracks.take(20).forEach { arr.put(trackToJson(it)) }
                put("saved_tracks", arr)
            }
        }
        when (val r = execJson("POST", "/api/web/recommendations", body)) {
            is ApiResult.Success -> {
                val o = r.data
                val personal = parseTrackArray(o.optJSONArray("personal_tracks"))
                val featured = parseTrackArray(o.optJSONArray("featured_tracks"))
                val sections = parseHomeSections(o.optJSONArray("sections"))
                ApiResult.Success(
                    HomeData(
                        personalSeed = o.optString("personal_seed", ""),
                        personalTracks = personal,
                        sections = sections,
                        featuredTracks = featured
                    )
                )
            }
            is ApiResult.Unauthorized -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun search(query: String): ApiResult<SearchResult> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        when (val r = execJson("GET", "/api/web/search?q=$q", null)) {
            is ApiResult.Success -> {
                val o = r.data
                ApiResult.Success(
                    SearchResult(
                        tracks = parseTrackArray(o.optJSONArray("tracks")),
                        albums = parseAlbumArray(o.optJSONArray("albums")),
                        artists = parseArtistArray(o.optJSONArray("artists"))
                    )
                )
            }
            is ApiResult.Unauthorized -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun fetchAlbumDetail(albumId: String): ApiResult<DetailPayload> = withContext(Dispatchers.IO) {
        when (val r = execJson("GET", "/api/web/album/$albumId", null)) {
            is ApiResult.Success -> {
                val o = r.data
                val albObj = o.optJSONObject("album") ?: o
                val cover = resolveUrl(
                    albObj.optString("cover").ifBlank { albObj.optString("image") }
                        .ifBlank { o.optString("cover") }
                )
                val artistName = optArtistName(albObj).ifBlank { optArtistName(o) }
                val tracks = parseTrackArray(o.optJSONArray("tracks"), defaultCover = cover, defaultArtist = artistName)
                ApiResult.Success(
                    DetailPayload(
                        kind = "album",
                        id = albObj.optString("id", albumId).ifBlank { albumId },
                        title = albObj.optString("title", albObj.optString("name", "Album")),
                        subtitle = artistName.ifBlank { "Album" },
                        cover = cover,
                        year = albObj.optString("year", albObj.optString("release_date", "").take(4)),
                        artistId = albObj.optString("artist_id", ""),
                        tracks = tracks
                    )
                )
            }
            is ApiResult.Unauthorized -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun fetchArtistDetail(artistId: String): ApiResult<DetailPayload> = withContext(Dispatchers.IO) {
        when (val r = execJson("GET", "/api/web/artist/$artistId", null)) {
            is ApiResult.Success -> {
                val o = r.data
                val artObj = o.optJSONObject("artist") ?: o
                val name = artObj.optString("name", artObj.optString("title", "Artis"))
                val pic = resolveUrl(
                    artObj.optString("picture").ifBlank { artObj.optString("cover") }
                        .ifBlank { o.optString("picture") }
                )
                val tracks = parseTrackArray(
                    o.optJSONArray("top_tracks") ?: o.optJSONArray("tracks"),
                    defaultArtist = name,
                    defaultCover = pic
                )
                val albums = parseAlbumArray(o.optJSONArray("albums"), defaultArtist = name)
                ApiResult.Success(
                    DetailPayload(
                        kind = "artist",
                        id = artObj.optString("id", artistId).ifBlank { artistId },
                        title = name,
                        subtitle = "Artis",
                        cover = pic,
                        artistId = artistId,
                        tracks = tracks,
                        albums = albums
                    )
                )
            }
            is ApiResult.Unauthorized -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun fetchCollectionDetail(kind: String, itemId: String, fallbackTitle: String, fallbackCover: String): ApiResult<DetailPayload> =
        withContext(Dispatchers.IO) {
            val safeKind = kind.lowercase().let { if (it in listOf("mix", "playlist", "artist")) it else "playlist" }
            val encId = URLEncoder.encode(itemId, "UTF-8")
            when (val r = execJson("GET", "/api/web/collection/$safeKind/$encId", null)) {
                is ApiResult.Success -> {
                    val o = r.data
                    val cover = resolveUrl(
                        o.optString("cover").ifBlank { o.optString("image") }.ifBlank { fallbackCover }
                    )
                    ApiResult.Success(
                        DetailPayload(
                            kind = safeKind,
                            id = itemId,
                            title = o.optString("title", o.optString("name", fallbackTitle)).ifBlank { fallbackTitle },
                            subtitle = o.optString("subtitle", o.optString("description", safeKind.replaceFirstChar { it.uppercase() })),
                            cover = cover,
                            tracks = parseTrackArray(o.optJSONArray("tracks"), defaultCover = cover)
                        )
                    )
                }
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun fetchRadio(trackId: String): ApiResult<List<TrackItem>> = withContext(Dispatchers.IO) {
        when (val r = execJson("GET", "/api/web/radio/$trackId", null)) {
            is ApiResult.Success -> ApiResult.Success(parseTrackArray(r.data.optJSONArray("tracks")))
            is ApiResult.Unauthorized -> r
            is ApiResult.Error -> r
        }
    }

    suspend fun prepareDownload(track: TrackItem, quality: String): ApiResult<DownloadPrepareData> =
        withContext(Dispatchers.IO) {
            val meta = JSONObject().apply {
                put("id", track.id)
                put("title", track.title)
                put("artist", track.artist)
                put("artist_id", track.artistId)
                put("album", track.album)
                put("album_id", track.albumId)
                put("duration", track.durationSec)
                put("cover", track.cover)
            }
            val body = JSONObject().apply {
                put("quality", quality)
                put("meta", meta)
            }
            val encodedId = URLEncoder.encode(track.id, "UTF-8")
            when (val r = execJson("POST", "/api/web/download/$encodedId", body)) {
                is ApiResult.Success -> {
                    val o = r.data
                    val tagsObj = o.optJSONObject("tags") ?: JSONObject()
                    val tags = HashMap<String, String>()
                    val keys = tagsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = tagsObj.opt(k)
                        if (v != null && v != JSONObject.NULL) {
                            val str = v.toString().trim()
                            if (str.isNotEmpty()) tags[k] = str
                        }
                    }
                    val unlimited = o.optBoolean("unlimited", false)
                    val rem = if (unlimited || o.isNull("remaining")) null else o.optInt("remaining", 0).coerceAtLeast(0)
                    val lim = if (unlimited || o.isNull("daily_limit")) null else o.optInt("daily_limit", 0).coerceAtLeast(0)
                    ApiResult.Success(
                        DownloadPrepareData(
                            trackId = o.optString("track_id", track.id),
                            url = o.optString("url", "").trim(),
                            isDash = o.optBoolean("is_dash", false),
                            manifestXml = o.optString("manifest_xml", ""),
                            isAac = o.optBoolean("is_aac", false),
                            audioQuality = o.optString("audio_quality", "LOSSLESS"),
                            bitDepth = o.optInt("bit_depth", 16),
                            sampleRate = o.optInt("sample_rate", 44100),
                            tags = tags,
                            unlimited = unlimited,
                            remaining = rem,
                            dailyLimit = lim
                        )
                    )
                }
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun fetchStream(trackId: String, quality: String, forceRefresh: Boolean = false): ApiResult<StreamData> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("quality", quality)
                put("force_refresh", forceRefresh)
            }
            when (val r = execJson("POST", "/api/web/stream/$trackId", body)) {
                is ApiResult.Success -> {
                    val o = r.data
                    val urlsArr = o.optJSONArray("urls")
                    val urls = ArrayList<String>()
                    if (urlsArr != null) {
                        for (i in 0 until urlsArr.length()) {
                            val u = urlsArr.optString(i, "").trim()
                            if (u.isNotEmpty()) urls.add(u)
                        }
                    }
                    ApiResult.Success(
                        StreamData(
                            trackId = o.optString("track_id", trackId),
                            title = o.optString("title", ""),
                            artist = o.optString("artist", ""),
                            audioQuality = o.optString("audio_quality", ""),
                            isAac = o.optBoolean("is_aac", false),
                            bitDepth = o.optInt("bit_depth", 16),
                            sampleRate = o.optInt("sample_rate", 44100),
                            bitrateKbps = o.optInt("bitrate_kbps", 0),
                            manifestMimeType = o.optString("manifest_mime_type", ""),
                            urls = urls,
                            dashXml = o.optString("dash_xml", ""),
                            unlimited = o.optBoolean("unlimited", false),
                            remaining = if (o.isNull("remaining")) null else o.optInt("remaining", 0),
                            dailyLimit = if (o.isNull("daily_limit")) null else o.optInt("daily_limit", 0)
                        )
                    )
                }
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun fetchLyrics(
        track: TrackItem,
        forceRefresh: Boolean = false,
        preferredSource: String = ""
    ): ApiResult<LyricsData> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("track_id", track.id)
                put("title", track.title)
                put("artist", track.artist)
                put("album", track.album)
                put("duration", track.durationSec)
                put("force_refresh", forceRefresh)
                if (preferredSource.isNotBlank()) put("preferred_source", preferredSource.trim().lowercase())
            }
            when (val r = execJson("POST", "/api/web/lyrics", body)) {
                is ApiResult.Success -> ApiResult.Success(parseLyrics(r.data, track.id))
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun toggleLiked(track: TrackItem): ApiResult<Pair<Boolean, LibraryState>> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("op", "toggle_liked")
                put("track", trackToJson(track))
            }
            when (val r = execJson("POST", "/api/web/library", body)) {
                is ApiResult.Success -> {
                    val liked = r.data.optBoolean("liked", false)
                    val lib = parseLibrary(r.data.optJSONObject("library"))
                    ApiResult.Success(liked to lib)
                }
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun toggleAlbumSaved(album: AlbumItem): ApiResult<Pair<Boolean, LibraryState>> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("op", "toggle_album")
                put("album", JSONObject().apply {
                    put("id", album.id)
                    put("title", album.title)
                    put("artist", album.artist)
                    put("artist_id", album.artistId)
                    put("year", album.year)
                    put("cover", album.cover)
                })
            }
            when (val r = execJson("POST", "/api/web/library", body)) {
                is ApiResult.Success -> ApiResult.Success(r.data.optBoolean("saved", false) to parseLibrary(r.data.optJSONObject("library")))
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun toggleArtistSaved(artist: ArtistItem): ApiResult<Pair<Boolean, LibraryState>> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("op", "toggle_artist")
                put("artist", JSONObject().apply {
                    put("id", artist.id)
                    put("name", artist.name)
                    put("picture", artist.picture)
                })
            }
            when (val r = execJson("POST", "/api/web/library", body)) {
                is ApiResult.Success -> ApiResult.Success(r.data.optBoolean("saved", false) to parseLibrary(r.data.optJSONObject("library")))
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun createPlaylist(name: String): ApiResult<LibraryState> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("op", "create_playlist")
                put("name", name.trim().take(60))
            }
            when (val r = execJson("POST", "/api/web/library", body)) {
                is ApiResult.Success -> ApiResult.Success(parseLibrary(r.data.optJSONObject("library")))
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun deletePlaylist(playlistId: String): ApiResult<LibraryState> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("op", "delete_playlist")
                put("playlist_id", playlistId)
            }
            when (val r = execJson("POST", "/api/web/library", body)) {
                is ApiResult.Success -> ApiResult.Success(parseLibrary(r.data.optJSONObject("library")))
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun addTrackToPlaylist(playlistId: String, track: TrackItem): ApiResult<LibraryState> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("op", "add_track_playlist")
                put("playlist_id", playlistId)
                put("track", trackToJson(track))
            }
            when (val r = execJson("POST", "/api/web/library", body)) {
                is ApiResult.Success -> ApiResult.Success(parseLibrary(r.data.optJSONObject("library")))
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): ApiResult<LibraryState> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("op", "remove_track_playlist")
                put("playlist_id", playlistId)
                put("track_id", trackId)
            }
            when (val r = execJson("POST", "/api/web/library", body)) {
                is ApiResult.Success -> ApiResult.Success(parseLibrary(r.data.optJSONObject("library")))
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun fetchMotionCover(source: String, track: TrackItem): ApiResult<MotionCoverData> =
        withContext(Dispatchers.IO) {
            val encSource = URLEncoder.encode(source.trim().lowercase(), "UTF-8")
            val encTid = URLEncoder.encode(track.id.trim(), "UTF-8")
            val encTitle = URLEncoder.encode(track.title.trim(), "UTF-8")
            val encArtist = URLEncoder.encode(track.artist.trim(), "UTF-8")
            val encAlbum = URLEncoder.encode(track.album.trim(), "UTF-8")
            val path = "/api/web/motion_cover?source=$encSource&track_id=$encTid&title=$encTitle&artist=$encArtist&album=$encAlbum"
            when (val r = execJson("GET", path, null)) {
                is ApiResult.Success -> {
                    val o = r.data
                    ApiResult.Success(
                        MotionCoverData(
                            url = o.optString("url", "").trim(),
                            type = o.optString("type", "").trim(),
                            source = o.optString("source", source).trim()
                        )
                    )
                }
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    suspend fun fetchMotionPalette(rawMotionUrl: String): ApiResult<MotionPaletteData> =
        withContext(Dispatchers.IO) {
            val encUrl = URLEncoder.encode(rawMotionUrl.trim(), "UTF-8")
            when (val r = execJson("GET", "/api/web/motion_palette?url=$encUrl", null)) {
                is ApiResult.Success -> {
                    val o = r.data
                    val ok = o.optBoolean("ok", false)
                    val frames = o.optJSONArray("frames")
                    val fr = if (ok && frames != null && frames.length() > 0) frames.optJSONObject(0) else null
                    if (!ok || fr == null) {
                        ApiResult.Success(MotionPaletteData(ok = false))
                    } else {
                        val rawPoster = o.optString("poster", "").trim()
                        val poster = if (rawPoster.startsWith("data:image/", ignoreCase = true)) {
                            rawPoster
                        } else {
                            fr.optString("amb", "").trim()
                        }
                        ApiResult.Success(
                            MotionPaletteData(
                                ok = true,
                                mono = fr.optBoolean("mono", false),
                                accentHex = fr.optString("accent", "").trim(),
                                rgb = fr.optString("rgb", "").trim(),
                                softHex = fr.optString("soft", "").trim(),
                                fgHex = fr.optString("fg", "").trim(),
                                posterDataUrl = poster
                            )
                        )
                    }
                }
                is ApiResult.Unauthorized -> r
                is ApiResult.Error -> r
            }
        }

    fun motionRequestHeaders(playbackUrl: String): Map<String, String> {
        val headers = LinkedHashMap<String, String>()
        headers["User-Agent"] = USER_AGENT
        if (playbackUrl.startsWith(BASE_URL)) {
            val baseHttpUrl = "$BASE_URL/".toHttpUrlOrNull()
            if (baseHttpUrl != null) {
                val cookie = cookieJar.loadForRequest(baseHttpUrl)
                    .joinToString("; ") { "${it.name}=${it.value}" }
                if (cookie.isNotBlank()) {
                    headers["Cookie"] = cookie
                }
            }
        }
        return headers
    }

    suspend fun fetchCoverBitmap(url: String, targetPx: Int = 128): Bitmap? = withContext(Dispatchers.IO) {
        val resolved = resolveUrl(url)
        if (resolved.isBlank()) return@withContext null
        runCatching {
            val req = Request.Builder().url(resolved).header("User-Agent", USER_AGENT).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                val maxDim = max(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > targetPx * 2) sample *= 2
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
        }.getOrNull()
    }

    private fun execJson(method: String, path: String, body: JSONObject?): ApiResult<JSONObject> {
        return try {
            val builder = Request.Builder()
                .url("$BASE_URL$path")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
            if (method == "POST") {
                val reqBody = (body?.toString() ?: "{}").toRequestBody(jsonMedia)
                builder.post(reqBody)
            } else {
                builder.get()
            }
            httpClient.newCall(builder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    return ApiResult.Unauthorized("Sesi berakhir, silakan login ulang")
                }
                val parsed = runCatching {
                    if (raw.trim().startsWith("[")) JSONObject().put("items", JSONArray(raw))
                    else if (raw.isBlank()) JSONObject()
                    else JSONObject(raw)
                }.getOrElse { JSONObject() }

                if (!resp.isSuccessful) {
                    val msg = parsed.optString("error").ifBlank { "Permintaan gagal (${resp.code})" }
                    return ApiResult.Error(msg, resp.code)
                }
                ApiResult.Success(parsed)
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal memuat data: ${e.message ?: "koneksi bermasalah"}")
        }
    }

    private fun extractQueryParam(urlOrPath: String, key: String): String? {
        val qIdx = urlOrPath.indexOf('?')
        if (qIdx == -1) return null
        val qs = urlOrPath.substring(qIdx + 1).substringBefore('#')
        for (pair in qs.split('&')) {
            val k = pair.substringBefore('=')
            if (k == key) {
                val v = pair.substringAfter('=', "")
                return runCatching { URLDecoder.decode(v, "UTF-8") }.getOrDefault(v)
            }
        }
        return null
    }

    private fun trackToJson(t: TrackItem): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("title", t.title)
        put("artist", t.artist)
        put("artist_id", t.artistId)
        put("album", t.album)
        put("album_id", t.albumId)
        put("duration", t.durationSec)
        put("cover", t.cover)
    }

    private fun parseLibrary(o: JSONObject?): LibraryState {
        if (o == null) return LibraryState()
        val plArr = o.optJSONArray("playlists")
        val playlists = ArrayList<PlaylistItem>()
        if (plArr != null) {
            for (i in 0 until plArr.length()) {
                val p = plArr.optJSONObject(i) ?: continue
                val pid = p.optString("id", "")
                val name = p.optString("name", "Playlist")
                val liked = pid == "liked" || p.optBoolean("is_liked", false) ||
                    name.equals("Lagu yang Disukai", ignoreCase = true)
                playlists.add(
                    PlaylistItem(
                        id = pid,
                        name = name,
                        tracks = parseTrackArray(p.optJSONArray("tracks")),
                        isLiked = liked
                    )
                )
            }
        }
        return LibraryState(
            playlists = playlists,
            albums = parseAlbumArray(o.optJSONArray("albums")),
            artists = parseArtistArray(o.optJSONArray("artists"))
        )
    }

    private fun parseHomeSections(arr: JSONArray?): List<HomeSection> {
        if (arr == null) return emptyList()
        val out = ArrayList<HomeSection>()
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            val title = s.optString("title").ifBlank { s.optString("name") }.ifBlank { s.optString("heading") }.trim()
            if (title.isEmpty()) continue
            val itemsArr = s.optJSONArray("items") ?: s.optJSONArray("tracks") ?: s.optJSONArray("albums") ?: continue
            val sectionType = s.optString("type").ifBlank { s.optString("kind") }.lowercase()
            val cards = ArrayList<HomeCard>()
            for (j in 0 until itemsArr.length()) {
                val item = itemsArr.optJSONObject(j) ?: continue
                parseHomeCard(item, sectionType)?.let { cards.add(it) }
            }
            if (cards.isNotEmpty()) out.add(HomeSection(title = title, items = cards))
        }
        return out
    }

    private fun parseHomeCard(item: JSONObject, sectionHint: String): HomeCard? {
        val rawKind = item.optString("kind").ifBlank { item.optString("type") }.ifBlank { item.optString("item_type") }.ifBlank { sectionHint }.lowercase()
        val id = item.optString("id").ifBlank { item.optString("track_id") }.ifBlank { item.optString("album_id") }
            .ifBlank { item.optString("artist_id") }.ifBlank { item.optString("uuid") }.trim()
        if (id.isEmpty()) return null
        val cover = resolveUrl(
            item.optString("cover").ifBlank { item.optString("image") }
                .ifBlank { item.optString("picture") }.ifBlank { item.optString("poster") }
        )
        val title = item.optString("title").ifBlank { item.optString("name") }.ifBlank { "Untitled" }
        val subtitle = item.optString("subtitle").ifBlank { optArtistName(item) }.ifBlank { item.optString("description") }

        val kind = when {
            rawKind.contains("mix") -> HomeCardKind.MIX
            rawKind.contains("playlist") -> HomeCardKind.PLAYLIST
            rawKind.contains("artist") -> HomeCardKind.ARTIST
            rawKind.contains("album") -> HomeCardKind.ALBUM
            rawKind.contains("track") || rawKind.contains("song") -> HomeCardKind.TRACK
            item.has("duration") && item.optInt("duration", 0) > 0 -> HomeCardKind.TRACK
            item.has("picture") && !item.has("artist") && !item.has("album") -> HomeCardKind.ARTIST
            item.has("year") || item.has("numberOfTracks") -> HomeCardKind.ALBUM
            else -> HomeCardKind.TRACK
        }

        return when (kind) {
            HomeCardKind.TRACK -> {
                val t = parseTrack(item) ?: return null
                HomeCard(id = t.id, kind = kind, title = t.title, subtitle = t.artist, cover = t.cover, track = t)
            }
            HomeCardKind.ALBUM -> {
                val a = parseAlbum(item) ?: return null
                HomeCard(id = a.id, kind = kind, title = a.title, subtitle = a.artist.ifBlank { a.year }, cover = a.cover, album = a)
            }
            HomeCardKind.ARTIST -> {
                val ar = parseArtist(item) ?: return null
                HomeCard(id = ar.id, kind = kind, title = ar.name, subtitle = "Artis", cover = ar.picture, artist = ar)
            }
            HomeCardKind.MIX, HomeCardKind.PLAYLIST -> {
                HomeCard(id = id, kind = kind, title = title, subtitle = subtitle.ifBlank { if (kind == HomeCardKind.MIX) "Mix" else "Playlist" }, cover = cover)
            }
        }
    }

    private fun parseTrackArray(arr: JSONArray?, defaultCover: String = "", defaultArtist: String = ""): List<TrackItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<TrackItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            parseTrack(o, defaultCover, defaultArtist)?.let { out.add(it) }
        }
        return out
    }

    private fun parseTrack(o: JSONObject, defaultCover: String = "", defaultArtist: String = ""): TrackItem? {
        val tid = o.optString("id").ifBlank { o.optString("track_id") }.trim()
        if (tid.isEmpty()) return null
        val albObj = o.optJSONObject("album")
        val albumTitle = albObj?.optString("title").orEmpty().ifBlank { o.optString("album") }.ifBlank { o.optString("album_title") }
        val albumId = albObj?.optString("id").orEmpty().ifBlank { o.optString("album_id") }
        val artistName = optArtistName(o).ifBlank { defaultArtist }.ifBlank { "Unknown Artist" }
        val rawCover = o.optString("cover").ifBlank { o.optString("image") }.ifBlank { o.optString("poster") }.ifBlank { defaultCover }
        return TrackItem(
            id = tid,
            title = o.optString("title").ifBlank { o.optString("name") }.ifBlank { "Unknown Track" },
            artist = artistName,
            artistId = o.optString("artist_id", ""),
            album = albumTitle,
            albumId = albumId,
            durationSec = o.optInt("duration", 0),
            cover = resolveUrl(rawCover)
        )
    }

    private fun parseAlbumArray(arr: JSONArray?, defaultArtist: String = ""): List<AlbumItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<AlbumItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            parseAlbum(o, defaultArtist)?.let { out.add(it) }
        }
        return out
    }

    private fun parseAlbum(o: JSONObject, defaultArtist: String = ""): AlbumItem? {
        val aid = o.optString("id").ifBlank { o.optString("album_id") }.trim()
        if (aid.isEmpty()) return null
        return AlbumItem(
            id = aid,
            title = o.optString("title").ifBlank { o.optString("name") }.ifBlank { "Unknown Album" },
            artist = optArtistName(o).ifBlank { defaultArtist }.ifBlank { "Unknown Artist" },
            artistId = o.optString("artist_id", ""),
            year = o.optString("year", o.optString("release_date", "").take(4)),
            cover = resolveUrl(o.optString("cover").ifBlank { o.optString("image") }.ifBlank { o.optString("poster") })
        )
    }

    private fun parseArtistArray(arr: JSONArray?): List<ArtistItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<ArtistItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            parseArtist(o)?.let { out.add(it) }
        }
        return out
    }

    private fun parseArtist(o: JSONObject): ArtistItem? {
        val aid = o.optString("id").ifBlank { o.optString("artist_id") }.trim()
        if (aid.isEmpty()) return null
        return ArtistItem(
            id = aid,
            name = o.optString("name").ifBlank { o.optString("title") }.ifBlank { "Unknown Artist" },
            picture = resolveUrl(o.optString("picture").ifBlank { o.optString("cover") }.ifBlank { o.optString("image") })
        )
    }

    private fun optArtistName(o: JSONObject): String {
        val direct = o.optString("artist", "")
        if (direct.isNotBlank() && !direct.startsWith("{") && !direct.startsWith("[")) return direct
        o.optJSONObject("artist")?.let { obj ->
            val n = obj.optString("name", "")
            if (n.isNotBlank()) return n
        }
        o.optJSONArray("artists")?.let { arr ->
            val names = (0 until arr.length()).mapNotNull { idx ->
                val el = arr.opt(idx)
                when (el) {
                    is JSONObject -> el.optString("name", "").takeIf { it.isNotBlank() }
                    is String -> el.takeIf { it.isNotBlank() }
                    else -> null
                }
            }
            if (names.isNotEmpty()) return names.joinToString(", ")
        }
        return o.optString("artist_name", "")
    }

    private fun parseLyrics(o: JSONObject, fallbackTid: String): LyricsData {
        val rawLines = o.optJSONArray("lines")
        val mode = o.optString("mode", "none").lowercase()
        val parsedLines = ArrayList<LyricLine>()

        if (rawLines != null && rawLines.length() > 0) {
            var explicitMs = false
            var maxRawTime = 0.0
            var hasFraction = false
            for (i in 0 until rawLines.length()) {
                val ln = rawLines.optJSONObject(i) ?: continue
                if (ln.has("start_ms") || ln.has("time_ms") || ln.has("startMs") || ln.has("t_ms")) {
                    explicitMs = true
                }
                val tv = firstDouble(ln, "start_ms", "time_ms", "startMs", "t_ms", "start", "time", "t")
                if (tv > maxRawTime) maxRawTime = tv
                if (tv % 1.0 != 0.0) hasFraction = true
            }
            val treatAsSec = !explicitMs && (hasFraction || maxRawTime in 0.0..1200.0)

            for (i in 0 until rawLines.length()) {
                val ln = rawLines.optJSONObject(i) ?: continue
                val txt = ln.optString("text", ln.optString("line", ""))
                val rawT = firstDouble(ln, "start_ms", "time_ms", "startMs", "t_ms", "start", "time", "t")
                val startMs = if (explicitMs || !treatAsSec) rawT.toLong() else (rawT * 1000.0).toLong()
                val wordsArr = ln.optJSONArray("words")
                val words = ArrayList<LyricWord>()
                if (wordsArr != null && wordsArr.length() > 0) {
                    val nWords = wordsArr.length()
                    var hasExplicitSp = false
                    var hasRawWs = false
                    for (k in 0 until nWords) {
                        val wo = wordsArr.optJSONObject(k) ?: continue
                        if (wo.has("sp")) hasExplicitSp = true
                        val s = wo.optString("text", wo.optString("word", wo.optString("w", wo.optString("txt", ""))))
                        if (s.isNotEmpty() && (s.first().isWhitespace() || s.last().isWhitespace())) {
                            hasRawWs = true
                        }
                    }
                    for (j in 0 until nWords) {
                        val w = wordsArr.optJSONObject(j) ?: continue
                        val wtRaw = w.optString("text", w.optString("word", w.optString("w", w.optString("txt", ""))))
                        val wt = wtRaw.trim()
                        if (wt.isEmpty()) {
                            if (!hasExplicitSp && words.isNotEmpty()) {
                                val prev = words.last()
                                words[words.lastIndex] = prev.copy(spaceAfter = true)
                            }
                            continue
                        }
                        if (!hasExplicitSp && hasRawWs && wtRaw.first().isWhitespace() && words.isNotEmpty()) {
                            val prev = words.last()
                            words[words.lastIndex] = prev.copy(spaceAfter = true)
                        }
                        val wExplicitMs = w.has("start_ms") || w.has("time_ms") || w.has("startMs") || w.has("t_ms")
                        val wsRaw = firstDouble(w, "start_ms", "time_ms", "startMs", "t_ms", "start", "time", "t")
                        val weRaw = firstDouble(w, "end_ms", "endMs", "e_ms", "end", "e", fallback = wsRaw + if (wExplicitMs || !treatAsSec) 250.0 else 0.25)
                        val ws = if (wExplicitMs || !treatAsSec) wsRaw.toLong() else (wsRaw * 1000.0).toLong()
                        val we = if (wExplicitMs || !treatAsSec) weRaw.toLong() else (weRaw * 1000.0).toLong()
                        val spAfter = when {
                            w.has("sp") -> w.optBoolean("sp", false)
                            hasExplicitSp -> false
                            hasRawWs -> wtRaw.last().isWhitespace()
                            else -> j < nWords - 1
                        }
                        words.add(LyricWord(wt, ws, we.coerceAtLeast(ws + 40L), spAfter))
                    }
                    if (words.isNotEmpty()) {
                        val last = words.last()
                        if (last.spaceAfter) words[words.lastIndex] = last.copy(spaceAfter = false)
                    }
                }
                parsedLines.add(LyricLine(text = txt, startMs = startMs.coerceAtLeast(0L), words = words))
            }
        }

        return LyricsData(
            ok = o.optBoolean("ok", true),
            trackId = o.optString("track_id", fallbackTid),
            mode = mode,
            source = o.optString("source", ""),
            sourceLabel = o.optString("source_label", o.optString("source", "")),
            rtl = o.optBoolean("rtl", false),
            lines = parsedLines,
            plain = o.optString("plain", "")
        )
    }

    private fun firstDouble(o: JSONObject, vararg keys: String, fallback: Double = 0.0): Double {
        for (k in keys) {
            if (o.has(k) && !o.isNull(k)) {
                val v = o.optDouble(k, Double.NaN)
                if (!v.isNaN()) return v
            }
        }
        return fallback
    }

    companion object {
        const val ALLOWED_HOST = "tidal.thuhri.my.id"
        const val BASE_URL = "https://$ALLOWED_HOST"
        private const val USER_AGENT = "TidoNative/0.1 Android"

        fun resolveUrl(raw: String?): String {
            val u = raw.orEmpty().trim()
            if (u.isEmpty()) return ""
            if (u.startsWith("http://") || u.startsWith("https://")) return u
            if (u.startsWith("/")) return "$BASE_URL$u"
            return "$BASE_URL/$u"
        }
    }
}
