package id.thuhri.tido

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import id.thuhri.tido.data.AlbumItem
import id.thuhri.tido.data.ApiResult
import id.thuhri.tido.data.ArtistItem
import id.thuhri.tido.data.DetailPayload
import id.thuhri.tido.data.HomeCard
import id.thuhri.tido.data.HomeCardKind
import id.thuhri.tido.data.HomeData
import id.thuhri.tido.data.LibraryState
import id.thuhri.tido.data.LyricsData
import id.thuhri.tido.data.SearchResult
import id.thuhri.tido.data.TidoApiClient
import id.thuhri.tido.data.TrackItem
import id.thuhri.tido.data.UserProfile
import id.thuhri.tido.player.PlayerController
import id.thuhri.tido.ui.AccountSheetContent
import id.thuhri.tido.ui.AddToPlaylistDialog
import id.thuhri.tido.ui.AmbientBackdropLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import id.thuhri.tido.ui.BottomNavBar
import id.thuhri.tido.ui.FloatingDockAndMiniPlayer
import id.thuhri.tido.ui.CreatePlaylistDialog
import id.thuhri.tido.ui.DetailScreen
import id.thuhri.tido.ui.FullPlayerOverlay
import id.thuhri.tido.ui.HomeScreen
import id.thuhri.tido.ui.LibraryScreen
import id.thuhri.tido.ui.LoginScreen
import androidx.compose.ui.platform.LocalContext
import id.thuhri.tido.ui.LyricsOverlay
import id.thuhri.tido.ui.PeqModalOverlay
import id.thuhri.tido.ui.MainTab
import id.thuhri.tido.ui.MiniPlayerBar
import id.thuhri.tido.ui.QualitySheetContent
import id.thuhri.tido.ui.QueueSheetContent
import id.thuhri.tido.ui.SearchScreen
import id.thuhri.tido.ui.SheetOverlay
import id.thuhri.tido.ui.TopBar
import id.thuhri.tido.ui.theme.TidoColors
import id.thuhri.tido.ui.theme.TidoDeviceTier
import id.thuhri.tido.ui.theme.TidoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding

class MainActivity : AppCompatActivity() {

    private lateinit var api: TidoApiClient
    private lateinit var credStore: CredentialStore
    private lateinit var player: PlayerController

    private val libraryState = mutableStateOf(LibraryState())
    private val userState = mutableStateOf<UserProfile?>(null)
    private val loggedInState = mutableStateOf<Boolean?>(null)

    private val storageLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        id.thuhri.tido.DownloadService.onLegacyStoragePermissionResult(this, granted)
    }

    private val notifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        api = TidoApiClient(this)
        id.thuhri.tido.DownloadService.sharedApi = api
        id.thuhri.tido.DownloadService.ownerHash = this.hashCode()
        id.thuhri.tido.DownloadService.onQuotaListener = { unl, rem, lim ->
            runOnUiThread {
                val cur = userState.value
                if (cur != null) {
                    userState.value = cur.copy(
                        unlimited = unl,
                        remaining = if (unl) null else rem,
                        dailyLimit = if (unl) null else (lim ?: cur.dailyLimit)
                    )
                }
            }
        }
        id.thuhri.tido.DownloadService.onToastListener = { msg ->
            runOnUiThread {
                android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        id.thuhri.tido.DownloadService.onUnauthorizedListener = {
            runOnUiThread {
                loggedInState.value = false
                userState.value = null
            }
        }
        id.thuhri.tido.DownloadService.onRequestLegacyStorage = {
            runOnUiThread {
                storageLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        id.thuhri.tido.DownloadService.onRequestNotifPermission = {
            runOnUiThread {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        id.thuhri.tido.DownloadService.refreshPermissionStates(this)
        credStore = CredentialStore(this)

        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient(api.httpClient)
            .crossfade(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_img_cache"))
                    .maxSizeBytes(48L * 1024L * 1024L)
                    .build()
            }
            .build()
        Coil.setImageLoader(imageLoader)

        player = PlayerController(
            context = this,
            api = api,
            scope = lifecycleScope,
            onLikeToggleFromService = { tid, _ ->
                val cur = player.state.value.currentTrack
                if (cur != null && cur.id == tid) toggleTrackLiked(cur)
            },
            onQuotaUpdated = { unlimited, remaining, dailyLimit ->
                userState.value = userState.value?.copy(
                    unlimited = unlimited,
                    remaining = remaining,
                    dailyLimit = dailyLimit
                )
            },
            onUnauthorized = {
                loggedInState.value = false
            },
            isTrackLiked = { tid -> libraryState.value.isLiked(tid) }
        )
        player.connect()

        lifecycleScope.launch {
            bootstrapSession()
        }

        val prefs = getSharedPreferences("tido_native_prefs", Context.MODE_PRIVATE)
        val defaultSolid = if (prefs.contains("solid_lite")) {
            prefs.getBoolean("solid_lite", false)
        } else {
            TidoDeviceTier.isLowSpec(this)
        }

        setContent {
            TidoTheme {
                TidoAppRoot(
                    api = api,
                    credStore = credStore,
                    player = player,
                    loggedIn = loggedInState.value,
                    user = userState.value,
                    library = libraryState.value,
                    initialSolidLite = defaultSolid,
                    onSolidLiteChanged = { v ->
                        prefs.edit().putBoolean("solid_lite", v).apply()
                    },
                    onSessionReady = { u, lib ->
                        userState.value = u
                        libraryState.value = lib
                        loggedInState.value = true
                    },
                    onLibraryUpdated = { lib ->
                        libraryState.value = lib
                        val cur = player.state.value.currentTrack
                        if (cur != null) player.syncLikedState(cur.id, lib.isLiked(cur.id))
                    },
                    onToggleLike = { tr -> toggleTrackLiked(tr) },
                    onLogout = {
                        lifecycleScope.launch {
                            player.stopAndClear()
                            api.logout()
                            userState.value = null
                            libraryState.value = LibraryState()
                            loggedInState.value = false
                        }
                    },
                    onOpenDiscordLogin = {
                        runCatching {
                            startActivity(Intent(this, DiscordLoginActivity::class.java))
                        }.onFailure {
                            Toast.makeText(this, "Layar login Discord tidak tersedia", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onToast = { msg ->
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::player.isInitialized) player.setLifecycleForeground(true)
    }

    override fun onStop() {
        if (::player.isInitialized) player.setLifecycleForeground(false)
        super.onStop()
    }

    override fun onDestroy() {
        if (::player.isInitialized) player.release()
        super.onDestroy()
    }

    private suspend fun bootstrapSession() {
        if (api.hasSessionCookie()) {
            when (val r = api.fetchMeAndLibrary()) {
                is ApiResult.Success -> {
                    userState.value = r.data.first
                    libraryState.value = r.data.second
                    loggedInState.value = true
                    return
                }
                else -> Unit
            }
        }
        val saved = credStore.load()
        if (saved != null) {
            when (val r = api.login(saved.username, saved.password)) {
                is ApiResult.Success -> {
                    userState.value = r.data.first
                    libraryState.value = r.data.second
                    loggedInState.value = true
                    return
                }
                else -> Unit
            }
        }
        loggedInState.value = false
    }

    private fun toggleTrackLiked(track: TrackItem) {
        lifecycleScope.launch {
            when (val r = api.toggleLiked(track)) {
                is ApiResult.Success -> {
                    val (liked, lib) = r.data
                    libraryState.value = lib
                    player.syncLikedState(track.id, liked)
                    Toast.makeText(
                        this@MainActivity,
                        if (liked) "Ditambahkan ke Disukai" else "Dihapus dari Disukai",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is ApiResult.Unauthorized -> loggedInState.value = false
                is ApiResult.Error -> Toast.makeText(this@MainActivity, r.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        id.thuhri.tido.DownloadService.refreshPermissionStates(this)
    }
}

@Composable
private fun TidoAppRoot(
    api: TidoApiClient,
    credStore: CredentialStore,
    player: PlayerController,
    loggedIn: Boolean?,
    user: UserProfile?,
    library: LibraryState,
    initialSolidLite: Boolean,
    onSolidLiteChanged: (Boolean) -> Unit,
    onSessionReady: (UserProfile, LibraryState) -> Unit,
    onLibraryUpdated: (LibraryState) -> Unit,
    onToggleLike: (TrackItem) -> Unit,
    onLogout: () -> Unit,
    onOpenDiscordLogin: () -> Unit,
    onToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val pState by player.state.collectAsState()
    val audioPathTick by player.peqChangedTick.collectAsState()
    var showPeqModal by remember { mutableStateOf(false) }
    var peqEnabled by remember { mutableStateOf(AudioPathHelper.loadPeq(ctx).enabled) }
    LaunchedEffect(audioPathTick) {
        peqEnabled = AudioPathHelper.loadPeq(ctx).enabled
    }
    var solidLite by remember { mutableStateOf(initialSolidLite) }

    if (loggedIn == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AmbientBackdropLayer(ambient = null, solidLite = true)
            CircularProgressIndicator(color = TidoColors.AccentDefault)
        }
        return
    }

    if (loggedIn == false) {
        var loginLoading by remember { mutableStateOf(false) }
        var loginError by remember { mutableStateOf<String?>(null) }
        val saved = remember { credStore.load() }
        LoginScreen(
            initialUsername = saved?.username.orEmpty(),
            initialPassword = saved?.password.orEmpty(),
            loading = loginLoading,
            error = loginError,
            onLogin = { u, p, rememberMe ->
                loginLoading = true
                loginError = null
                scope.launch {
                    when (val r = api.login(u, p)) {
                        is ApiResult.Success -> {
                            if (rememberMe) credStore.save(u.trim(), p) else credStore.clear()
                            onSessionReady(r.data.first, r.data.second)
                        }
                        is ApiResult.Unauthorized -> loginError = r.message
                        is ApiResult.Error -> loginError = r.message
                    }
                    loginLoading = false
                }
            }
        )
        return
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var dockCompact by remember { mutableStateOf(false) }
    var scrollAccum by remember { mutableStateOf(0f) }
    val dockScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val dy = consumed.y
                if (dy < -8f) {
                    scrollAccum = (scrollAccum + dy).coerceAtLeast(-240f)
                    if (scrollAccum <= -28f) dockCompact = true
                } else if (dy > 8f) {
                    scrollAccum = (scrollAccum + dy).coerceAtMost(240f)
                    if (scrollAccum >= 22f) dockCompact = false
                }
                // Jika sudah mentok atas (available.y > 0), selalu kembalikan ke mode full
                if (available.y > 4f) {
                    dockCompact = false
                    scrollAccum = 0f
                }
                return Offset.Zero
            }
        }
    }
    var homeData by remember { mutableStateOf<HomeData?>(null) }
    var homeLoading by remember { mutableStateOf(false) }
    var homeError by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResult by remember { mutableStateOf(SearchResult()) }
    var searchLoading by remember { mutableStateOf(false) }

    var detailPayload by remember { mutableStateOf<DetailPayload?>(null) }
    var detailLoading by remember { mutableStateOf(false) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var showDetail by remember { mutableStateOf(false) }

    var showFullPlayer by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    val lyrContext = LocalContext.current
    val lyrPrefs = remember(lyrContext) {
        lyrContext.applicationContext.getSharedPreferences("tido_native_prefs", Context.MODE_PRIVATE)
    }
    fun readLyrMap(key: String): org.json.JSONObject =
        try {
            val raw = lyrPrefs.getString(key, null)
            if (raw.isNullOrBlank()) org.json.JSONObject() else org.json.JSONObject(raw)
        } catch (_: Exception) {
            org.json.JSONObject()
        }
    fun writeLyrMap(key: String, obj: org.json.JSONObject) {
        val keys = ArrayList<String>()
        val it = obj.keys()
        while (it.hasNext()) keys.add(it.next())
        if (keys.size > 300) {
            for (i in 0 until keys.size - 300) obj.remove(keys[i])
        }
        lyrPrefs.edit().putString(key, obj.toString()).apply()
    }
    fun readLyrSrc(tid: String): String {
        if (tid.isBlank()) return ""
        return readLyrMap("tido_lyr_src_v1").optString(tid, "").trim().lowercase()
    }
    fun writeLyrSrc(tid: String, src: String) {
        if (tid.isBlank()) return
        val map = readLyrMap("tido_lyr_src_v1")
        val clean = src.trim().lowercase()
        if (clean.isEmpty()) map.remove(tid) else map.put(tid, clean)
        writeLyrMap("tido_lyr_src_v1", map)
    }
    fun clampLyrOff(v: Double): Double {
        if (!v.isFinite()) return 0.0
        val n = (kotlin.math.round(v * 10.0) / 10.0).coerceIn(-15.0, 15.0)
        return if (kotlin.math.abs(n) < 0.05) 0.0 else n
    }
    fun readLyrOff(tid: String, srcKey: String): Double {
        if (tid.isBlank() || srcKey.isBlank()) return 0.0
        return clampLyrOff(readLyrMap("tido_lyr_off_v1").optDouble("$tid|$srcKey", 0.0))
    }
    fun writeLyrOff(tid: String, srcKey: String, valSec: Double): Double {
        if (tid.isBlank() || srcKey.isBlank()) return 0.0
        val v = clampLyrOff(valSec)
        val map = readLyrMap("tido_lyr_off_v1")
        val k = "$tid|$srcKey"
        if (v == 0.0) map.remove(k) else map.put(k, v)
        writeLyrMap("tido_lyr_off_v1", map)
        return v
    }
    var lyricsData by remember { mutableStateOf<LyricsData?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsForTrackId by remember { mutableStateOf("") }
    var lyricsForSource by remember { mutableStateOf("") }
    var lyricsPrefSource by remember { mutableStateOf("") }
    var lyricsOffsetSec by remember { mutableStateOf(0.0) }
    var lyricsReqSeq by remember { mutableStateOf(0) }
    fun activeLyrOffSrcKey(): String =
        lyricsData?.source?.trim()?.lowercase()?.ifBlank { lyricsPrefSource }?.ifBlank { "auto" }
            ?: lyricsPrefSource.ifBlank { "auto" }

    var showQueueSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistTargetTrack by remember { mutableStateOf<TrackItem?>(null) }

    fun loadHome(forceRefresh: Boolean = false) {
        homeLoading = true
        homeError = null
        scope.launch {
            val savedPool = library.playlists.firstOrNull { it.isLiked }?.tracks.orEmpty()
            when (val r = api.fetchRecommendations(savedPool, forceRefresh)) {
                is ApiResult.Success -> homeData = r.data
                is ApiResult.Error -> homeError = r.message
                is ApiResult.Unauthorized -> onLogout()
            }
            homeLoading = false
        }
    }

    fun openAlbum(alb: AlbumItem) {
        showDetail = true
        detailLoading = true
        detailError = null
        detailPayload = null
        scope.launch {
            when (val r = api.fetchAlbumDetail(alb.id)) {
                is ApiResult.Success -> detailPayload = r.data
                is ApiResult.Error -> detailError = r.message
                is ApiResult.Unauthorized -> onLogout()
            }
            detailLoading = false
        }
    }

    fun openArtist(ar: ArtistItem) {
        showDetail = true
        detailLoading = true
        detailError = null
        detailPayload = null
        scope.launch {
            when (val r = api.fetchArtistDetail(ar.id)) {
                is ApiResult.Success -> detailPayload = r.data
                is ApiResult.Error -> detailError = r.message
                is ApiResult.Unauthorized -> onLogout()
            }
            detailLoading = false
        }
    }

    fun openCollection(kind: String, id: String, title: String, cover: String) {
        showDetail = true
        detailLoading = true
        detailError = null
        detailPayload = null
        scope.launch {
            when (val r = api.fetchCollectionDetail(kind, id, title, cover)) {
                is ApiResult.Success -> detailPayload = r.data
                is ApiResult.Error -> detailError = r.message
                is ApiResult.Unauthorized -> onLogout()
            }
            detailLoading = false
        }
    }

    fun openCard(card: HomeCard, shelfTracks: List<TrackItem>) {
        when (card.kind) {
            HomeCardKind.TRACK -> {
                val tr = card.track ?: return
                val list = shelfTracks.ifEmpty { listOf(tr) }
                val idx = list.indexOfFirst { it.id == tr.id }.coerceAtLeast(0)
                player.playQueue(list, idx)
            }
            HomeCardKind.ALBUM -> card.album?.let { openAlbum(it) }
            HomeCardKind.ARTIST -> card.artist?.let { openArtist(it) }
            HomeCardKind.MIX -> openCollection("mix", card.id, card.title, card.cover)
            HomeCardKind.PLAYLIST -> openCollection("playlist", card.id, card.title, card.cover)
        }
    }

    fun loadLyrics(force: Boolean = false, overrideSource: String? = null, bypassLocal: Boolean = false) {
        val tr = pState.currentTrack ?: return
        val pref = (overrideSource ?: readLyrSrc(tr.id)).trim().lowercase()
        val trackChanged = lyricsForTrackId != tr.id
        if (!force && !bypassLocal && !trackChanged && lyricsForSource == pref && lyricsData != null) {
            lyricsPrefSource = pref
            lyricsOffsetSec = readLyrOff(tr.id, activeLyrOffSrcKey())
            return
        }
        val seq = lyricsReqSeq + 1
        lyricsReqSeq = seq
        lyricsPrefSource = pref
        if (trackChanged) lyricsData = null
        lyricsForTrackId = tr.id
        lyricsForSource = pref
        lyricsOffsetSec = readLyrOff(tr.id, pref.ifBlank { "auto" })
        lyricsLoading = true
        scope.launch {
            when (val r = api.fetchLyrics(tr, force, pref)) {
                is ApiResult.Success -> {
                    if (seq != lyricsReqSeq) return@launch
                    lyricsData = r.data
                    val resolvedKey = r.data.source.trim().lowercase().ifBlank { pref }.ifBlank { "auto" }
                    lyricsOffsetSec = readLyrOff(tr.id, resolvedKey)
                }
                is ApiResult.Error -> {
                    if (seq != lyricsReqSeq) return@launch
                    lyricsData = LyricsData(ok = false, trackId = tr.id, mode = "none")
                    lyricsOffsetSec = readLyrOff(tr.id, pref.ifBlank { "auto" })
                    onToast(r.message)
                }
                is ApiResult.Unauthorized -> {
                    if (seq != lyricsReqSeq) return@launch
                    onLogout()
                }
            }
            if (seq == lyricsReqSeq) lyricsLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadHome(forceRefresh = false)
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchResult = SearchResult()
            searchLoading = false
            return@LaunchedEffect
        }
        delay(380)
        searchLoading = true
        when (val r = api.search(q)) {
            is ApiResult.Success -> searchResult = r.data
            is ApiResult.Error -> onToast(r.message)
            is ApiResult.Unauthorized -> onLogout()
        }
        searchLoading = false
    }

    LaunchedEffect(showLyrics, pState.currentTrack?.id) {
        player.setHighFreqPolling(false)
        if (showLyrics && pState.currentTrack != null) loadLyrics(force = false)
    }

    BackHandler(
        enabled = showPeqModal || playlistTargetTrack != null || showCreatePlaylist || showQueueSheet ||
            showQualitySheet || showAccountSheet || showLyrics || showFullPlayer || showDetail ||
            currentTab != MainTab.HOME
    ) {
        when {
            showPeqModal -> showPeqModal = false
            playlistTargetTrack != null -> playlistTargetTrack = null
            showCreatePlaylist -> showCreatePlaylist = false
            showQueueSheet -> showQueueSheet = false
            showQualitySheet -> showQualitySheet = false
            showAccountSheet -> showAccountSheet = false
            showLyrics -> showLyrics = false
            showFullPlayer -> showFullPlayer = false
            showDetail -> showDetail = false
            currentTab != MainTab.HOME -> currentTab = MainTab.HOME
        }
    }

    val bottomSpace = if (pState.currentTrack != null) 156.dp else 86.dp

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdropLayer(ambient = pState.ambient, solidLite = solidLite)

        Column(modifier = Modifier.fillMaxSize()) {
            if (!showDetail) {
                TopBar(
                    title = if (currentTab == MainTab.HOME) "Tido Music" else currentTab.label,
                    qualityBadge = pState.activeQualityBadge.ifBlank { pState.selectedQuality.shortLabel },
                    userInitial = (user?.displayName?.ifBlank { user.username } ?: "T").ifBlank { "T" }.first().uppercase(),
                    onRefresh = if (currentTab == MainTab.HOME) { { loadHome(forceRefresh = true) } } else null,
                    onQualityClick = { showQualitySheet = true },
                    onAccountClick = { showAccountSheet = true },
                    peqEnabled = peqEnabled,
                    onPeqClick = { showPeqModal = true }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth().nestedScroll(dockScrollConnection)) {
                when {
                    showDetail -> DetailScreen(
                        detail = detailPayload,
                        loading = detailLoading,
                        error = detailError,
                        currentTrackId = pState.currentTrack?.id,
                        library = library,
                        solidLite = solidLite,
                        bottomPadding = bottomSpace,
                        onBack = { showDetail = false },
                        onPlayTracks = { list, idx -> player.playQueue(list, idx) },
                        onToggleSave = { d ->
                            scope.launch {
                                when (d.kind) {
                                    "album" -> {
                                        val r = api.toggleAlbumSaved(AlbumItem(d.id, d.title, d.subtitle, d.artistId, d.year, d.cover))
                                        if (r is ApiResult.Success) {
                                            onLibraryUpdated(r.data.second)
                                            onToast(if (r.data.first) "Album disimpan" else "Album dihapus")
                                        }
                                    }
                                    "artist" -> {
                                        val r = api.toggleArtistSaved(ArtistItem(d.id, d.title, d.cover))
                                        if (r is ApiResult.Success) {
                                            onLibraryUpdated(r.data.second)
                                            onToast(if (r.data.first) "Artis diikuti" else "Berhenti mengikuti")
                                        }
                                    }
                                }
                            }
                        },
                        onOpenAlbum = { openAlbum(it) },
                        onToggleLike = onToggleLike,
                        onMoreTrack = { playlistTargetTrack = it }
                    )
                    currentTab == MainTab.HOME -> HomeScreen(
                        homeData = homeData,
                        loading = homeLoading,
                        error = homeError,
                        solidLite = solidLite,
                        bottomPadding = bottomSpace,
                        onRetry = { loadHome(forceRefresh = false) },
                        onPlayTracks = { list, idx -> player.playQueue(list, idx) },
                        onOpenCard = { card, tracks -> openCard(card, tracks) }
                    )
                    currentTab == MainTab.SEARCH -> SearchScreen(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        result = searchResult,
                        loading = searchLoading,
                        currentTrackId = pState.currentTrack?.id,
                        library = library,
                        solidLite = solidLite,
                        bottomPadding = bottomSpace,
                        onPlayTracks = { list, idx -> player.playQueue(list, idx) },
                        onOpenAlbum = { openAlbum(it) },
                        onOpenArtist = { openArtist(it) },
                        onToggleLike = onToggleLike,
                        onAddToPlaylist = { playlistTargetTrack = it }
                    )
                    currentTab == MainTab.LIBRARY -> LibraryScreen(
                        library = library,
                        solidLite = solidLite,
                        bottomPadding = bottomSpace,
                        onCreatePlaylist = { showCreatePlaylist = true },
                        onOpenPlaylist = { pl ->
                            showDetail = true
                            detailLoading = false
                            detailError = null
                            detailPayload = DetailPayload(
                                kind = "playlist",
                                id = pl.id,
                                title = pl.name,
                                subtitle = "${pl.tracks.size} lagu",
                                cover = pl.tracks.firstOrNull()?.cover.orEmpty(),
                                tracks = pl.tracks
                            )
                        },
                        onDeletePlaylist = { pl ->
                            scope.launch {
                                when (val r = api.deletePlaylist(pl.id)) {
                                    is ApiResult.Success -> {
                                        onLibraryUpdated(r.data)
                                        onToast("Playlist dihapus")
                                    }
                                    is ApiResult.Error -> onToast(r.message)
                                    is ApiResult.Unauthorized -> onLogout()
                                }
                            }
                        },
                        onOpenAlbum = { openAlbum(it) },
                        onOpenArtist = { openArtist(it) }
                    )
                }

                FloatingDockAndMiniPlayer(
                    selectedTab = currentTab,
                    compact = dockCompact,
                    state = pState,
                    positionProvider = { player.positionMsState.longValue },
                    durationProvider = { player.durationMsState.longValue },
                    onSelectTab = { tab ->
                        showDetail = false
                        currentTab = tab
                        dockCompact = false
                        scrollAccum = 0f
                    },
                    onExpandDock = {
                        dockCompact = false
                        scrollAccum = 0f
                    },
                    onOpenFull = { showFullPlayer = true },
                    onToggleLike = { pState.currentTrack?.let(onToggleLike) },
                    onTogglePlay = { player.togglePlayPause() },
                    onNext = { player.playNext() },
                    onSeek = { player.seekToMs(it) },
                    onOpenQueue = { showQueueSheet = true },
                    onStartRadio = {
                        val tid = pState.currentTrack?.id
                        if (tid != null) {
                            scope.launch {
                                when (val r = api.fetchRadio(tid)) {
                                    is ApiResult.Success -> {
                                        if (r.data.isNotEmpty()) {
                                            player.appendQueue(r.data)
                                            onToast("Ditambahkan ${r.data.size} lagu radio ke antrean")
                                        }
                                    }
                                    is ApiResult.Error -> onToast(r.message)
                                    is ApiResult.Unauthorized -> onLogout()
                                }
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        LaunchedEffect(showFullPlayer, pState.currentTrack?.id) {
            if (showFullPlayer && pState.currentTrack != null) loadLyrics(force = false)
        }

        val dlCtx = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(user != null) {
            if (user != null) {
                id.thuhri.tido.DownloadService.maybePromptBatteryOnce(dlCtx)
            }
        }

        FullPlayerOverlay(
            visible = showFullPlayer,
            state = pState,
            solidLite = solidLite,
            positionProvider = { player.positionMsState.longValue },
            durationProvider = { player.durationMsState.longValue },
            onCollapse = { showFullPlayer = false },
            onToggleLike = { pState.currentTrack?.let(onToggleLike) },
            onTogglePlay = { player.togglePlayPause() },
            onNext = { player.playNext() },
            onPrev = { player.playPrevious() },
            onSeek = { player.seekToMs(it) },
            onToggleShuffle = {
                val radioOn = pState.radioActive || pState.repeatMode == id.thuhri.tido.player.RepeatMode.RADIO
                val willBeOn = !pState.shuffle
                player.toggleShuffle()
                onToast(
                    when {
                        willBeOn && radioOn -> "Acak aktif di bawah batas (Radio muat ulang di akhir)"
                        willBeOn -> "Acak aktif di bawah garis batas"
                        else -> "Acak mati"
                    }
                )
            },
            onCycleRepeat = {
                val wasRadio = pState.radioActive
                val nextMode = player.cycleRepeat()
                val msg = if (wasRadio) {
                    "Radio dimatikan • Loop: Ulangi semua (batas terkunci)"
                } else {
                    when (nextMode) {
                        id.thuhri.tido.player.RepeatMode.OFF -> "Loop mati (berhenti di akhir)"
                        id.thuhri.tido.player.RepeatMode.ALL -> "Loop: Ulangi semua lagu di bawah batas"
                        id.thuhri.tido.player.RepeatMode.ONE -> "Loop: Ulangi 1 lagu"
                        id.thuhri.tido.player.RepeatMode.RADIO -> "Putar semua • Autoplay Radio aktif"
                    }
                }
                onToast(msg)
            },
            onOpenLyrics = { showLyrics = true },
            onOpenQueue = { showQueueSheet = true },
            onOpenQuality = { showQualitySheet = true },
            onSelectQuality = { q -> player.setQuality(q) },
            onFetchMotionCover = { source, tr ->
                when (val r = api.fetchMotionCover(source, tr)) {
                    is ApiResult.Success -> r.data
                    is ApiResult.Unauthorized -> { onLogout(); null }
                    is ApiResult.Error -> null
                }
            },
            onFetchMotionPalette = { rawUrl ->
                when (val r = api.fetchMotionPalette(rawUrl)) {
                    is ApiResult.Success -> r.data
                    is ApiResult.Unauthorized -> { onLogout(); null }
                    is ApiResult.Error -> null
                }
            },
            motionRequestHeaders = { url -> api.motionRequestHeaders(url) },
            onStartRadio = {
                val tid = pState.currentTrack?.id
                if (tid != null) {
                    scope.launch {
                        when (val r = api.fetchRadio(tid)) {
                            is ApiResult.Success -> {
                                if (r.data.isNotEmpty()) {
                                    player.appendQueue(r.data, fromRadio = true)
                                    onToast("Ditambahkan ${r.data.size} lagu radio • Autoplay aktif")
                                }
                            }
                            is ApiResult.Error -> onToast(r.message)
                            is ApiResult.Unauthorized -> onLogout()
                        }
                    }
                }
            },
            onDownload = {
                val curTrack = pState.currentTrack
                if (curTrack != null) {
                    if (user?.allowDownload == false) {
                        onToast("Anda tidak diijinkan untuk mendownload. Hubungi admin untuk akses download.")
                    } else {
                        id.thuhri.tido.DownloadService.requestDownloadWithChecks(
                            ctx = dlCtx,
                            track = curTrack,
                            quality = pState.selectedQuality.apiValue
                        )
                    }
                }
            },
            onAddToPlaylist = { playlistTargetTrack = pState.currentTrack },
            onOpenPeq = { showPeqModal = true },
            lyrics = lyricsData,
            lyricsLoading = lyricsLoading,
            onSelectQueueIndex = { idx -> player.playAtQueueIndex(idx) },
            onToggleAutoplayRadio = {
                val cur = pState.repeatMode
                val next = if (cur == id.thuhri.tido.player.RepeatMode.RADIO) {
                    id.thuhri.tido.player.RepeatMode.OFF
                } else {
                    id.thuhri.tido.player.RepeatMode.RADIO
                }
                player.setRepeatMode(next)
                onToast(if (next == id.thuhri.tido.player.RepeatMode.RADIO) "Autoplay Radio: ON" else "Autoplay Radio: OFF")
            },
            onAddTrackToPlaylist = { tr -> playlistTargetTrack = tr },
            covered = showLyrics || showPeqModal
        )

        LyricsOverlay(
            visible = showLyrics,
            track = pState.currentTrack,
            ambient = pState.ambient,
            solidLite = solidLite,
            lyrics = lyricsData,
            loading = lyricsLoading,
            preferredSource = lyricsPrefSource,
            offsetSec = lyricsOffsetSec,
            positionProvider = { player.currentPositionMs() },
            isPlaying = pState.isPlaying,
            fallbackPosMs = player.positionMsState.longValue,
            onSelectSource = { chosen ->
                val tr = pState.currentTrack ?: return@LyricsOverlay
                val clean = chosen.trim().lowercase()
                val prevPref = readLyrSrc(tr.id)
                val needFresh = (clean == prevPref && lyricsData?.mode != "word")
                writeLyrSrc(tr.id, clean)
                lyricsPrefSource = clean
                loadLyrics(force = needFresh, overrideSource = clean, bypassLocal = true)
            },
            onOffsetChange = { nextSec ->
                val tr = pState.currentTrack ?: return@LyricsOverlay
                lyricsOffsetSec = writeLyrOff(tr.id, activeLyrOffSrcKey(), nextSec)
            },
            onReload = { loadLyrics(force = true, overrideSource = lyricsPrefSource, bypassLocal = true) },
            onSeek = { player.seekToMs(it) },
            onClose = { showLyrics = false }
        )

        PeqModalOverlay(
            visible = showPeqModal,
            ambient = pState.ambient,
            solidLite = solidLite,
            audioPathTick = audioPathTick,
            onApplyToService = { player.applyPeq() },
            onPeqEnabledChanged = { peqEnabled = it },
            onClose = { showPeqModal = false }
        )

        SheetOverlay(visible = showQueueSheet, onDismiss = { showQueueSheet = false }) {
            QueueSheetContent(
                queue = pState.queue,
                currentIndex = pState.currentIndex,
                onSelect = { idx ->
                    player.playAtQueueIndex(idx)
                    showQueueSheet = false
                },
                onClose = { showQueueSheet = false }
            )
        }

        SheetOverlay(visible = showQualitySheet, onDismiss = { showQualitySheet = false }) {
            QualitySheetContent(
                selected = pState.selectedQuality,
                onSelect = { q ->
                    player.setQuality(q)
                    showQualitySheet = false
                },
                onClose = { showQualitySheet = false }
            )
        }

        val dlPill = id.thuhri.tido.DownloadService.statusPillState.value
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 56.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            AnimatedVisibility(
                visible = dlPill.visible,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                id.thuhri.tido.DownloadProgressPill(dlPill, ambient = pState.ambient)
            }
        }

        SheetOverlay(visible = showAccountSheet, onDismiss = { showAccountSheet = false }) {
            val sheetCtx = androidx.compose.ui.platform.LocalContext.current
            AccountSheetContent(
                user = user,
                solidLite = solidLite,
                onToggleSolidLite = { v ->
                    solidLite = v
                    onSolidLiteChanged(v)
                },
                ignoringBatteryOpt = id.thuhri.tido.DownloadService.ignoringBatteryOptState.value,
                onRequestIgnoreBatteryOpt = {
                    id.thuhri.tido.DownloadService.openBatteryOptPrompt(sheetCtx)
                },
                notifGranted = id.thuhri.tido.DownloadService.notifGrantedState.value,
                onRequestNotifPermission = {
                    id.thuhri.tido.DownloadService.openNotifPermission(sheetCtx)
                },
                onOpenDiscordLogin = {
                    showAccountSheet = false
                    onOpenDiscordLogin()
                },
                onLogout = {
                    showAccountSheet = false
                    onLogout()
                },
                onClose = { showAccountSheet = false }
            )
        }

        if (showCreatePlaylist) {
            CreatePlaylistDialog(
                onCreate = { name ->
                    showCreatePlaylist = false
                    scope.launch {
                        when (val r = api.createPlaylist(name)) {
                            is ApiResult.Success -> {
                                onLibraryUpdated(r.data)
                                onToast("Playlist dibuat")
                            }
                            is ApiResult.Error -> onToast(r.message)
                            is ApiResult.Unauthorized -> onLogout()
                        }
                    }
                },
                onDismiss = { showCreatePlaylist = false }
            )
        }

        playlistTargetTrack?.let { target ->
            AddToPlaylistDialog(
                track = target,
                playlists = library.playlists,
                onPick = { pl ->
                    playlistTargetTrack = null
                    scope.launch {
                        when (val r = api.addTrackToPlaylist(pl.id, target)) {
                            is ApiResult.Success -> {
                                onLibraryUpdated(r.data)
                                onToast("Ditambahkan ke ${pl.name}")
                            }
                            is ApiResult.Error -> onToast(r.message)
                            is ApiResult.Unauthorized -> onLogout()
                        }
                    }
                },
                onCreateNew = {
                    playlistTargetTrack = null
                    showCreatePlaylist = true
                },
                onDismiss = { playlistTargetTrack = null }
            )
        }
    }
}
