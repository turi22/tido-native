package id.thuhri.tido.ui

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.path
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import id.thuhri.tido.R
import id.thuhri.tido.data.AlbumItem
import id.thuhri.tido.data.ArtistItem
import id.thuhri.tido.data.AudioQualityOption
import id.thuhri.tido.data.DetailPayload
import id.thuhri.tido.data.HomeCard
import id.thuhri.tido.data.HomeCardKind
import id.thuhri.tido.data.HomeData
import id.thuhri.tido.data.LibraryState
import id.thuhri.tido.data.LyricsData
import id.thuhri.tido.data.PlaylistItem
import id.thuhri.tido.data.SearchResult
import id.thuhri.tido.data.TrackItem
import id.thuhri.tido.data.UserProfile
import id.thuhri.tido.player.PlayerUiState
import id.thuhri.tido.player.RepeatMode
import id.thuhri.tido.ui.components.TidoIcons
import id.thuhri.tido.ui.theme.TidoColors
import id.thuhri.tido.ui.theme.fauxGlassCard
import id.thuhri.tido.util.AmbientBackdrop
import kotlin.math.abs
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.widthIn
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import id.thuhri.tido.data.MotionCoverData
import id.thuhri.tido.data.MotionPaletteData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.DisposableEffect
import android.os.SystemClock
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.TextLayoutResult
import id.thuhri.tido.data.LyricLine
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.TextUnit
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.ui.platform.LocalConfiguration

enum class MainTab(val label: String) {
    HOME("Beranda"),
    SEARCH("Cari"),
    LIBRARY("Koleksi")
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

@Composable
fun AmbientBackdropLayer(ambient: AmbientBackdrop?, solidLite: Boolean) {
    val accent = remember(ambient) { eqAccentColor(ambient) }
    val mainBmp = remember(ambient?.bitmap) { ambient?.bitmap?.asImageBitmap() }
    val glowBmp = remember(ambient?.glowBitmap) { ambient?.glowBitmap?.asImageBitmap() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF162044), Color(0xFF0B0F1E))
                )
            )
    ) {
        if (ambient != null && mainBmp != null && glowBmp != null) {
            if (!solidLite) {
                // .fp-amb-img: inset -20% (scale 1.40x), opacity 1.0
                Image(
                    bitmap = mainBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.40f
                            scaleY = 1.40f
                        }
                )
                // .fp-amb-glow: inset -24% * scale(1.12) (~1.66x), opacity 0.26
                Image(
                    bitmap = glowBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.26f,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.66f
                            scaleY = 1.66f
                        }
                )
            } else {
                // Fallback gpu-lite sesuai CSS [S7]
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                brush = Brush.radialGradient(
                                    0.00f to accent.copy(alpha = 0.34f * 0.92f),
                                    0.55f to Color(0xFF0A0E18).copy(alpha = 0.08f * 0.92f),
                                    0.78f to Color(0xFF080B14).copy(alpha = 0f),
                                    1.00f to Color.Transparent,
                                    center = Offset(size.width * 0.50f, size.height * 0.18f),
                                    radius = size.maxDimension * 0.65f
                                )
                            )
                        }
                )
            }
        }
        // .fp-amb-scrim: linear 180deg di bawah + radial ellipse 92% 58% at 50% 34% di atas
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color(0x330A0C14),
                            0.48f to Color(0x4D080A12),
                            1.00f to Color(0x9406080E)
                        )
                    )
                    val cx = size.width * 0.50f
                    val cy = size.height * 0.34f
                    val rx = (size.width * 0.92f).coerceAtLeast(1f)
                    val ry = (size.height * 0.58f).coerceAtLeast(1f)
                    val baseR = maxOf(size.width, size.height).coerceAtLeast(1f)
                    val sx = rx / baseR
                    val sy = ry / baseR
                    withTransform({
                        translate(left = cx, top = cy)
                        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
                    }) {
                        drawRect(
                            brush = Brush.radialGradient(
                                0.00f to Color(0x0A080A12),
                                0.62f to Color(0x3D080A12),
                                1.00f to Color(0x8A06080E),
                                center = Offset.Zero,
                                radius = baseR
                            ),
                            topLeft = Offset(-cx / sx - 2f, -cy / sy - 2f),
                            size = androidx.compose.ui.geometry.Size(
                                size.width / sx + 4f,
                                size.height / sy + 4f
                            )
                        )
                    }
                }
        )
    }
}

@Composable
fun CoverImage(url: String, modifier: Modifier = Modifier, contentDescription: String? = null, circle: Boolean = false) {
    val shape = if (circle) CircleShape else RoundedCornerShape(10.dp)
    if (url.isBlank()) {
        Image(painterResource(R.mipmap.ic_tido), contentDescription, contentScale = ContentScale.Crop, modifier = modifier.clip(shape))
    } else {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            placeholder = painterResource(R.mipmap.ic_tido),
            error = painterResource(R.mipmap.ic_tido),
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
        )
    }
}

@Composable
fun LoginScreen(
    initialUsername: String,
    initialPassword: String,
    loading: Boolean,
    error: String?,
    onLogin: (username: String, password: String, remember: Boolean) -> Unit
) {
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }
    var rememberMe by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1424), TidoColors.BgBase, TidoColors.BgDeep)))
            .statusBarsPadding().navigationBarsPadding().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fauxGlassCard(RoundedCornerShape(22.dp), solidLite = false).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(painterResource(R.mipmap.ic_tido), "Tido Native", modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
            Spacer(Modifier.height(14.dp))
            Text("Tido Native", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TidoColors.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text("Masuk ke akun tidal.thuhri.my.id", fontSize = 13.sp, color = TidoColors.TextMuted)
            Spacer(Modifier.height(22.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TidoColors.TextPrimary,
                    unfocusedTextColor = TidoColors.TextPrimary,
                    focusedBorderColor = TidoColors.AccentDefault,
                    unfocusedBorderColor = TidoColors.BorderGlass,
                    focusedLabelColor = TidoColors.AccentDefault,
                    unfocusedLabelColor = TidoColors.TextMuted
                )
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (!loading && username.isNotBlank() && password.isNotBlank()) onLogin(username, password, rememberMe)
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TidoColors.TextPrimary,
                    unfocusedTextColor = TidoColors.TextPrimary,
                    focusedBorderColor = TidoColors.AccentDefault,
                    unfocusedBorderColor = TidoColors.BorderGlass,
                    focusedLabelColor = TidoColors.AccentDefault,
                    unfocusedLabelColor = TidoColors.TextMuted
                )
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    colors = CheckboxDefaults.colors(checkedColor = TidoColors.AccentDefault, uncheckedColor = TidoColors.TextMuted)
                )
                Text("Simpan kredensial terenkripsi", fontSize = 12.5.sp, color = TidoColors.TextSecondary)
            }
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    error,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().background(Color(0x33EF4444), RoundedCornerShape(10.dp)).padding(10.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { onLogin(username, password, rememberMe) },
                enabled = !loading && username.isNotBlank() && password.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TidoColors.AccentDefault),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (loading) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else Text("Masuk", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun TopBar(
    title: String,
    qualityBadge: String,
    userInitial: String,
    onRefresh: (() -> Unit)?,
    onQualityClick: () -> Unit,
    onAccountClick: () -> Unit,
    peqEnabled: Boolean = false,
    onPeqClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(painterResource(R.mipmap.ic_tido), null, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)))
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TidoColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onRefresh != null) {
            IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                Icon(TidoIcons.Refresh, "Segarkan", tint = TidoColors.TextSecondary, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x22FFFFFF))
                .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(999.dp))
                .clickable(onClick = onQualityClick)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(qualityBadge, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = TidoColors.TextPrimary)
        }
        if (onPeqClick != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (peqEnabled) Color(0x382563EB) else Color(0x22FFFFFF))
                    .border(
                        1.dp,
                        if (peqEnabled) Color(0xAA93C5FD) else TidoColors.BorderGlass,
                        RoundedCornerShape(999.dp)
                    )
                    .clickable(onClick = onPeqClick)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    "EQ",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (peqEnabled) Color(0xFFBFDBFE) else TidoColors.TextPrimary
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(TidoColors.AccentDefault).clickable(onClick = onAccountClick),
            contentAlignment = Alignment.Center
        ) {
            Text(userInitial, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

@Composable
fun HomeScreen(
    homeData: HomeData?,
    loading: Boolean,
    error: String?,
    solidLite: Boolean,
    bottomPadding: Dp,
    onRetry: () -> Unit,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    onOpenCard: (HomeCard, List<TrackItem>) -> Unit
) {
    if (loading && homeData == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TidoColors.AccentDefault)
        }
        return
    }
    if (error != null && homeData == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(error, color = TidoColors.TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = TidoColors.AccentDefault)) {
                Text("Coba Lagi", color = Color.White)
            }
        }
        return
    }

    val data = homeData ?: HomeData()
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding)) {
        if (data.personalTracks.isNotEmpty()) {
            item(key = "sec_personal") {
                SectionHeader(if (data.personalSeed.isNotBlank()) "Berdasarkan ${data.personalSeed}" else "Untuk Kamu")
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(data.personalTracks, key = { i, t -> "p_${t.id}_$i" }) { idx, tr ->
                        ShelfCard(tr.title, tr.artist, tr.cover, false, solidLite) { onPlayTracks(data.personalTracks, idx) }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
        itemsIndexed(data.sections, key = { i, sec -> "sec_${i}_${sec.title}" }) { _, sec ->
            SectionHeader(sec.title)
            val sectionTracks = remember(sec) { sec.items.mapNotNull { it.track } }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(sec.items, key = { j, c -> "${sec.title}_${c.kind}_${c.id}_$j" }) { _, card ->
                    ShelfCard(card.title, card.subtitle, card.cover, card.kind == HomeCardKind.ARTIST, solidLite) {
                        onOpenCard(card, sectionTracks)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
        if (data.featuredTracks.isNotEmpty()) {
            item(key = "hdr_featured") { SectionHeader("Pilihan Lagu") }
            itemsIndexed(data.featuredTracks, key = { i, t -> "ft_${t.id}_$i" }) { idx, tr ->
                TrackRow(tr, idx + 1, false, false, false, { onPlayTracks(data.featuredTracks, idx) }, {}, {})
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 17.sp,
        fontWeight = FontWeight.ExtraBold,
        color = TidoColors.TextPrimary,
        letterSpacing = (-0.2).sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun ShelfCard(title: String, subtitle: String, cover: String, circle: Boolean, solidLite: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(134.dp)
            .fauxGlassCard(RoundedCornerShape(15.dp), solidLite = solidLite)
            .clickable(onClick = onClick)
            .padding(9.dp)
    ) {
        CoverImage(url = cover, circle = circle, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TidoColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(subtitle.ifBlank { " " }, fontSize = 11.sp, color = TidoColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    result: SearchResult,
    loading: Boolean,
    currentTrackId: String?,
    library: LibraryState,
    solidLite: Boolean,
    bottomPadding: Dp,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onOpenArtist: (ArtistItem) -> Unit,
    onToggleLike: (TrackItem) -> Unit,
    onAddToPlaylist: (TrackItem) -> Unit
) {
    var filter by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Cari lagu, album, artis...", color = TidoColors.TextDim) },
            singleLine = true,
            leadingIcon = { Icon(TidoIcons.Search, null, tint = TidoColors.TextMuted, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(TidoIcons.Close, "Hapus", tint = TidoColors.TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TidoColors.TextPrimary,
                unfocusedTextColor = TidoColors.TextPrimary,
                focusedContainerColor = Color(0x1EFFFFFF),
                unfocusedContainerColor = Color(0x14FFFFFF),
                focusedBorderColor = TidoColors.BorderGlass,
                unfocusedBorderColor = TidoColors.BorderSoft
            )
        )
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Semua", "Lagu", "Album", "Artis").forEachIndexed { idx, label ->
                FilterPill(label, filter == idx) { filter = idx }
            }
        }
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TidoColors.AccentDefault, modifier = Modifier.size(28.dp))
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding)) {
            if (query.isBlank()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        Text("Ketik judul lagu, artis, atau album", color = TidoColors.TextDim, fontSize = 13.5.sp)
                    }
                }
            } else {
                if ((filter == 0 || filter == 3) && result.artists.isNotEmpty()) {
                    item(key = "s_artists") {
                        SectionHeader("Artis")
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(result.artists, key = { "sa_${it.id}" }) { ar ->
                                ShelfCard(ar.name, "Artis", ar.picture, true, solidLite) { onOpenArtist(ar) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                if ((filter == 0 || filter == 2) && result.albums.isNotEmpty()) {
                    item(key = "s_albums") {
                        SectionHeader("Album")
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(result.albums, key = { "sal_${it.id}" }) { alb ->
                                ShelfCard(alb.title, alb.artist, alb.cover, false, solidLite) { onOpenAlbum(alb) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                if ((filter == 0 || filter == 1) && result.tracks.isNotEmpty()) {
                    item(key = "s_tracks_hdr") { SectionHeader("Lagu") }
                    itemsIndexed(result.tracks, key = { i, t -> "st_${t.id}_$i" }) { idx, tr ->
                        TrackRow(tr, null, tr.id == currentTrackId, library.isLiked(tr.id), true,
                            { onPlayTracks(result.tracks, idx) }, { onToggleLike(tr) }, { onAddToPlaylist(tr) })
                    }
                }
                if (!loading && result.tracks.isEmpty() && result.albums.isEmpty() && result.artists.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            Text("Tidak ada hasil untuk \"$query\"", color = TidoColors.TextMuted, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    library: LibraryState,
    solidLite: Boolean,
    bottomPadding: Dp,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    onDeletePlaylist: (PlaylistItem) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onOpenArtist: (ArtistItem) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Playlist", "Album", "Artis").forEachIndexed { idx, lbl ->
                FilterPill(lbl, tab == idx) { tab = idx }
            }
            Spacer(Modifier.weight(1f))
            if (tab == 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(TidoColors.AccentDefault)
                        .clickable(onClick = onCreatePlaylist)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(TidoIcons.Plus, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Baru", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    if (library.playlists.isEmpty()) item { Text("Belum ada playlist tersimpan.", color = TidoColors.TextMuted, modifier = Modifier.padding(20.dp)) }
                    items(library.playlists, key = { "pl_${it.id}" }) { pl ->
                        Row(
                            modifier = Modifier.fillMaxWidth().fauxGlassCard(RoundedCornerShape(14.dp), solidLite = solidLite)
                                .clickable { onOpenPlaylist(pl) }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (pl.isLiked) {
                                Box(
                                    modifier = Modifier.size(50.dp).clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF7C3AED)))),
                                    contentAlignment = Alignment.Center
                                ) { Icon(TidoIcons.HeartFilled, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                            } else {
                                CoverImage(url = pl.tracks.firstOrNull()?.cover.orEmpty(), modifier = Modifier.size(50.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TidoColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pl.tracks.size} lagu", fontSize = 12.sp, color = TidoColors.TextMuted)
                            }
                            if (!pl.isLiked) {
                                IconButton(onClick = { onDeletePlaylist(pl) }) {
                                    Icon(TidoIcons.Trash, "Hapus", tint = TidoColors.TextDim, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (library.albums.isEmpty()) item { Text("Belum ada album tersimpan.", color = TidoColors.TextMuted, modifier = Modifier.padding(20.dp)) }
                    items(library.albums, key = { "alb_${it.id}" }) { alb ->
                        Row(
                            modifier = Modifier.fillMaxWidth().fauxGlassCard(RoundedCornerShape(14.dp), solidLite = solidLite)
                                .clickable { onOpenAlbum(alb) }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverImage(url = alb.cover, modifier = Modifier.size(50.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alb.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TidoColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(listOf(alb.artist, alb.year).filter { it.isNotBlank() }.joinToString(" • "), fontSize = 12.sp, color = TidoColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                2 -> {
                    if (library.artists.isEmpty()) item { Text("Belum ada artis yang diikuti.", color = TidoColors.TextMuted, modifier = Modifier.padding(20.dp)) }
                    items(library.artists, key = { "art_${it.id}" }) { ar ->
                        Row(
                            modifier = Modifier.fillMaxWidth().fauxGlassCard(RoundedCornerShape(14.dp), solidLite = solidLite)
                                .clickable { onOpenArtist(ar) }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverImage(url = ar.picture, circle = true, modifier = Modifier.size(50.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(ar.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TidoColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailScreen(
    detail: DetailPayload?,
    loading: Boolean,
    error: String?,
    currentTrackId: String?,
    library: LibraryState,
    solidLite: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    onToggleSave: (DetailPayload) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onToggleLike: (TrackItem) -> Unit,
    onMoreTrack: (TrackItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(TidoIcons.ArrowBack, "Kembali", tint = TidoColors.TextPrimary) }
            Text(
                text = detail?.title ?: "Memuat...",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TidoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            )
        }
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TidoColors.AccentDefault) }
            return
        }
        if (error != null || detail == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(error ?: "Data tidak tersedia", color = TidoColors.TextMuted, textAlign = TextAlign.Center)
            }
            return
        }
        val isSaved = when (detail.kind) {
            "album" -> library.isAlbumSaved(detail.id)
            "artist" -> library.isArtistSaved(detail.id)
            else -> false
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding)) {
            item(key = "d_hdr") {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CoverImage(url = detail.cover, circle = detail.kind == "artist", modifier = Modifier.size(188.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(detail.title, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = TidoColors.TextPrimary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    Text(listOf(detail.subtitle, detail.year).filter { it.isNotBlank() }.joinToString(" • "), fontSize = 13.sp, color = TidoColors.TextMuted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { if (detail.tracks.isNotEmpty()) onPlayTracks(detail.tracks, 0) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TidoColors.AccentDefault)
                        ) {
                            Icon(TidoIcons.Play, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Putar", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        if (detail.kind == "album" || detail.kind == "artist") {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isSaved) Color(0x332563EB) else Color(0x1EFFFFFF))
                                    .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(999.dp))
                                    .clickable { onToggleSave(detail) }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(if (isSaved) "Tersimpan" else "Simpan", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TidoColors.TextPrimary)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            itemsIndexed(detail.tracks, key = { i, t -> "dt_${t.id}_$i" }) { idx, tr ->
                TrackRow(tr, idx + 1, tr.id == currentTrackId, library.isLiked(tr.id), true,
                    { onPlayTracks(detail.tracks, idx) }, { onToggleLike(tr) }, { onMoreTrack(tr) })
            }
            if (detail.albums.isNotEmpty()) {
                item(key = "d_albums") {
                    Spacer(Modifier.height(12.dp))
                    SectionHeader("Album")
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(detail.albums, key = { "da_${it.id}" }) { alb ->
                            ShelfCard(alb.title, alb.year.ifBlank { alb.artist }, alb.cover, false, solidLite) { onOpenAlbum(alb) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) TidoColors.AccentDefault else Color(0x1BFFFFFF))
            .border(1.dp, if (selected) TidoColors.AccentDefault else TidoColors.BorderSoft, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) Color.White else TidoColors.TextSecondary)
    }
}

@Composable
fun TrackRow(
    track: TrackItem,
    index: Int?,
    isActive: Boolean,
    isLiked: Boolean,
    showHeart: Boolean,
    onClick: () -> Unit,
    onLikeClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
            .background(if (isActive) Color(0x222563EB) else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (index != null) {
            Text(
                index.toString(),
                fontSize = 12.5.sp,
                color = if (isActive) TidoColors.AccentDefault else TidoColors.TextDim,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        CoverImage(url = track.cover, modifier = Modifier.size(46.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                track.title,
                fontSize = 14.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (isActive) Color(0xFF93C5FD) else TidoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (track.durationSec > 0) "${track.artist} • ${formatDurationMs(track.durationSec * 1000L)}" else track.artist,
                fontSize = 12.sp,
                color = TidoColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showHeart) {
            IconButton(onClick = onLikeClick, modifier = Modifier.size(34.dp)) {
                Icon(
                    if (isLiked) TidoIcons.HeartFilled else TidoIcons.HeartOutline,
                    "Suka",
                    tint = if (isLiked) Color(0xFFF43F5E) else TidoColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(TidoIcons.MoreVert, "Opsi", tint = TidoColors.TextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    state: PlayerUiState,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    onOpenFull: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onStartRadio: () -> Unit = {}
) {
    val track = state.currentTrack ?: return
    val accent = remember(state.ambient) { eqAccentColor(state.ambient) }
    val shape = RoundedCornerShape(20.dp)
    val dur = durationProvider().coerceAtLeast(1L)
    val pos = positionProvider().coerceIn(0L, dur)
    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val sliderVal = if (dragging) dragFrac else (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xE81C1E26),
                        Color(0xF012141A)
                    )
                ),
                shape
            )
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.14f),
                        Color.Transparent,
                        accent.copy(alpha = 0.08f)
                    )
                ),
                shape
            )
            .border(1.dp, Color(0x28FFFFFF), shape)
            .clickable(onClick = onOpenFull)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Baris 1: Cover + Judul/Artis + Pill Kualitas | Play/Pause + Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverImage(
                    url = track.cover,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(0.8.dp, Color(0x26FFFFFF), RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        track.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        track.artist,
                        fontSize = 12.sp,
                        color = TidoColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val qText = state.activeQualityDetail.ifBlank { state.activeQualityBadge }
                    if (qText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x33000000))
                                .border(0.7.dp, Color(0x24FFFFFF), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    qText.uppercase(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE2E8F0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            if (state.isPlaying) TidoIcons.Pause else TidoIcons.Play,
                            "Putar/Jeda",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                    Icon(TidoIcons.SkipNext, "Berikutnya", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(6.dp))

            // Baris 2: Waktu kiri - Slider - Waktu kanan
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatDurationMs(if (dragging) (dragFrac * dur).toLong() else pos),
                    fontSize = 10.sp,
                    color = TidoColors.TextMuted
                )
                Slider(
                    value = sliderVal,
                    onValueChange = {
                        dragging = true
                        dragFrac = it
                    },
                    onValueChangeFinished = {
                        onSeek((dragFrac * dur).toLong())
                        dragging = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color(0x33FFFFFF)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp)
                        .padding(horizontal = 6.dp)
                )
                Text(
                    formatDurationMs(dur),
                    fontSize = 10.sp,
                    color = TidoColors.TextMuted
                )
            }

            Spacer(Modifier.height(4.dp))

            // Baris 3: Pill Antrean (kiri) | Radio & Download (kanan)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x22FFFFFF))
                        .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenQueue)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(TidoIcons.Queue, "Antrean", tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            state.queue.size.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onStartRadio, modifier = Modifier.size(30.dp)) {
                    Icon(TidoIcons.Radio, "Radio", tint = TidoColors.TextSecondary, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(2.dp))
                IconButton(onClick = onToggleLike, modifier = Modifier.size(30.dp)) {
                    Icon(
                        if (state.isLiked) TidoIcons.HeartFilled else TidoIcons.HeartOutline,
                        "Suka",
                        tint = if (state.isLiked) Color(0xFFF43F5E) else TidoColors.TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xE813161F))
            .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val active = tab == selected
                val icon = when (tab) {
                    MainTab.HOME -> TidoIcons.Home
                    MainTab.SEARCH -> TidoIcons.Search
                    MainTab.LIBRARY -> TidoIcons.Library
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) Color(0x24FFFFFF) else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                ) {
                    Icon(
                        icon,
                        tab.label,
                        tint = if (active) Color.White else TidoColors.TextDim,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tab.label,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color.White else TidoColors.TextDim
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingDockAndMiniPlayer(
    selectedTab: MainTab,
    compact: Boolean,
    state: PlayerUiState,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    onSelectTab: (MainTab) -> Unit,
    onExpandDock: () -> Unit,
    onOpenFull: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenQueue: () -> Unit,
    onStartRadio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIcon = when (selectedTab) {
        MainTab.HOME -> TidoIcons.Home
        MainTab.SEARCH -> TidoIcons.Search
        MainTab.LIBRARY -> TidoIcons.Library
    }

    AnimatedContent(
        targetState = compact && state.currentTrack != null,
        transitionSpec = {
            (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 3 }) togetherWith
                (fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 3 })
        },
        label = "floating_dock_mode",
        modifier = modifier.fillMaxWidth()
    ) { isCompact ->
        if (isCompact) {
            val track = state.currentTrack ?: return@AnimatedContent
            val accent = remember(state.ambient) { eqAccentColor(state.ambient) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tombol tab aktif (lingkaran) — ketuk untuk melebarkan kembali
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xEB151822))
                        .border(1.dp, Color(0x2AFFFFFF), CircleShape)
                        .clickable(onClick = onExpandDock),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(activeIcon, selectedTab.label, tint = Color.White, modifier = Modifier.size(21.dp))
                }

                // Mini player ringkas (kapsul)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xEB151822))
                        .border(1.dp, Color(0x2AFFFFFF), RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenFull)
                        .padding(start = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverImage(
                        url = track.cover,
                        circle = true,
                        modifier = Modifier
                            .size(36.dp)
                            .border(0.8.dp, accent.copy(alpha = 0.55f), CircleShape)
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track.title,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artist,
                            fontSize = 10.5.sp,
                            color = TidoColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(34.dp)) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                if (state.isPlaying) TidoIcons.Pause else TidoIcons.Play,
                                "Putar/Jeda",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                        Icon(TidoIcons.SkipNext, "Berikutnya", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                MiniPlayerBar(
                    state = state,
                    positionProvider = positionProvider,
                    durationProvider = durationProvider,
                    onOpenFull = onOpenFull,
                    onToggleLike = onToggleLike,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    onSeek = onSeek,
                    onOpenQueue = onOpenQueue,
                    onStartRadio = onStartRadio
                )
                BottomNavBar(
                    selected = selectedTab,
                    onSelect = onSelectTab
                )
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun FullPlayerOverlay(
    visible: Boolean,
    state: PlayerUiState,
    solidLite: Boolean,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    onCollapse: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenQuality: () -> Unit,
    onStartRadio: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenPeq: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    lyrics: LyricsData? = null,
    lyricsLoading: Boolean = false,
    onSelectQueueIndex: (Int) -> Unit = {},
    onToggleAutoplayRadio: () -> Unit = {},
    onAddTrackToPlaylist: ((TrackItem) -> Unit)? = null,
    onSelectQuality: ((AudioQualityOption) -> Unit)? = null,
    onFetchMotionCover: (suspend (source: String, track: TrackItem) -> MotionCoverData?)? = null,
    onFetchMotionPalette: (suspend (rawUrl: String) -> MotionPaletteData?)? = null,
    motionRequestHeaders: ((playbackUrl: String) -> Map<String, String>)? = null
) {
    AnimatedVisibility(
        visible = visible && state.currentTrack != null,
        enter = slideInVertically(tween(260)) { it } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160))
    ) {
        val track = state.currentTrack ?: return@AnimatedVisibility
        val fpCtx = androidx.compose.ui.platform.LocalContext.current
        val fpPrefs = remember(fpCtx) { fpCtx.getSharedPreferences("tido_ui", android.content.Context.MODE_PRIVATE) }
        var stripMode by remember { mutableStateOf(fpPrefs.getString("fp_strip_mode", "lyrics") ?: "lyrics") }
        var showMoreModal by remember { mutableStateOf(false) }
        var showQualityMenu by remember { mutableStateOf(false) }
        var motionMode by remember { mutableStateOf(fpPrefs.getString("fp_motion_mode", "OFF") ?: "OFF") }
        val setMotionMode: (String) -> Unit = { mode ->
            val safe = when (mode.uppercase()) {
                "TIDAL" -> "TIDAL"
                "APPLE" -> "APPLE"
                else -> "OFF"
            }
            motionMode = safe
            fpPrefs.edit().putString("fp_motion_mode", safe).apply()
        }
        val setStripMode: (String) -> Unit = { mode ->
            val safe = if (mode == "viz") "viz" else "lyrics"
            stripMode = safe
            fpPrefs.edit().putString("fp_strip_mode", safe).apply()
        }
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

        // Sampul animasi (default OFF) + palet/ambient frame pertama
        val lifecycleOwner = LocalLifecycleOwner.current
        var isResumed by remember { mutableStateOf(true) }
        DisposableEffect(lifecycleOwner) {
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            val obs = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> isResumed = true
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(obs)
            onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
        }

        val motionSource = remember(motionMode) {
            when (motionMode.uppercase()) {
                "TIDAL" -> "tidal"
                "APPLE" -> "apple"
                else -> "off"
            }
        }
        val motionKey = remember(motionSource, track.id, track.title, track.artist, track.album) {
            if (motionSource == "off") "" else "$motionSource|${track.id}|${track.title}|${track.artist}|${track.album}"
        }
        val motionCoverCache = remember { HashMap<String, MotionCoverData>() }
        val motionFailAt = remember { HashMap<String, Long>() }
        val motionPaletteCache = remember {
            object : LinkedHashMap<String, AmbientBackdrop>(16, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AmbientBackdrop>?): Boolean = size > 12
            }
        }
        val motionPaletteFailAt = remember { HashMap<String, Long>() }

        var motionCoverEntry by remember { mutableStateOf<Pair<String, MotionCoverData>?>(null) }
        var motionPlayingFrameKey by remember { mutableStateOf("") }
        var motionAmbientEntry by remember { mutableStateOf<Pair<String, AmbientBackdrop>?>(null) }

        val canRunMotion = visible && isResumed && state.isPlaying && pagerState.currentPage == 0 &&
            motionSource != "off" && onFetchMotionCover != null

        LaunchedEffect(motionKey, canRunMotion, onFetchMotionCover) {
            if (motionSource == "off" || motionKey.isEmpty()) {
                motionCoverEntry = null
                motionPlayingFrameKey = ""
                motionAmbientEntry = null
                return@LaunchedEffect
            }
            val cached = motionCoverCache[motionKey]
            if (cached != null) {
                motionCoverEntry = motionKey to cached
                return@LaunchedEffect
            }
            if (!canRunMotion) return@LaunchedEffect
            val lastFail = motionFailAt[motionKey] ?: 0L
            if (System.currentTimeMillis() - lastFail < 60_000L) return@LaunchedEffect

            val fetched = onFetchMotionCover?.invoke(motionSource, track)
            if (fetched == null || fetched.url.isBlank()) {
                motionFailAt[motionKey] = System.currentTimeMillis()
                if (motionCoverEntry?.first == motionKey) motionCoverEntry = null
                return@LaunchedEffect
            }
            motionFailAt.remove(motionKey)
            if (motionCoverCache.size > 64) motionCoverCache.clear()
            motionCoverCache[motionKey] = fetched
            motionCoverEntry = motionKey to fetched
        }

        val activeMotionTarget = remember(motionCoverEntry, motionKey) {
            motionCoverEntry
                ?.takeIf { it.first == motionKey && it.second.url.isNotBlank() }
                ?.let { toMotionPlaybackUrl(it.second.url, it.second.type) }
        }
        val shouldPlayMotionNow = canRunMotion && activeMotionTarget != null
        val motionFrameShowing = shouldPlayMotionNow && motionPlayingFrameKey == motionKey

        LaunchedEffect(motionKey, activeMotionTarget?.rawUrl, motionFrameShowing, onFetchMotionPalette) {
            val target = activeMotionTarget
            if (!motionFrameShowing || target == null) {
                if (motionAmbientEntry != null) motionAmbientEntry = null
                return@LaunchedEffect
            }
            val cachedAmb = motionPaletteCache[target.rawUrl]
            if (cachedAmb != null) {
                motionAmbientEntry = target.rawUrl to cachedAmb
                return@LaunchedEffect
            }
            val fetcher = onFetchMotionPalette ?: return@LaunchedEffect
            val lastFail = motionPaletteFailAt[target.rawUrl] ?: 0L
            if (System.currentTimeMillis() - lastFail < 60_000L) return@LaunchedEffect

            val pal = fetcher(target.rawUrl)
            if (pal == null || !pal.ok) {
                motionPaletteFailAt[target.rawUrl] = System.currentTimeMillis()
                return@LaunchedEffect
            }
            val built = withContext(Dispatchers.Default) {
                decodeMotionPosterAmbient(pal, fallbackAmbient = state.ambient)
            }
            if (built != null) {
                motionPaletteFailAt.remove(target.rawUrl)
                motionPaletteCache[target.rawUrl] = built
                motionAmbientEntry = target.rawUrl to built
            } else {
                motionPaletteFailAt[target.rawUrl] = System.currentTimeMillis()
            }
        }

        val effectiveAmbient = if (motionFrameShowing && activeMotionTarget != null) {
            motionAmbientEntry?.takeIf { it.first == activeMotionTarget.rawUrl }?.second ?: state.ambient
        } else {
            state.ambient
        }

        val accent = remember(effectiveAmbient) { eqAccentColor(effectiveAmbient) }
        val accentSoft = remember(effectiveAmbient) { fpAccentSoftColor(effectiveAmbient) }
        val accentFg = remember(effectiveAmbient) { fpAccentFgColor(effectiveAmbient) }
        val fpScope = rememberCoroutineScope()
        val queueDimProgress = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        val accentDark = remember(accent) {
            Color(
                red = (accent.red * 0.35f).coerceIn(0f, 1f),
                green = (accent.green * 0.35f).coerceIn(0f, 1f),
                blue = (accent.blue * 0.35f).coerceIn(0f, 1f),
                alpha = 1f
            )
        }


        val blurFpBg = showMoreModal && !solidLite && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blurFpBg) Modifier.blur(16.dp) else Modifier)
            ) {
            AmbientBackdropLayer(ambient = effectiveAmbient, solidLite = solidLite)
            if (queueDimProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070A16).copy(alpha = 0.48f * queueDimProgress))
                )
            }
            val fpCfg = LocalConfiguration.current
            val isLandscape = fpCfg.screenWidthDp > fpCfg.screenHeightDp && fpCfg.screenWidthDp >= 560
            val fpLayoutDir = LocalLayoutDirection.current
            val fpOuterMod = if (isLandscape) {
                val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
                val padStart = safeInsets.calculateStartPadding(fpLayoutDir).coerceAtLeast(18.dp)
                val padEnd = safeInsets.calculateEndPadding(fpLayoutDir).coerceAtLeast(18.dp)
                val padTop = safeInsets.calculateTopPadding().coerceAtLeast(6.dp)
                val padBottom = safeInsets.calculateBottomPadding().coerceAtLeast(4.dp)
                Modifier
                    .fillMaxSize()
                    .padding(start = padStart, end = padEnd, top = padTop, bottom = padBottom)
            } else {
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            }
            Column(
                modifier = fpOuterMod,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = if (isLandscape) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .tidoDropShadow(alpha = 0.24f, blurRadius = 9.dp, offsetY = 4.dp)
                            .tidoDropShadow(alpha = 0.14f, blurRadius = 3.dp, offsetY = 1.5.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(Color(0xA31C222E), Color(0xB810151E))))
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    0.00f to Color(0x42FFFFFF),
                                    0.30f to Color(0x22FFFFFF),
                                    1.00f to Color(0x14FFFFFF)
                                ),
                                CircleShape
                            )
                            .clickable(onClick = onCollapse),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(TidoIcons.ChevronDown, "Tutup", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .tidoDropShadow(alpha = 0.24f, blurRadius = 9.dp, offsetY = 4.dp)
                            .tidoDropShadow(alpha = 0.14f, blurRadius = 3.dp, offsetY = 1.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xA31C222E), Color(0xB810151E))))
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    0.00f to Color(0x40FFFFFF),
                                    0.30f to Color(0x22FFFFFF),
                                    1.00f to Color(0x14FFFFFF)
                                ),
                                RoundedCornerShape(999.dp)
                            )
                            .padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pActive = pagerState.currentPage == 0
                        Box(
                            modifier = Modifier
                                .then(
                                    if (pActive) {
                                        Modifier
                                            .tidoDropShadow(alpha = 0.18f, blurRadius = 5.dp, offsetY = 2.dp)
                                            .tidoDropShadow(color = accent, alpha = 0.12f, blurRadius = 4.dp, offsetY = 0.dp)
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (pActive) accent else Color.Transparent)
                                .then(
                                    if (pActive) {
                                        Modifier.border(
                                            0.8.dp,
                                            Brush.verticalGradient(
                                                0.00f to Color(0x45FFFFFF),
                                                0.55f to Color(0x14FFFFFF),
                                                1.00f to Color.Transparent
                                            ),
                                            RoundedCornerShape(999.dp)
                                        )
                                    } else Modifier
                                )
                                .clickable { fpScope.launch { pagerState.animateScrollToPage(0) } }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "Pemutar",
                                fontSize = 11.5.sp,
                                fontWeight = if (pagerState.currentPage == 0) FontWeight.Bold else FontWeight.Medium,
                                color = if (pagerState.currentPage == 0) accentFg else TidoColors.TextSecondary
                            )
                        }
                        val qActive = pagerState.currentPage == 1
                        Box(
                            modifier = Modifier
                                .then(
                                    if (qActive) {
                                        Modifier
                                            .tidoDropShadow(alpha = 0.18f, blurRadius = 5.dp, offsetY = 2.dp)
                                            .tidoDropShadow(color = accent, alpha = 0.12f, blurRadius = 4.dp, offsetY = 0.dp)
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (qActive) accent else Color.Transparent)
                                .then(
                                    if (qActive) {
                                        Modifier.border(
                                            0.8.dp,
                                            Brush.verticalGradient(
                                                0.00f to Color(0x45FFFFFF),
                                                0.55f to Color(0x14FFFFFF),
                                                1.00f to Color.Transparent
                                            ),
                                            RoundedCornerShape(999.dp)
                                        )
                                    } else Modifier
                                )
                                .clickable { fpScope.launch { pagerState.animateScrollToPage(1) } }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "Daftar Putar (${state.queue.size})",
                                fontSize = 11.5.sp,
                                fontWeight = if (qActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (qActive) accentFg else TidoColors.TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .tidoDropShadow(alpha = 0.24f, blurRadius = 9.dp, offsetY = 4.dp)
                            .tidoDropShadow(alpha = 0.14f, blurRadius = 3.dp, offsetY = 1.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xA31C222E), Color(0xB810151E))))
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    0.00f to Color(0x40FFFFFF),
                                    0.30f to Color(0x22FFFFFF),
                                    1.00f to Color(0x14FFFFFF)
                                ),
                                RoundedCornerShape(999.dp)
                            )
                            .clickable {
                                showMoreModal = false
                                showQualityMenu = !showQualityMenu
                            }
                            .padding(start = 9.dp, end = 11.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .drawBehind {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                0.00f to accent.copy(alpha = 0.78f),
                                                0.55f to accent.copy(alpha = 0.30f),
                                                1.00f to Color.Transparent,
                                                radius = 10.dp.toPx()
                                            ),
                                            radius = 10.dp.toPx()
                                        )
                                        drawCircle(color = accentSoft, radius = size.minDimension / 2f)
                                    }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    state.activeQualityBadge.ifBlank { state.selectedQuality.shortLabel }.uppercase(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentSoft,
                                    lineHeight = 11.sp,
                                    maxLines = 1
                                )
                                if (state.activeQualityDetail.isNotBlank()) {
                                    Text(
                                        state.activeQualityDetail,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = accentSoft.copy(alpha = 0.88f),
                                        lineHeight = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    beyondBoundsPageCount = 0
                ) { page ->
                    if (page == 0) {
                        val accentGlow = accent
                        val accentCore = accentSoft

                        val coverContent: @Composable () -> Unit = {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CoverImage(
                                    url = track.cover,
                                    modifier = Modifier.fillMaxSize()
                                )
                                val curTarget = activeMotionTarget
                                if (motionSource != "off" && curTarget != null) {
                                    MotionCoverVideoLayer(
                                        target = curTarget,
                                        playNow = shouldPlayMotionNow,
                                        requestHeadersProvider = motionRequestHeaders,
                                        onPlayingFrameChanged = { playing ->
                                            motionPlayingFrameKey = if (playing) motionKey else {
                                                if (motionPlayingFrameKey == motionKey) "" else motionPlayingFrameKey
                                            }
                                        },
                                        onError = {
                                            motionFailAt[motionKey] = System.currentTimeMillis()
                                            if (motionCoverEntry?.first == motionKey) motionCoverEntry = null
                                            if (motionPlayingFrameKey == motionKey) motionPlayingFrameKey = ""
                                            if (motionAmbientEntry?.first == curTarget.rawUrl) motionAmbientEntry = null
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        val renderMetaAndPill: @Composable (Boolean, Boolean) -> Unit = { landscape, compact ->
                            val titleSize = if (!landscape) 21.sp else if (compact) 16.sp else 18.sp
                            val artistSize = if (!landscape) 14.sp else if (compact) 12.sp else 13.sp
                            val albumSize = if (!landscape) 12.sp else if (compact) 10.5.sp else 11.sp
                            val albumColor = if (landscape) Color.White.copy(alpha = 0.56f) else TidoColors.TextDim
                            val pillBtnSize = if (compact) 30.dp else 34.dp
                            val heartSize = if (compact) 17.dp else 19.dp
                            val iconSize = if (compact) 16.dp else 18.dp
                            val pillPadH = if (compact) 5.dp else 6.dp
                            val pillPadV = if (!landscape) 4.dp else if (compact) 2.dp else 3.dp

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        track.title,
                                        fontSize = titleSize,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!compact) Spacer(Modifier.height(if (landscape) 1.dp else 2.dp))
                                    Text(track.artist, fontSize = artistSize, color = TidoColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (track.album.isNotBlank()) {
                                        Text(track.album, fontSize = albumSize, color = albumColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Spacer(Modifier.width(if (compact) 8.dp else 10.dp))
                                Row(
                                    modifier = Modifier
                                        .tidoDropShadow(alpha = 0.22f, blurRadius = 9.dp, offsetY = 4.dp)
                                        .tidoDropShadow(alpha = 0.13f, blurRadius = 3.dp, offsetY = 1.5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0x16FFFFFF))
                                        .border(
                                            1.dp,
                                            Brush.verticalGradient(
                                                0.00f to Color(0x40FFFFFF),
                                                0.30f to Color(0x22FFFFFF),
                                                1.00f to Color(0x14FFFFFF)
                                            ),
                                            RoundedCornerShape(999.dp)
                                        )
                                        .padding(horizontal = pillPadH, vertical = pillPadV),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (compact) {
                                        Box(
                                            modifier = Modifier.size(pillBtnSize).clip(CircleShape).clickable(onClick = onToggleLike),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (state.isLiked) TidoIcons.HeartFilled else TidoIcons.HeartOutline,
                                                "Suka",
                                                tint = if (state.isLiked) Color(0xFFF43F5E) else Color(0xEBFFFFFF),
                                                modifier = Modifier.size(heartSize)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier.size(pillBtnSize).clip(CircleShape).clickable(onClick = onOpenLyrics),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                FullLyricsNoteIcon,
                                                "Lirik Penuh",
                                                tint = Color(0xEBFFFFFF),
                                                modifier = Modifier.size(iconSize)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier.size(pillBtnSize).clip(CircleShape).clickable {
                                                showQualityMenu = false
                                                showMoreModal = true
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(MoreHorizIcon, "Opsi pemutar", tint = Color(0xEBFFFFFF), modifier = Modifier.size(iconSize))
                                        }
                                    } else {
                                        IconButton(onClick = onToggleLike, modifier = Modifier.size(pillBtnSize)) {
                                            Icon(
                                                if (state.isLiked) TidoIcons.HeartFilled else TidoIcons.HeartOutline,
                                                "Suka",
                                                tint = if (state.isLiked) Color(0xFFF43F5E) else Color(0xEBFFFFFF),
                                                modifier = Modifier.size(heartSize)
                                            )
                                        }
                                        IconButton(onClick = onOpenLyrics, modifier = Modifier.size(pillBtnSize)) {
                                            Icon(
                                                FullLyricsNoteIcon,
                                                "Lirik Penuh",
                                                tint = Color(0xEBFFFFFF),
                                                modifier = Modifier.size(iconSize)
                                            )
                                        }
                                        IconButton(onClick = {
                                            showQualityMenu = false
                                            showMoreModal = true
                                        }, modifier = Modifier.size(pillBtnSize)) {
                                            Icon(MoreHorizIcon, "Opsi pemutar", tint = Color(0xEBFFFFFF), modifier = Modifier.size(iconSize))
                                        }
                                    }
                                }
                            }
                        }

                        val renderSeekBar: @Composable (Boolean) -> Unit = { landscape ->
                            val barH = if (landscape) 22.dp else 26.dp
                            val thumbDp = if (landscape) 5.2.dp else 5.8.dp
                            val haloDp = if (landscape) 11.dp else 12.5.dp
                            val timeFont = if (landscape) 10.5.sp else 11.5.sp
                            val curPosProv by rememberUpdatedState(positionProvider)
                            val curDurProv by rememberUpdatedState(durationProvider)
                            val dur by remember { derivedStateOf { curDurProv().coerceAtLeast(1L) } }
                            val posSec by remember { derivedStateOf { curPosProv().coerceIn(0L, dur) / 1000L } }
                            val posDisplayMs = posSec * 1000L
                            var dragging by remember { mutableStateOf(false) }
                            var dragPos by remember { mutableFloatStateOf(0f) }
                            val sliderVal = if (dragging) dragPos else (posDisplayMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)

                            Box(
                                modifier = Modifier.fillMaxWidth().height(barH),
                                contentAlignment = Alignment.Center
                            ) {
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barH)
                                        .drawBehind {
                                            val trackH = 3.8.dp.toPx()
                                            val y = (size.height - trackH) / 2f
                                            val thumbR = thumbDp.toPx()
                                            val activeW = (size.width * sliderVal).coerceIn(0f, size.width)
                                            val tx = activeW.coerceIn(thumbR + 0.8.dp.toPx(), size.width - thumbR - 0.8.dp.toPx())
                                            val ty = size.height / 2f

                                            drawRoundRect(
                                                color = Color(0x29FFFFFF),
                                                topLeft = Offset(0f, y),
                                                size = androidx.compose.ui.geometry.Size(size.width, trackH),
                                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH, trackH)
                                            )
                                            if (activeW > 1f) {
                                                drawRoundRect(
                                                    brush = Brush.horizontalGradient(
                                                        colors = listOf(accent.copy(alpha = 0.56f), accentCore),
                                                        startX = 0f,
                                                        endX = activeW
                                                    ),
                                                    topLeft = Offset(0f, y),
                                                    size = androidx.compose.ui.geometry.Size(activeW, trackH),
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH, trackH)
                                                )
                                            }
                                            val haloR = haloDp.toPx()
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    0.00f to accentGlow.copy(alpha = 0.55f),
                                                    0.48f to accentGlow.copy(alpha = 0.44f),
                                                    0.72f to accentGlow.copy(alpha = 0.14f),
                                                    1.00f to Color.Transparent,
                                                    center = Offset(tx, ty),
                                                    radius = haloR
                                                ),
                                                radius = haloR,
                                                center = Offset(tx, ty)
                                            )
                                            drawCircle(Color.White, radius = thumbR, center = Offset(tx, ty))
                                            drawCircle(
                                                color = accentCore.copy(alpha = 0.85f),
                                                radius = thumbR,
                                                center = Offset(tx, ty),
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
                                            )
                                        }
                                )
                                Slider(
                                    value = sliderVal,
                                    onValueChange = { dragging = true; dragPos = it },
                                    onValueChangeFinished = { onSeek((dragPos * dur).toLong()); dragging = false },
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.Transparent,
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                    modifier = Modifier.fillMaxWidth().alpha(0f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatDurationMs(if (dragging) (dragPos * dur).toLong() else posDisplayMs), fontSize = timeFont, color = TidoColors.TextMuted)
                                Text(formatDurationMs(dur), fontSize = timeFont, color = TidoColors.TextMuted)
                            }
                        }

                        val renderTransport: @Composable (Boolean, Boolean) -> Unit = { landscape, compact ->
                            val modeW = if (!landscape) 48.dp else if (compact) 28.dp else 34.dp
                            val modeH = if (!landscape) 52.dp else if (compact) 34.dp else 40.dp
                            val modeIcon = if (!landscape) 20.dp else if (compact) 15.dp else 18.dp
                            val skipBtn = if (!landscape) 46.dp else if (compact) 28.dp else 34.dp
                            val skipIcon = if (!landscape) 24.dp else if (compact) 17.dp else 20.dp
                            val playOuter = if (!landscape) 78.dp else if (compact) 48.dp else 58.dp
                            val ringDp = if (!landscape) 32.dp else if (compact) 19.5.dp else 23.dp
                            val shadowOffDp = if (!landscape) 5.dp else 3.dp
                            val shadowPadDp = if (!landscape) 8.dp else if (compact) 4.dp else 5.dp
                            val haloPadDp = if (!landscape) 10.dp else if (compact) 6.dp else 7.dp
                            val glowStrokeDp = if (!landscape) 3.2.dp else if (compact) 2.4.dp else 2.6.dp
                            val coreStrokeDp = if (!landscape) 2.0.dp else if (compact) 1.6.dp else 1.8.dp
                            val playTap = if (!landscape) 64.dp else if (compact) 42.dp else 48.dp
                            val playIcon = if (!landscape) 26.dp else if (compact) 18.dp else 21.dp
                            val spinSize = if (!landscape) 24.dp else if (compact) 18.dp else 20.dp
                            val dotSize = if (!landscape) 4.5.dp else if (compact) 3.5.dp else 4.dp
                            val dotPadBottom = if (!landscape) 2.dp else 1.dp
                            val dotGlowDp = if (!landscape) 6.5.dp else if (compact) 5.5.dp else 6.dp
                            val dotCoreDp = if (!landscape) 2.2.dp else if (compact) 1.8.dp else 2.dp
                            val oneFont = if (!landscape) 8.sp else if (compact) 6.5.sp else 7.sp
                            val rowMod = if (landscape) Modifier else Modifier.fillMaxWidth()
                            val rowArr = if (!landscape) Arrangement.SpaceEvenly else if (compact) Arrangement.spacedBy(2.dp) else Arrangement.spacedBy(4.dp)

                            Row(
                                modifier = rowMod,
                                horizontalArrangement = rowArr,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(width = modeW, height = modeH),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (landscape) {
                                        Box(
                                            modifier = Modifier.size(modeW).clip(CircleShape).clickable(onClick = onToggleShuffle),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                TidoIcons.Shuffle,
                                                "Acak",
                                                tint = if (state.shuffle) accentCore else Color(0x9ECBD5E1),
                                                modifier = Modifier.size(modeIcon)
                                            )
                                        }
                                    } else {
                                        IconButton(onClick = onToggleShuffle) {
                                            Icon(
                                                TidoIcons.Shuffle,
                                                "Acak",
                                                tint = if (state.shuffle) accentCore else Color(0x9ECBD5E1),
                                                modifier = Modifier.size(modeIcon)
                                            )
                                        }
                                    }
                                    if (state.shuffle) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = dotPadBottom)
                                                .size(dotSize)
                                                .drawBehind {
                                                    drawCircle(
                                                        brush = Brush.radialGradient(
                                                            0.00f to accentGlow.copy(alpha = 0.48f),
                                                            0.46f to accentGlow.copy(alpha = 0.16f),
                                                            1.00f to Color.Transparent,
                                                            radius = dotGlowDp.toPx()
                                                        ),
                                                        radius = dotGlowDp.toPx()
                                                    )
                                                    drawCircle(color = accentCore, radius = dotCoreDp.toPx())
                                                }
                                        )
                                    }
                                }
                                if (landscape) {
                                    Box(
                                        modifier = Modifier.size(skipBtn).clip(CircleShape).clickable(onClick = onPrev),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(TidoIcons.SkipPrev, "Sebelumnya", tint = Color(0xF0F1F5F9), modifier = Modifier.size(skipIcon))
                                    }
                                } else {
                                    IconButton(onClick = onPrev, modifier = Modifier.size(skipBtn)) {
                                        Icon(TidoIcons.SkipPrev, "Sebelumnya", tint = Color(0xF0F1F5F9), modifier = Modifier.size(skipIcon))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(playOuter)
                                        .drawBehind {
                                            val ringR = ringDp.toPx()
                                            val shadowCenter = Offset(center.x, center.y + shadowOffDp.toPx())
                                            val shadowR = ringR + shadowPadDp.toPx()
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    0.00f to Color.Black.copy(alpha = 0.18f),
                                                    0.55f to Color.Black.copy(alpha = 0.10f),
                                                    1.00f to Color.Transparent,
                                                    center = shadowCenter,
                                                    radius = shadowR
                                                ),
                                                radius = shadowR,
                                                center = shadowCenter
                                            )
                                            val outerR = ringR + haloPadDp.toPx()
                                            val ringRatio = (ringR / outerR).coerceIn(0.1f, 0.9f)
                                            val rem = 1f - ringRatio
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    0.00f to Color.Transparent,
                                                    (ringRatio - 0.02f).coerceAtLeast(0f) to Color.Transparent,
                                                    ringRatio to accentGlow.copy(alpha = 0.34f),
                                                    ringRatio + rem * 0.30f to accentGlow.copy(alpha = 0.13f),
                                                    ringRatio + rem * 0.65f to accentGlow.copy(alpha = 0.03f),
                                                    1.00f to Color.Transparent,
                                                    center = center,
                                                    radius = outerR
                                                ),
                                                radius = outerR,
                                                center = center
                                            )
                                            val fillCenter = Offset(center.x, center.y + ringR * 0.44f)
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    0.00f to accent.copy(alpha = 0.14f),
                                                    0.55f to Color(0xA6141922),
                                                    1.00f to Color(0xC20B0E14),
                                                    center = fillCenter,
                                                    radius = ringR * 1.45f
                                                ),
                                                radius = ringR,
                                                center = center
                                            )
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    0.00f to Color.Transparent,
                                                    0.78f to Color.Transparent,
                                                    0.94f to accentCore.copy(alpha = 0.08f),
                                                    1.00f to accentCore.copy(alpha = 0.18f),
                                                    center = center,
                                                    radius = ringR
                                                ),
                                                radius = ringR,
                                                center = center
                                            )
                                            drawCircle(
                                                color = accentGlow.copy(alpha = 0.12f),
                                                radius = ringR,
                                                center = center,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = glowStrokeDp.toPx())
                                            )
                                            drawCircle(
                                                color = accentCore,
                                                radius = ringR,
                                                center = center,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = coreStrokeDp.toPx())
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(playTap)
                                            .clip(CircleShape)
                                            .clickable(onClick = onTogglePlay),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (state.isBuffering) {
                                            CircularProgressIndicator(color = Color.White, strokeWidth = if (compact) 2.2.dp else 2.6.dp, modifier = Modifier.size(spinSize))
                                        } else {
                                            Icon(if (state.isPlaying) TidoIcons.Pause else TidoIcons.Play, "Putar/Jeda", tint = Color.White, modifier = Modifier.size(playIcon))
                                        }
                                    }
                                }
                                if (landscape) {
                                    Box(
                                        modifier = Modifier.size(skipBtn).clip(CircleShape).clickable(onClick = onNext),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(TidoIcons.SkipNext, "Berikutnya", tint = Color(0xF0F1F5F9), modifier = Modifier.size(skipIcon))
                                    }
                                } else {
                                    IconButton(onClick = onNext, modifier = Modifier.size(skipBtn)) {
                                        Icon(TidoIcons.SkipNext, "Berikutnya", tint = Color(0xF0F1F5F9), modifier = Modifier.size(skipIcon))
                                    }
                                }
                                Box(
                                    modifier = Modifier.size(width = modeW, height = modeH),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val isRadioMode = state.radioActive || state.repeatMode == RepeatMode.RADIO
                                    val repeatActive = state.radioActive || state.repeatMode != RepeatMode.OFF
                                    val loopDesc = when {
                                        state.radioActive -> "Radio aktif — ketuk untuk matikan Radio & aktifkan Loop"
                                        state.repeatMode == RepeatMode.ALL -> "Loop: Semua"
                                        state.repeatMode == RepeatMode.ONE -> "Loop: 1 lagu"
                                        state.repeatMode == RepeatMode.RADIO -> "Autoplay Radio"
                                        else -> "Loop: Mati"
                                    }
                                    Box(contentAlignment = Alignment.Center) {
                                        if (landscape) {
                                            Box(
                                                modifier = Modifier.size(modeW).clip(CircleShape).clickable(onClick = onCycleRepeat),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    if (isRadioMode) ArrowRightIcon else TidoIcons.Repeat,
                                                    loopDesc,
                                                    tint = if (repeatActive) accentCore else Color(0x9ECBD5E1),
                                                    modifier = Modifier.size(modeIcon)
                                                )
                                            }
                                        } else {
                                            IconButton(onClick = onCycleRepeat) {
                                                Icon(
                                                    if (isRadioMode) ArrowRightIcon else TidoIcons.Repeat,
                                                    loopDesc,
                                                    tint = if (repeatActive) accentCore else Color(0x9ECBD5E1),
                                                    modifier = Modifier.size(modeIcon)
                                                )
                                            }
                                        }
                                        if (!state.radioActive && state.repeatMode == RepeatMode.ONE) {
                                            Text("1", fontSize = oneFont, fontWeight = FontWeight.ExtraBold, color = accentCore)
                                        }
                                    }
                                    if (repeatActive) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = dotPadBottom)
                                                .size(dotSize)
                                                .drawBehind {
                                                    drawCircle(
                                                        brush = Brush.radialGradient(
                                                            0.00f to accentGlow.copy(alpha = 0.48f),
                                                            0.46f to accentGlow.copy(alpha = 0.16f),
                                                            1.00f to Color.Transparent,
                                                            radius = dotGlowDp.toPx()
                                                        ),
                                                        radius = dotGlowDp.toPx()
                                                    )
                                                    drawCircle(color = accentCore, radius = dotCoreDp.toPx())
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        val renderActionPills: @Composable (Boolean, Boolean) -> Unit = { landscape, compact ->
                            val pillH = if (!landscape) 38.dp else if (compact) 30.dp else 34.dp
                            val pillHPad = if (!landscape) 10.dp else if (compact) 7.dp else 10.dp
                            val pillIconSize = if (!landscape) 15.dp else if (compact) 12.dp else 13.dp
                            val pillIconGap = if (!landscape) 6.dp else if (compact) 3.5.dp else 5.dp
                            val pillFontSize = if (!landscape) 12.sp else if (compact) 10.sp else 11.5.sp
                            val pillGap = if (!landscape) 10.dp else if (compact) 4.dp else 6.dp

                            Row(
                                modifier = if (landscape) Modifier else Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(pillGap),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val pMod = if (landscape) Modifier else Modifier.weight(1f)
                                PlayerPillButton(
                                    icon = TidoIcons.Radio,
                                    label = "Radio",
                                    modifier = pMod,
                                    height = pillH,
                                    horizontalPadding = pillHPad,
                                    iconSize = pillIconSize,
                                    iconSpacing = pillIconGap,
                                    fontSize = pillFontSize,
                                    onClick = onStartRadio
                                )
                                PlayerPillButton(
                                    icon = DownloadIcon,
                                    label = "Unduh",
                                    modifier = pMod,
                                    height = pillH,
                                    horizontalPadding = pillHPad,
                                    iconSize = pillIconSize,
                                    iconSpacing = pillIconGap,
                                    fontSize = pillFontSize,
                                    onClick = { onDownload?.invoke() }
                                )
                                if (onOpenPeq != null) {
                                    PlayerPillButton(
                                        icon = PeqIcons.Equalizer,
                                        label = "Equalizer",
                                        modifier = pMod,
                                        height = pillH,
                                        horizontalPadding = pillHPad,
                                        iconSize = pillIconSize,
                                        iconSpacing = pillIconGap,
                                        fontSize = pillFontSize,
                                        onClick = onOpenPeq
                                    )
                                }
                            }
                        }

                        if (isLandscape) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val paneW = maxWidth
                                val paneH = maxHeight
                                val colGap = when {
                                    paneW >= 820.dp -> 28.dp
                                    paneW >= 680.dp -> 20.dp
                                    else -> 12.dp
                                }
                                val coverByH = (paneH - 12.dp) * 0.84f
                                val coverByW = paneW * if (paneW < 640.dp) 0.225f else 0.265f
                                val coverTarget = (if (coverByH < coverByW) coverByH else coverByW)
                                    .coerceIn(124.dp, 300.dp)
                                val artSlotW = (coverTarget / 0.70f).coerceAtMost(paneW * 0.39f)
                                val actualCoverSize = run {
                                    val mw = artSlotW * 0.70f
                                    val mh = paneH * 0.84f
                                    if (mw < mh) mw else mh
                                }
                                val rightColW = (paneW - artSlotW - colGap).coerceAtLeast(240.dp).coerceAtMost(620.dp)
                                val isCompactBottom = rightColW < 468.dp
                                val minInfoH = if (isCompactBottom) 188.dp else 214.dp
                                val infoTargetH = actualCoverSize.coerceAtLeast(minInfoH).coerceAtMost(paneH)

                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VinylCoverStack(
                                        modifier = Modifier.size(width = artSlotW, height = paneH),
                                        accentColor = accent,
                                        coverContent = coverContent
                                    )
                                    Spacer(Modifier.width(colGap))
                                    Column(
                                        modifier = Modifier.size(width = rightColW, height = infoTargetH),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            renderMetaAndPill(true, isCompactBottom)
                                            if (!state.errorMessage.isNullOrBlank()) {
                                                Text(
                                                    state.errorMessage,
                                                    color = Color(0xFFFCA5A5),
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(top = 2.dp)
                                                )
                                            }
                                        }
                                        FpLyricsVizStripSlot(
                                            visible = visible,
                                            stripMode = stripMode,
                                            isPlaying = state.isPlaying,
                                            currentTrackId = track.id,
                                            lyrics = lyrics,
                                            lyricsLoading = lyricsLoading,
                                            posProvider = positionProvider, durProvider = durationProvider,
                                            accentColor = accent,
                                            softColor = accentSoft,
                                            onOpenLyrics = onOpenLyrics,
                                            compact = true,
                                            modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 34.dp, max = 82.dp)
                                        )
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            renderSeekBar(true)
                                            Spacer(Modifier.height(if (isCompactBottom) 2.dp else 4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                renderTransport(true, isCompactBottom)
                                                renderActionPills(true, isCompactBottom)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Spacer(Modifier.weight(0.32f))
                                VinylCoverStack(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.08f),
                                    accentColor = accent,
                                    coverContent = coverContent
                                )
                                Spacer(Modifier.weight(0.28f))
                                renderMetaAndPill(false, false)
                                if (!state.errorMessage.isNullOrBlank()) {
                                    Text(state.errorMessage, color = Color(0xFFFCA5A5), fontSize = 12.sp, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                FpLyricsVizStripSlot(
                                    visible = visible,
                                    stripMode = stripMode,
                                    isPlaying = state.isPlaying,
                                    currentTrackId = track.id,
                                    lyrics = lyrics,
                                    lyricsLoading = lyricsLoading,
                                    posProvider = positionProvider, durProvider = durationProvider,
                                    accentColor = accent,
                                    softColor = accentSoft,
                                    onOpenLyrics = onOpenLyrics,
                                    modifier = Modifier.fillMaxWidth().height(90.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                renderSeekBar(false)
                                Spacer(Modifier.height(10.dp))
                                renderTransport(false, false)
                                Spacer(Modifier.height(10.dp))
                                renderActionPills(false, false)
                            }
                        }
                    } else {
                        FpQueuePage(
                            queue = state.queue,
                            currentIndex = state.currentIndex,
                            isPlayerPlaying = state.isPlaying,
                            autoplayRadio = state.repeatMode == RepeatMode.RADIO,
                            accent = accent,
                            onTogglePlay = onTogglePlay,
                            onToggleAutoplayRadio = onToggleAutoplayRadio,
                            onStartRadio = onStartRadio,
                            onDownload = onDownload,
                            onAddTrackToPlaylist = { tr ->
                                if (onAddTrackToPlaylist != null) onAddTrackToPlaylist(tr)
                                else if (tr.id == state.currentTrack?.id) onAddToPlaylist()
                            },
                            onSelect = onSelectQueueIndex,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Indikator 2 titik bawah tersinkron dengan HorizontalPager (Pemutar / Daftar Putar)
                Row(
                    modifier = Modifier.padding(top = if (isLandscape) 2.dp else 4.dp, bottom = if (isLandscape) 4.dp else 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val onNow = pagerState.currentPage == 0
                    val onQueue = pagerState.currentPage == 1
                    Box(
                        modifier = Modifier
                            .size(width = if (onNow) 18.dp else 6.dp, height = if (onNow) 5.dp else 6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { fpScope.launch { pagerState.animateScrollToPage(0) } }
                            .drawBehind {
                                if (onNow) {
                                    drawRoundRect(
                                        color = accent.copy(alpha = 0.42f),
                                        topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                                        size = androidx.compose.ui.geometry.Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(99.dp.toPx(), 99.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = accent,
                                        size = size,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(99.dp.toPx(), 99.dp.toPx())
                                    )
                                } else {
                                    drawCircle(color = Color.White.copy(alpha = 0.30f))
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .size(width = if (onQueue) 18.dp else 6.dp, height = if (onQueue) 5.dp else 6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { fpScope.launch { pagerState.animateScrollToPage(1) } }
                            .drawBehind {
                                if (onQueue) {
                                    drawRoundRect(
                                        color = accent.copy(alpha = 0.42f),
                                        topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                                        size = androidx.compose.ui.geometry.Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(99.dp.toPx(), 99.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = accent,
                                        size = size,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(99.dp.toPx(), 99.dp.toPx())
                                    )
                                } else {
                                    drawCircle(color = Color.White.copy(alpha = 0.30f))
                                }
                            }
                    )
                }
            }

            }

            AnimatedVisibility(
                visible = showQualityMenu,
                enter = fadeIn(tween(130)),
                exit = fadeOut(tween(110))
            ) {
                FpQualityDropdown(
                    selected = state.selectedQuality,
                    accentColor = accent,
                    accentSoft = accentSoft,
                    solidLite = solidLite,
                    onSelect = { opt ->
                        showQualityMenu = false
                        if (onSelectQuality != null) onSelectQuality(opt) else onOpenQuality()
                    },
                    onDismiss = { showQualityMenu = false }
                )
            }

            AnimatedVisibility(
                visible = showMoreModal,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(120))
            ) {
                FpMoreModal(
                    stripMode = stripMode,
                    motionMode = motionMode,
                    accentColor = accent,
                    accentSoft = accentSoft,
                    solidLite = solidLite,
                    onSelectStrip = { setStripMode(it) },
                    onSelectMotion = { setMotionMode(it) },
                    onDismiss = { showMoreModal = false }
                )
            }
        }
    }
}

@Composable
private fun FpLyricsVizStripSlot(
    visible: Boolean,
    stripMode: String,
    isPlaying: Boolean,
    currentTrackId: String,
    lyrics: LyricsData?,
    lyricsLoading: Boolean,
    posProvider: () -> Long,
    durProvider: () -> Long,
    accentColor: Color,
    softColor: Color,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val posMs = if (stripMode == "viz") 0L else posProvider().coerceIn(0L, durProvider().coerceAtLeast(1L))
    FpLyricsVizStrip(
        visible = visible,
        stripMode = stripMode,
        isPlaying = isPlaying,
        currentTrackId = currentTrackId,
        lyrics = lyrics,
        lyricsLoading = lyricsLoading,
        posMs = posMs,
        accentColor = accentColor,
        softColor = softColor,
        onOpenLyrics = onOpenLyrics,
        modifier = modifier,
        compact = compact
    )
}

@Composable
private fun FpLyricsVizStrip(
    visible: Boolean,
    stripMode: String,
    isPlaying: Boolean,
    currentTrackId: String,
    lyrics: LyricsData?,
    lyricsLoading: Boolean,
    posMs: Long,
    accentColor: Color,
    softColor: Color,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (stripMode == "viz") {
        FpSpectrumVisualizer(
            visible = visible,
            isPlaying = isPlaying,
            accentColor = accentColor,
            softColor = softColor,
            modifier = modifier
        )
        return
    }

    val validLyrics = if (lyrics != null && (lyrics.trackId.isBlank() || lyrics.trackId == currentTrackId)) lyrics else null
    val staleTrack = lyrics != null && lyrics.trackId.isNotBlank() && lyrics.trackId != currentTrackId
    val lines = validLyrics?.lines.orEmpty()
    val plainLines = remember(validLyrics?.plain) {
        validLyrics?.plain.orEmpty().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    }
    val dir = if (validLyrics?.rtl == true) LayoutDirection.Rtl else LayoutDirection.Ltr

    val activeIdx = remember(lines, posMs) {
        var found = -1
        for (i in lines.indices) {
            if (posMs >= lines[i].startMs - 80L) found = i else break
        }
        found
    }

    val needWordWipe = isPlaying && activeIdx >= 0 && lines.getOrNull(activeIdx)?.words?.isNotEmpty() == true
    val smoothMiniPos = rememberSmoothLyricPosMs(posMs, enabled = needWordWipe)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenLyrics),
        contentAlignment = Alignment.CenterStart
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides dir) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = if (compact) 1.dp else 2.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 5.dp)
            ) {
                when {
                    (lyricsLoading && validLyrics == null) || staleTrack -> {
                        Text(
                            "Memuat lirik...",
                            fontSize = if (compact) 12.5.sp else 13.5.sp,
                            color = Color.White.copy(alpha = 0.45f),
                            maxLines = 1
                        )
                    }
                    lines.isNotEmpty() -> {
                        if (activeIdx >= 0) {
                            val cur = lines[activeIdx]
                            if (cur.words.isNotEmpty()) {
                                val miniRender = remember(cur.text, cur.words) { buildLyricLineRenderData(cur) }
                                WipeLyricText(
                                    renderData = miniRender,
                                    wipeActive = true,
                                    posProvider = { smoothMiniPos.value },
                                    isRtl = dir == LayoutDirection.Rtl,
                                    dimColor = Color.White.copy(alpha = 0.44f),
                                    fullColor = Color.White,
                                    fontSize = if (compact) 13.5.sp else 15.sp,
                                    lineHeight = if (compact) 17.sp else 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    cur.text,
                                    fontSize = if (compact) 13.5.sp else 15.sp,
                                    lineHeight = if (compact) 17.sp else TextUnit.Unspecified,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            lines.getOrNull(activeIdx + 1)?.let {
                                Text(
                                    it.text,
                                    fontSize = if (compact) 11.5.sp else 13.5.sp,
                                    lineHeight = if (compact) 15.sp else TextUnit.Unspecified,
                                    color = Color.White.copy(alpha = if (compact) 0.44f else 0.48f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!compact) {
                                lines.getOrNull(activeIdx + 2)?.let {
                                    Text(
                                        it.text,
                                        fontSize = 13.5.sp,
                                        color = Color.White.copy(alpha = 0.30f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Text(
                                "♪  Intro",
                                fontSize = if (compact) 12.5.sp else 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.42f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            lines.take(if (compact) 1 else 2).forEachIndexed { idx, ln ->
                                val a = if (idx == 0) (if (compact) 0.48f else 0.58f) else 0.36f
                                Text(
                                    ln.text,
                                    fontSize = if (compact) 11.5.sp else 13.5.sp,
                                    color = Color.White.copy(alpha = a),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    plainLines.isNotEmpty() -> {
                        plainLines.take(if (compact) 2 else 3).forEachIndexed { idx, txt ->
                            val a = when (idx) { 0 -> 0.85f; 1 -> if (compact) 0.44f else 0.48f; else -> 0.30f }
                            Text(
                                txt,
                                fontSize = if (idx == 0) (if (compact) 13.sp else 14.5.sp) else (if (compact) 11.5.sp else 13.5.sp),
                                fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = Color.White.copy(alpha = a),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    else -> {
                        Text(
                            "Ketuk untuk membuka lirik",
                            fontSize = if (compact) 12.sp else 13.sp,
                            color = Color.White.copy(alpha = 0.38f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FpSpectrumVisualizer(
    visible: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    softColor: Color,
    modifier: Modifier = Modifier
) {
    val bands = 32
    val target = remember { FloatArray(bands) }
    val bars = remember { FloatArray(bands) }
    val peaks = remember { FloatArray(bands) }
    val peakVel = remember { FloatArray(bands) }
    var frameTick by remember { mutableStateOf(0) }

    LaunchedEffect(visible, isPlaying) {
        if (!visible) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            var shouldKeepRunning = isPlaying
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) (1f / 60f) else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos

                if (isPlaying) {
                    SpectrumBridge.readInto(target)
                } else {
                    target.fill(0f)
                }

                val atkAlpha = 1f - kotlin.math.exp(-dt / 0.032f)
                val relAlpha = 1f - kotlin.math.exp(-dt / 0.135f)
                var maxAny = 0f

                for (i in 0 until bands) {
                    val tgt = target[i].coerceIn(0f, 1f)
                    val cur = bars[i]
                    val next = cur + (tgt - cur) * (if (tgt > cur) atkAlpha else relAlpha)
                    bars[i] = if (next < 0.001f) 0f else next

                    if (bars[i] >= peaks[i]) {
                        peaks[i] = bars[i]
                        peakVel[i] = 0f
                    } else {
                        peakVel[i] += dt * 1.15f
                        peaks[i] = (peaks[i] - peakVel[i] * dt).coerceAtLeast(bars[i])
                    }
                    if (bars[i] > maxAny) maxAny = bars[i]
                    if (peaks[i] > maxAny) maxAny = peaks[i]
                }

                if (isPlaying || maxAny > 0.004f) {
                    frameTick += 1
                    shouldKeepRunning = true
                } else {
                    frameTick += 1
                    shouldKeepRunning = false
                }
            }
            if (!shouldKeepRunning) break
        }
    }

    Spacer(
        modifier = modifier.drawBehind {
            val _tick = frameTick // memicu redraw per frame
            if (_tick < 0) return@drawBehind
            val w = size.width
            val h = size.height
            if (w < 10f || h < 16f) return@drawBehind

            val slot = w / bands
            val gap = (slot * 0.42f).coerceIn(3.5.dp.toPx(), 5.2.dp.toPx())
            val bw = ((w - gap * (bands - 1)) / bands).coerceAtLeast(2.dp.toPx())
            val radius = minOf(bw * 0.42f, 3.dp.toPx())
            val reflectH = (h * 0.22f).coerceIn(13.dp.toPx(), 20.dp.toPx())
            val refGap = 2.5.dp.toPx()
            val padTop = 7.dp.toPx()
            val baseY = h - reflectH - refGap
            val usableH = (baseY - padTop).coerceAtLeast(16.dp.toPx())

            val tipColor = androidx.compose.ui.graphics.lerp(softColor, Color(0xFFFFFDF8), 0.62f)
            val capColor = androidx.compose.ui.graphics.lerp(softColor, Color.White, 0.72f)

            val barBrush = Brush.verticalGradient(
                0.00f to tipColor,
                0.38f to softColor,
                0.78f to accentColor,
                1.00f to accentColor.copy(alpha = 0.34f),
                startY = baseY - usableH,
                endY = baseY
            )
            val refBrush = Brush.verticalGradient(
                0.00f to softColor.copy(alpha = 0.26f),
                0.55f to accentColor.copy(alpha = 0.11f),
                1.00f to Color.Transparent,
                startY = baseY + refGap,
                endY = baseY + refGap + reflectH
            )

            // Garis refleksi tipis
            drawRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(0f, baseY + refGap * 0.45f),
                size = androidx.compose.ui.geometry.Size(w, 0.7.dp.toPx())
            )

            val crMain = androidx.compose.ui.geometry.CornerRadius(radius, radius)
            val crRef = androidx.compose.ui.geometry.CornerRadius(radius * 0.8f, radius * 0.8f)
            val crCap = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx(), 1.dp.toPx())
            val capH = 2.dp.toPx()

            for (i in 0 until bands) {
                val x = i * (bw + gap)
                val v = bars[i].coerceIn(0f, 1f)
                val bh = v * usableH
                if (bh > 1f) {
                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, baseY - bh),
                        size = androidx.compose.ui.geometry.Size(bw, bh),
                        cornerRadius = crMain
                    )
                }
                val rh = (v * reflectH).coerceAtMost(reflectH)
                if (rh > 1f) {
                    drawRoundRect(
                        brush = refBrush,
                        topLeft = Offset(x, baseY + refGap),
                        size = androidx.compose.ui.geometry.Size(bw, rh),
                        cornerRadius = crRef
                    )
                }
                val pv = peaks[i].coerceIn(0f, 1f)
                if (pv > 0.03f) {
                    val py = (baseY - pv * usableH - 2.5.dp.toPx()).coerceAtLeast(1f)
                    drawRoundRect(
                        color = capColor.copy(alpha = 0.90f),
                        topLeft = Offset(x, py),
                        size = androidx.compose.ui.geometry.Size(bw, capH),
                        cornerRadius = crCap
                    )
                }
            }
        }
    )
}

@Composable
private fun FpQualityDropdown(
    selected: AudioQualityOption,
    accentColor: Color,
    accentSoft: Color,
    solidLite: Boolean,
    onSelect: (AudioQualityOption) -> Unit,
    onDismiss: () -> Unit
) {
    val dismissInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val itemShape = RoundedCornerShape(10.dp)
    val options = remember {
        listOf(
            AudioQualityOption.HI_RES to "MAX (Hi-Res / Lossless)",
            AudioQualityOption.LOSSLESS to "LOSSLESS (FLAC 16-bit)",
            AudioQualityOption.HIGH to "HIGH (320 kbps AAC)",
            AudioQualityOption.LOW to "LOW (96 kbps AAC)"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(interactionSource = dismissInteraction, indication = null, onClick = onDismiss)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 58.dp, end = 20.dp)
                .width(248.dp)
                .tidoDropShadow(alpha = 0.28f, blurRadius = 16.dp, offsetY = 8.dp, cornerRadius = 16.dp)
                .clip(shape)
                .background(
                    if (solidLite) {
                        Brush.verticalGradient(listOf(Color(0xF50E121C), Color(0xF70C101A)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xCC121724), Color(0xDE0B0F1A)))
                    }
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                .clickable(interactionSource = cardInteraction, indication = null) {}
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (opt, label) ->
                val active = opt == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemShape)
                        .background(if (active) accentColor.copy(alpha = 0.30f) else Color.Transparent)
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) accentSoft else Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                    if (active) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            TidoIcons.Check,
                            contentDescription = "Aktif",
                            tint = accentSoft,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FpMoreModal(
    stripMode: String,
    motionMode: String,
    accentColor: Color,
    accentSoft: Color,
    solidLite: Boolean,
    onSelectStrip: (String) -> Unit,
    onSelectMotion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dismissInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val hasNativeBlur = !solidLite && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    val cardShape = RoundedCornerShape(20.dp)
    val segTrackShape = RoundedCornerShape(13.dp)
    val segBtnShape = RoundedCornerShape(9.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (hasNativeBlur) Color(0x9E05080E) else Color(0xC805080E))
            .clickable(interactionSource = dismissInteraction, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 320.dp)
                .tidoDropShadow(alpha = 0.34f, blurRadius = 22.dp, offsetY = 10.dp, cornerRadius = 20.dp)
                .clip(cardShape)
                .background(Brush.linearGradient(listOf(Color(0xF0161C26), Color(0xF70C1018))))
                .border(1.dp, Color.White.copy(alpha = 0.13f), cardShape)
                .clickable(interactionSource = cardInteraction, indication = null) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Opsi Pemutar",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF8FAFC),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        TidoIcons.Close,
                        contentDescription = "Tutup",
                        tint = Color(0xE6E2E8F0),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    "TAMPILAN AREA TENGAH",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.55.sp,
                    color = Color(0xB8CBD5E1)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segTrackShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), segTrackShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("viz" to "Visualizer", "lyrics" to "Lirik").forEach { (key, label) ->
                        val active = stripMode == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(segBtnShape)
                                .background(if (active) accentColor.copy(alpha = 0.20f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (active) accentColor.copy(alpha = 0.55f) else Color.Transparent,
                                    segBtnShape
                                )
                                .clickable { onSelectStrip(key) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) accentSoft else Color(0xDBE2E8F0),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    "SAMPUL ANIMASI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.55.sp,
                    color = Color(0xB8CBD5E1)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segTrackShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), segTrackShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("TIDAL" to "TIDAL", "APPLE" to "Apple", "OFF" to "OFF").forEach { (key, label) ->
                        val active = motionMode.equals(key, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(segBtnShape)
                                .background(if (active) accentColor.copy(alpha = 0.20f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (active) accentColor.copy(alpha = 0.55f) else Color.Transparent,
                                    segBtnShape
                                )
                                .clickable { onSelectMotion(key) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) accentSoft else Color(0xDBE2E8F0),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FpMoreActionRow(
    title: String,
    subtitle: String,
    accentSoft: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.8.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 11.sp, color = accentSoft.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text("›", fontSize = 18.sp, color = Color.White.copy(alpha = 0.45f))
    }
}

private val ArrowRightIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ArrowRight",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5f, 12f); lineTo(19f, 12f)
            moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f)
        }
    }.build()
}

private val VisualizerBarsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TidoVizBars",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(5f, 10f); lineTo(5f, 15f)
            moveTo(9.5f, 5f); lineTo(9.5f, 19f)
            moveTo(14.5f, 8f); lineTo(14.5f, 16f)
            moveTo(19f, 11f); lineTo(19f, 14f)
        }
    }.build()
}

private val MoreHorizIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TidoMoreHoriz",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(6f, 12f)
            arcTo(1.7f, 1.7f, 0f, true, true, 5.99f, 12f)
            moveTo(12f, 12f)
            arcTo(1.7f, 1.7f, 0f, true, true, 11.99f, 12f)
            moveTo(18f, 12f)
            arcTo(1.7f, 1.7f, 0f, true, true, 17.99f, 12f)
        }
    }.build()
}

private val DownloadIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TidoDownload",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3f); lineTo(12f, 15f)
            moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
            moveTo(5f, 20f); lineTo(19f, 20f)
        }
    }.build()
}

@Composable
private fun PlayerPillButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
    horizontalPadding: Dp = 10.dp,
    iconSize: Dp = 15.dp,
    iconSpacing: Dp = 6.dp,
    fontSize: TextUnit = 12.sp,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(height)
            .tidoDropShadow(alpha = 0.22f, blurRadius = 6.dp, offsetY = 3.dp, spread = (-1).dp)
            .tidoDropShadow(alpha = 0.12f, blurRadius = 2.5.dp, offsetY = 1.5.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.verticalGradient(listOf(Color(0xA31C222E), Color(0xB810151E))))
            .border(
                1.dp,
                Brush.verticalGradient(
                    0.00f to Color(0x40FFFFFF),
                    0.30f to Color(0x20FFFFFF),
                    1.00f to Color(0x14FFFFFF)
                ),
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = Color(0xF0F1F5F9), modifier = Modifier.size(iconSize))
        Spacer(Modifier.width(iconSpacing))
        Text(label, fontSize = fontSize, fontWeight = FontWeight.SemiBold, color = Color(0xF0F1F5F9), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun IsolatedSeekBar(positionProvider: () -> Long, durationProvider: () -> Long, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    val dur = durationProvider().coerceAtLeast(1L)
    val pos = positionProvider().coerceIn(0L, dur)
    val sliderVal = if (dragging) dragPos else (pos.toFloat() / dur.toFloat())
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderVal,
            onValueChange = { dragging = true; dragPos = it },
            onValueChangeFinished = { onSeek((dragPos * dur).toLong()); dragging = false },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x3DFFFFFF)),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDurationMs(if (dragging) (dragPos * dur).toLong() else pos), fontSize = 11.5.sp, color = TidoColors.TextMuted)
            Text(formatDurationMs(dur), fontSize = 11.5.sp, color = TidoColors.TextMuted)
        }
    }
}

@Composable
private fun PlayerQuickChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(icon, label, tint = TidoColors.TextSecondary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.5.sp, color = TidoColors.TextSecondary)
    }
}

private data class LyrSourceOption(val id: String, val label: String)

private val TIDO_LYRIC_SOURCES = listOf(
    LyrSourceOption("amll", "AMLL TTML"),
    LyrSourceOption("apple", "Apple Music"),
    LyrSourceOption("youlyplus", "YouLyPlus"),
    LyrSourceOption("unison", "Unison"),
    LyrSourceOption("betterlyrics", "Better Lyrics"),
    LyrSourceOption("lrcred", "lrc.red"),
    LyrSourceOption("musixmatch", "Musixmatch"),
    LyrSourceOption("netease", "NetEase"),
    LyrSourceOption("kugou", "Kugou"),
    LyrSourceOption("tidal", "TIDAL"),
    LyrSourceOption("lrclib", "LRCLIB")
)

private val TIDO_LYRIC_OFFSET_STEPS = listOf(-1.0, -0.5, -0.1, 0.1, 0.5, 1.0)

private fun lyrSourceLabel(id: String): String {
    val sid = id.trim().lowercase()
    return TIDO_LYRIC_SOURCES.firstOrNull { it.id == sid }?.label
        ?: if (sid.isNotEmpty()) sid.uppercase() else "SUMBER"
}

private fun fmtLyrOffset(v: Double): String {
    val n = (kotlin.math.round(v * 10.0) / 10.0).coerceIn(-15.0, 15.0)
    if (kotlin.math.abs(n) < 0.05) return "0.0s"
    val sign = if (n > 0.0) "+" else ""
    return sign + String.format(java.util.Locale.US, "%.1fs", n)
}

private data class LyricWordSpan(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val startIdx: Int,
    val endIdx: Int
)

private data class LyricLineRenderData(
    val text: String,
    val spans: List<LyricWordSpan>
)

private fun buildLyricLineRenderData(line: LyricLine): LyricLineRenderData {
    if (line.words.isEmpty()) {
        return LyricLineRenderData(line.text.ifBlank { "♪" }, emptyList())
    }
    val lineTxt = line.text.trim()
    val useSpFlag = line.words.size <= 1 || !lineTxt.contains(' ') ||
        line.words.dropLast(1).any { it.spaceAfter }

    val sb = StringBuilder()
    val spans = ArrayList<LyricWordSpan>(line.words.size)
    var searchCursor = 0

    line.words.forEachIndexed { idx, w ->
        val wt = w.text.trim()
        if (wt.isEmpty()) return@forEachIndexed
        val isLast = idx == line.words.lastIndex

        if (!useSpFlag && idx > 0) {
            val found = lineTxt.indexOf(wt, startIndex = searchCursor, ignoreCase = true)
            if (found >= 0) {
                if (found > searchCursor && lineTxt.substring(searchCursor, found).any { it.isWhitespace() }) {
                    sb.append(' ')
                }
                searchCursor = found + wt.length
            }
        } else if (!useSpFlag && idx == 0) {
            val found = lineTxt.indexOf(wt, startIndex = 0, ignoreCase = true)
            if (found >= 0) searchCursor = found + wt.length
        }

        val sIdx = sb.length
        sb.append(wt)
        val eIdx = sb.length
        spans.add(LyricWordSpan(wt, w.startMs, w.endMs.coerceAtLeast(w.startMs + 40L), sIdx, eIdx))
        if (useSpFlag && !isLast && w.spaceAfter) {
            sb.append(' ')
        }
    }

    val built = sb.toString().trim()
    if (built.isEmpty()) {
        return LyricLineRenderData(line.text.ifBlank { "♪" }, emptyList())
    }
    return LyricLineRenderData(built, spans)
}

@Composable
private fun rememberLiveLyricPosMs(
    active: Boolean,
    isPlaying: Boolean,
    posProvider: () -> Long,
    fallbackPosMs: Long
): androidx.compose.runtime.State<Long> {
    val state = remember { mutableLongStateOf(fallbackPosMs) }
    val currentProvider by rememberUpdatedState(posProvider)
    LaunchedEffect(active, isPlaying, fallbackPosMs) {
        if (!active || !isPlaying) {
            state.longValue = fallbackPosMs
        }
    }
    LaunchedEffect(active, isPlaying) {
        if (!active) return@LaunchedEffect
        var anchorRaw = currentProvider()
        var anchorFrameNs = -1L
        var lastEmitNs = 0L
        state.longValue = anchorRaw
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            withFrameNanos { frameNs ->
                val raw = currentProvider()
                if (anchorFrameNs < 0L || raw != anchorRaw) {
                    anchorRaw = raw
                    anchorFrameNs = frameNs
                    lastEmitNs = frameNs
                    state.longValue = raw
                } else if (frameNs - lastEmitNs >= 30_000_000L) {
                    val dtMs = (frameNs - anchorFrameNs) / 1_000_000L
                    if (dtMs in 0L..450L) {
                        lastEmitNs = frameNs
                        state.longValue = anchorRaw + dtMs
                    }
                }
            }
        }
    }
    return state
}

@Composable
private fun rememberSmoothLyricPosMs(rawPosMs: Long, enabled: Boolean = true): androidx.compose.runtime.State<Long> {
    val state = remember { mutableLongStateOf(rawPosMs) }
    val currentRaw by rememberUpdatedState(rawPosMs)
    val anchorRaw = remember { mutableLongStateOf(rawPosMs) }
    val advancing = remember { mutableStateOf(false) }

    LaunchedEffect(rawPosMs) {
        val delta = rawPosMs - anchorRaw.longValue
        anchorRaw.longValue = rawPosMs
        if (delta < -60L || delta > 1500L) {
            advancing.value = false
            state.longValue = rawPosMs
        } else if (delta > 0L) {
            advancing.value = true
            if (rawPosMs > state.longValue || (state.longValue - rawPosMs) > 60L) {
                state.longValue = rawPosMs
            }
        }
    }

    LaunchedEffect(advancing.value, enabled) {
        if (!enabled || !advancing.value) return@LaunchedEffect
        var lastSeenRaw = anchorRaw.longValue
        var lastChangeFrameNs = -1L
        var lastEmitNs = 0L
        while (enabled && advancing.value) {
            withFrameNanos { frameNs ->
                val raw = currentRaw
                if (lastChangeFrameNs < 0L || raw != lastSeenRaw) {
                    lastSeenRaw = raw
                    lastChangeFrameNs = frameNs
                    lastEmitNs = frameNs
                    val diff = raw - state.longValue
                    if (diff < -60L || diff > 1500L || diff >= 0L) {
                        state.longValue = raw
                    }
                } else {
                    val dtMs = (frameNs - lastChangeFrameNs) / 1_000_000L
                    if (dtMs > 700L) {
                        advancing.value = false
                        state.longValue = raw
                    } else if (dtMs >= 0L) {
                        if (frameNs - lastEmitNs >= 30_000_000L) {
                            val next = raw + dtMs
                            if (next > state.longValue) {
                                lastEmitNs = frameNs
                                state.longValue = next
                            }
                        }
                    }
                }
            }
        }
    }

    return state
}

@Composable
private fun WipeLyricText(
    renderData: LyricLineRenderData,
    wipeActive: Boolean,
    posProvider: () -> Long,
    isRtl: Boolean,
    dimColor: Color,
    fullColor: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    modifier: Modifier = Modifier
) {
    var layoutRef by remember(renderData.text) { mutableStateOf<TextLayoutResult?>(null) }

    Box(modifier = modifier) {
        // Lapis 1: dasar redup konstan (tidak pernah berubah/berkedip)
        Text(
            text = renderData.text,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            color = dimColor,
            maxLines = maxLines,
            overflow = overflow,
            onTextLayout = { res ->
                val cur = layoutRef
                if (cur == null || cur.size != res.size || cur.layoutInput.text.text != res.layoutInput.text.text) {
                    layoutRef = res
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        // Lapis 2: teks terang putih yang disapu mulus dengan mask DstOut per baris visual
        if (wipeActive && renderData.spans.isNotEmpty()) {
            Text(
                text = renderData.text,
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = fontWeight,
                color = fullColor,
                maxLines = maxLines,
                overflow = overflow,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        val layout = layoutRef
                        if (layout == null || layout.layoutInput.text.text != renderData.text) {
                            return@drawWithContent
                        }
                        val pos = posProvider()
                        val firstStart = renderData.spans.first().startMs
                        val lastEnd = renderData.spans.last().endMs
                        if (pos <= firstStart) {
                            return@drawWithContent
                        }
                        drawContent()
                        if (pos >= lastEnd) {
                            return@drawWithContent
                        }

                        val textLen = renderData.text.length
                        val lineCount = layout.lineCount
                        val maxFeatherPx = 11.dp.toPx()

                        for (lineIdx in 0 until lineCount) {
                            val lineStartChar = layout.getLineStart(lineIdx)
                            val lineEndChar = layout.getLineEnd(lineIdx, visibleEnd = true)
                            val rectTop = if (lineIdx == 0) 0f else layout.getLineTop(lineIdx)
                            val rectBottom = if (lineIdx == lineCount - 1) size.height else layout.getLineTop(lineIdx + 1)
                            val rectHeight = (rectBottom - rectTop).coerceAtLeast(0f)
                            if (rectHeight <= 0f) continue

                            var hasAny = false
                            var allDone = true
                            var anyStarted = false
                            var foundCut = false
                            var fadeStart = 0f
                            var fadeEnd = 1f

                            for (sp in renderData.spans) {
                                if (sp.endIdx <= lineStartChar || sp.startIdx >= lineEndChar) continue
                                hasAny = true
                                val sChar = maxOf(sp.startIdx, lineStartChar).coerceIn(0, textLen - 1)
                                val eChar = (minOf(sp.endIdx, lineEndChar) - 1).coerceIn(sChar, textLen - 1)

                                val bStart = layout.getBoundingBox(sChar)
                                val bEnd = layout.getBoundingBox(eChar)
                                val tokLeft = minOf(bStart.left, bEnd.left)
                                val tokRight = maxOf(bStart.right, bEnd.right)
                                val tokWidth = (tokRight - tokLeft).coerceAtLeast(1f)

                                if (pos >= sp.endMs) {
                                    anyStarted = true
                                    if (!foundCut) {
                                        if (!isRtl) {
                                            fadeStart = tokRight
                                            fadeEnd = tokRight + 0.5f
                                        } else {
                                            fadeStart = tokLeft - 0.5f
                                            fadeEnd = tokLeft
                                        }
                                    }
                                } else if (pos <= sp.startMs) {
                                    allDone = false
                                    if (!foundCut) {
                                        if (!anyStarted) {
                                            if (!isRtl) {
                                                fadeStart = tokLeft - 0.5f
                                                fadeEnd = tokLeft
                                            } else {
                                                fadeStart = tokRight
                                                fadeEnd = tokRight + 0.5f
                                            }
                                        }
                                        foundCut = true
                                    }
                                } else {
                                    allDone = false
                                    anyStarted = true
                                    val totalChars = (sp.endIdx - sp.startIdx).coerceAtLeast(1).toFloat()
                                    val lStartFrac = (sChar - sp.startIdx).coerceAtLeast(0).toFloat() / totalChars
                                    val lEndFrac = ((eChar + 1) - sp.startIdx).coerceAtLeast(1).toFloat() / totalChars
                                    val spanDur = (sp.endMs - sp.startMs).coerceAtLeast(40L).toFloat()
                                    val rawPct = ((pos - sp.startMs).toFloat() / spanDur).coerceIn(0f, 1f)
                                    val localPct = if (lEndFrac > lStartFrac) {
                                        ((rawPct - lStartFrac) / (lEndFrac - lStartFrac)).coerceIn(0f, 1f)
                                    } else {
                                        rawPct
                                    }
                                    if (localPct <= 0f) {
                                        if (!isRtl) {
                                            fadeStart = tokLeft - 0.5f
                                            fadeEnd = tokLeft
                                        } else {
                                            fadeStart = tokRight
                                            fadeEnd = tokRight + 0.5f
                                        }
                                        foundCut = true
                                    } else if (localPct >= 1f) {
                                        if (!isRtl) {
                                            fadeStart = tokRight
                                            fadeEnd = tokRight + 0.5f
                                        } else {
                                            fadeStart = tokLeft - 0.5f
                                            fadeEnd = tokLeft
                                        }
                                    } else {
                                        val edge = 0.08f
                                        val p1 = (localPct * (1f + edge) - edge).coerceIn(0f, 1f)
                                        val p2 = (localPct * (1f + edge)).coerceIn(0f, 1f)
                                        if (!isRtl) {
                                            fadeStart = tokLeft + p1 * tokWidth
                                            fadeEnd = (tokLeft + p2 * tokWidth).coerceAtLeast(fadeStart + 0.5f)
                                        } else {
                                            val r1 = (1f - p2).coerceIn(0f, 1f)
                                            val r2 = (1f - p1).coerceIn(0f, 1f)
                                            fadeStart = tokLeft + r1 * tokWidth
                                            fadeEnd = (tokLeft + r2 * tokWidth).coerceAtLeast(fadeStart + 0.5f)
                                        }
                                        foundCut = true
                                    }
                                }
                                if (foundCut) break
                            }

                            if (!hasAny || allDone) continue
                            if (!anyStarted) {
                                drawRect(
                                    color = Color.Black,
                                    topLeft = Offset(0f, rectTop),
                                    size = Size(size.width, rectHeight),
                                    blendMode = BlendMode.DstOut
                                )
                            } else {
                                val safeEnd = fadeEnd.coerceAtLeast(fadeStart + 0.5f)
                                val eraseBrush = if (!isRtl) {
                                    Brush.horizontalGradient(
                                        0f to Color.Transparent,
                                        1f to Color.Black,
                                        startX = fadeStart,
                                        endX = safeEnd
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        0f to Color.Black,
                                        1f to Color.Transparent,
                                        startX = fadeStart,
                                        endX = safeEnd
                                    )
                                }
                                drawRect(
                                    brush = eraseBrush,
                                    topLeft = Offset(0f, rectTop),
                                    size = Size(size.width, rectHeight),
                                    blendMode = BlendMode.DstOut
                                )
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun LyricLineRowText(
    line: LyricLine,
    isCur: Boolean,
    isPast: Boolean,
    posProvider: () -> Long,
    isRtl: Boolean,
    dist: Int,
    onClick: () -> Unit
) {
    val renderData = remember(line.text, line.words) { buildLyricLineRenderData(line) }
    val baseDim = Color.White.copy(alpha = 0.38f)
    val pastColor = Color.White.copy(alpha = 0.56f)
    val activeWord = isCur && renderData.spans.isNotEmpty()

    val rowColor = when {
        activeWord -> baseDim
        isCur -> Color.White
        isPast -> pastColor
        else -> baseDim
    }

    WipeLyricText(
        renderData = renderData,
        wipeActive = activeWord,
        posProvider = posProvider,
        isRtl = isRtl,
        dimColor = rowColor,
        fullColor = Color.White,
        fontSize = 21.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

private val LyricsRefreshIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "LyricsRefresh",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(21f, 12f)
            arcToRelative(9f, 9f, 0f, true, true, -9f, -9f)
            curveToRelative(2.52f, 0f, 4.93f, 1f, 6.74f, 2.74f)
            lineTo(21f, 8f)
            moveTo(21f, 3f)
            verticalLineTo(8f)
            horizontalLineTo(16f)
        }
    }.build()
}

@Composable
fun LyricsOverlay(
    visible: Boolean,
    track: TrackItem?,
    ambient: AmbientBackdrop?,
    solidLite: Boolean,
    lyrics: LyricsData?,
    loading: Boolean,
    preferredSource: String = "",
    offsetSec: Double = 0.0,
    positionProvider: () -> Long,
    isPlaying: Boolean = true,
    fallbackPosMs: Long = 0L,
    onSelectSource: (String) -> Unit = {},
    onOffsetChange: (Double) -> Unit = {},
    onReload: () -> Unit,
    onSeek: (Long) -> Unit,
    onClose: () -> Unit
) {
    AnimatedVisibility(visible = visible && track != null, enter = fadeIn(tween(180)), exit = fadeOut(tween(160))) {
        if (track == null) return@AnimatedVisibility
        val lines = lyrics?.lines.orEmpty()
        val listState = rememberLazyListState()
        var showSourcePop by remember { mutableStateOf(false) }
        var userScrollUntilMs by remember { mutableStateOf(0L) }

        LaunchedEffect(visible, track.id) {
            if (!visible) showSourcePop = false
            userScrollUntilMs = 0L
        }
        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                userScrollUntilMs = SystemClock.elapsedRealtime() + 3500L
            }
        }

        val prefClean = preferredSource.trim().lowercase()
        val actualSrc = lyrics?.source?.trim()?.lowercase().orEmpty()
        val mode = lyrics?.mode?.trim()?.lowercase().orEmpty()
        val hasSynced = lines.isNotEmpty()
        val isWordMode = mode == "word" && hasSynced
        val isEmpty = !loading && lines.isEmpty() && lyrics?.plain.isNullOrBlank()
        val isRtl = lyrics?.rtl == true
        val offsetMs = kotlin.math.round(offsetSec * 1000.0).toLong()
        val liveRawPos = rememberLiveLyricPosMs(
            active = visible && hasSynced,
            isPlaying = isPlaying,
            posProvider = positionProvider,
            fallbackPosMs = fallbackPosMs
        )

        val activeIdx by remember(lines, offsetMs) {
            derivedStateOf {
                val adj = (liveRawPos.value + offsetMs).coerceAtLeast(0L)
                var found = -1
                for (i in lines.indices) {
                    if (adj >= lines[i].startMs - 80L) found = i else break
                }
                found
            }
        }
        LaunchedEffect(activeIdx) {
            if (activeIdx in lines.indices && SystemClock.elapsedRealtime() >= userScrollUntilMs) {
                listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
            }
        }

        val accent = remember(ambient) { eqAccentColor(ambient) }
        val accentSoft = remember(ambient) { fpAccentSoftColor(ambient) }

        val badgeBg = when {
            loading -> accent.copy(alpha = 0.20f)
            isWordMode -> accent.copy(alpha = 0.28f)
            hasSynced -> accent.copy(alpha = 0.20f)
            isEmpty -> Color(0x2994A3B8)
            else -> accent.copy(alpha = 0.20f)
        }
        val badgeBorder = when {
            loading -> accent.copy(alpha = 0.42f)
            isWordMode -> accent.copy(alpha = 0.56f)
            hasSynced -> accent.copy(alpha = 0.42f)
            isEmpty -> Color(0x5794A3B8)
            else -> accent.copy(alpha = 0.42f)
        }
        val badgeText = when {
            loading -> accentSoft
            isWordMode -> accentSoft
            hasSynced -> accentSoft
            isEmpty -> Color(0xFFCBD5E1)
            else -> accentSoft
        }
        val badgeLabel = when {
            prefClean.isNotEmpty() -> lyrSourceLabel(prefClean).uppercase()
            actualSrc.isNotEmpty() -> lyrSourceLabel(actualSrc).uppercase()
            !lyrics?.sourceLabel.isNullOrBlank() -> lyrics!!.sourceLabel.uppercase()
            loading -> "MENCARI..."
            else -> "SUMBER"
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AmbientBackdropLayer(ambient = ambient, solidLite = solidLite)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x99080B14),
                                Color(0x7A080B14),
                                Color(0x75080B14),
                                Color(0xA3080B14)
                            )
                        )
                    )
            )
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                // Header 2 baris seperti web_player.html
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(badgeBg)
                                .border(
                                    width = if (prefClean.isNotEmpty()) 1.2.dp else 1.dp,
                                    color = if (prefClean.isNotEmpty()) badgeBorder.copy(alpha = 0.85f) else badgeBorder,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .clickable { showSourcePop = !showSourcePop }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                color = badgeText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.45.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 180.dp)
                            )
                            Icon(
                                TidoIcons.ChevronDown,
                                contentDescription = "Pilih sumber lirik",
                                tint = badgeText.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (kotlin.math.abs(offsetSec) >= 0.05) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accent.copy(alpha = 0.26f))
                                    .border(1.dp, accent.copy(alpha = 0.56f), RoundedCornerShape(999.dp))
                                    .clickable { showSourcePop = !showSourcePop }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = fmtLyrOffset(offsetSec),
                                    color = accentSoft,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (loading) 0.05f else 0.09f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable(enabled = !loading) {
                                    showSourcePop = false
                                    onReload()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                LyricsRefreshIcon,
                                contentDescription = "Muat ulang lirik",
                                tint = Color.White.copy(alpha = if (loading) 0.45f else 1f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.09f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable {
                                    showSourcePop = false
                                    onClose()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                TidoIcons.Close,
                                contentDescription = "Tutup lirik",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(
                            url = track.cover,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (track.album.isNotBlank()) {
                                Text(
                                    text = track.album,
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.52f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val h = size.height
                            if (h <= 4f) return@drawWithContent
                            val topFadePx = 56.dp.toPx().coerceAtMost(h * 0.22f)
                            val botFadePx = 76.dp.toPx().coerceAtMost(h * 0.22f)
                            val ts = (topFadePx / h).coerceIn(0.02f, 0.25f)
                            val bs = (1f - botFadePx / h).coerceIn(0.75f, 0.98f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    (ts * 0.35f) to Color.Black.copy(alpha = 0.25f),
                                    (ts * 0.70f) to Color.Black.copy(alpha = 0.72f),
                                    ts to Color.Black,
                                    bs to Color.Black,
                                    (bs + (1f - bs) * 0.30f) to Color.Black.copy(alpha = 0.72f),
                                    (bs + (1f - bs) * 0.65f) to Color.Black.copy(alpha = 0.25f),
                                    1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    when {
                        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White.copy(alpha = 0.88f),
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Mencari lirik (per kata & cadangan)...",
                                    color = Color.White.copy(alpha = 0.64f),
                                    fontSize = 13.5.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        lines.isNotEmpty() -> {
                            val dir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 42.dp, bottom = 300.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(lines, key = { i, l -> "ly_${i}_${l.startMs}" }) { i, line ->
                                        val isCur = i == activeIdx
                                        val isPast = activeIdx >= 0 && i < activeIdx
                                        val dist = if (activeIdx < 0) 1 else abs(i - activeIdx)
                                        LyricLineRowText(
                                            line = line,
                                            isCur = isCur,
                                            isPast = isPast,
                                            posProvider = { (liveRawPos.value + offsetMs).coerceAtLeast(0L) },
                                            isRtl = isRtl,
                                            dist = dist,
                                            onClick = {
                                                userScrollUntilMs = 0L
                                                onSeek((line.startMs - offsetMs).coerceAtLeast(0L))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        !lyrics?.plain.isNullOrBlank() -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 140.dp)
                            ) {
                                item {
                                    Text(
                                        text = lyrics!!.plain,
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 16.sp,
                                        lineHeight = 27.sp
                                    )
                                }
                            }
                        }
                        else -> Box(
                            Modifier.fillMaxSize().padding(horizontal = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (prefClean.isNotEmpty()) {
                                        "Lirik tidak tersedia di ${lyrSourceLabel(prefClean)}."
                                    } else {
                                        "Lirik tidak tersedia untuk lagu ini."
                                    },
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (prefClean.isNotEmpty()) {
                                        "Ketuk label sumber di kiri atas untuk memilih penyedia lain atau Auto."
                                    } else {
                                        "Ketuk tombol muat ulang di kanan atas untuk mencoba lagi."
                                    },
                                    color = Color.White.copy(alpha = 0.48f),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            }

            if (showSourcePop) {
                val dismissPop = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(interactionSource = dismissPop, indication = null) { showSourcePop = false }
                )
            }
            AnimatedVisibility(
                visible = showSourcePop,
                enter = fadeIn(tween(130)) + scaleIn(
                    tween(130),
                    initialScale = 0.96f,
                    transformOrigin = TransformOrigin(0.15f, 0f)
                ),
                exit = fadeOut(tween(100)) + scaleOut(
                    tween(100),
                    targetScale = 0.96f,
                    transformOrigin = TransformOrigin(0.15f, 0f)
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 18.dp, top = 52.dp, end = 18.dp)
            ) {
                val consumePop = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .widthIn(min = 248.dp, max = 288.dp)
                        .fillMaxWidth(0.84f)
                        .heightIn(max = 520.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xF50B0C10))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accent.copy(alpha = 0.18f),
                                    accent.copy(alpha = 0.05f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(accent.copy(alpha = 0.34f), Color.White.copy(alpha = 0.14f))),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable(interactionSource = consumePop, indication = null) {}
                        .padding(11.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = "SUMBER LIRIK",
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    // Tombol Auto selebar penuh
                    val autoActive = prefClean.isEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (autoActive) accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                1.dp,
                                if (autoActive) accent.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                showSourcePop = false
                                onSelectSource("")
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auto",
                            color = if (autoActive) accentSoft else Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (autoActive && actualSrc.isNotEmpty()) {
                                "Aktif: ${lyrSourceLabel(actualSrc)}"
                            } else {
                                "Terbaik otomatis"
                            },
                            color = if (autoActive) accentSoft.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.70f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Grid 2 kolom 11 penyedia
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        TIDO_LYRIC_SOURCES.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                pair.forEach { src ->
                                    val isActive = prefClean == src.id
                                    val isCurrent = prefClean.isEmpty() && actualSrc == src.id
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                when {
                                                    isActive -> accent.copy(alpha = 0.30f)
                                                    else -> Color.White.copy(alpha = 0.04f)
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                when {
                                                    isActive -> accent.copy(alpha = 0.58f)
                                                    isCurrent -> accent.copy(alpha = 0.50f)
                                                    else -> Color.White.copy(alpha = 0.12f)
                                                },
                                                RoundedCornerShape(9.dp)
                                            )
                                            .clickable {
                                                showSourcePop = false
                                                onSelectSource(src.id)
                                            }
                                            .padding(horizontal = 9.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = src.label,
                                            color = if (isActive) accentSoft else Color.White.copy(alpha = 0.92f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isCurrent) {
                                            Text(
                                                text = " •",
                                                color = accentSoft,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GESER WAKTU",
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        val nonzero = kotlin.math.abs(offsetSec) >= 0.05
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (nonzero) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.05f))
                                .border(
                                    1.dp,
                                    if (nonzero) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { onOffsetChange(0.0) }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = fmtLyrOffset(offsetSec),
                                color = if (nonzero) accentSoft else Color.White.copy(alpha = 0.92f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = if (hasSynced) {
                            "Lirik telat → +  •  Lirik duluan → −"
                        } else {
                            "Tidak aktif untuk lirik teks polos"
                        },
                        color = Color.White.copy(alpha = 0.64f),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        TIDO_LYRIC_OFFSET_STEPS.chunked(3).forEach { rowSteps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowSteps.forEach { st ->
                                    val lbl = (if (st > 0) "+" else "") + String.format(java.util.Locale.US, "%.1f", st)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White.copy(alpha = if (hasSynced) 0.06f else 0.03f))
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = if (hasSynced) 0.14f else 0.07f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable(enabled = hasSynced) { onOffsetChange(offsetSec + st) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = Color.White.copy(alpha = if (hasSynced) 0.94f else 0.42f),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SheetOverlay(visible: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(150)), exit = fadeOut(tween(140))) {
        val consume = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier.fillMaxSize().background(TidoColors.Scrim).clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Brush.verticalGradient(listOf(TidoColors.SheetTop, TidoColors.SheetBottom)))
                    .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .clickable(interactionSource = consume, indication = null) {}
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
fun QueueSheetContent(queue: List<TrackItem>, currentIndex: Int, onSelect: (Int) -> Unit, onClose: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Daftar Putar Aktif (${queue.size})", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.weight(1f))
        IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) { Icon(TidoIcons.Close, "Tutup", tint = TidoColors.TextMuted, modifier = Modifier.size(20.dp)) }
    }
    HorizontalDivider(color = TidoColors.BorderSoft)
    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
        itemsIndexed(queue, key = { i, t -> "q_${i}_${t.id}" }) { idx, tr ->
            TrackRow(tr, idx + 1, idx == currentIndex, false, false, { onSelect(idx) }, {}, {})
        }
    }
}

@Composable
fun QualitySheetContent(selected: AudioQualityOption, onSelect: (AudioQualityOption) -> Unit, onClose: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Kualitas Audio", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.weight(1f))
        IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) { Icon(TidoIcons.Close, "Tutup", tint = TidoColors.TextMuted, modifier = Modifier.size(20.dp)) }
    }
    HorizontalDivider(color = TidoColors.BorderSoft)
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AudioQualityOption.entries.forEach { opt ->
            val active = opt == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) Color(0x2E2563EB) else Color(0x12FFFFFF))
                    .border(1.dp, if (active) TidoColors.AccentDefault else TidoColors.BorderSoft, RoundedCornerShape(14.dp))
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(opt.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(opt.subtitle, fontSize = 12.sp, color = TidoColors.TextMuted)
                }
                if (active) Icon(TidoIcons.Check, null, tint = Color(0xFF60A5FA), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun AccountSheetContent(
    user: UserProfile?,
    solidLite: Boolean,
    onToggleSolidLite: (Boolean) -> Unit,
    ignoringBatteryOpt: Boolean = true,
    onRequestIgnoreBatteryOpt: () -> Unit = {},
    notifGranted: Boolean = true,
    onRequestNotifPermission: () -> Unit = {},
    onOpenDiscordLogin: () -> Unit,
    onLogout: () -> Unit,
    onClose: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Akun & Performa", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.weight(1f))
        IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) { Icon(TidoIcons.Close, "Tutup", tint = TidoColors.TextMuted, modifier = Modifier.size(20.dp)) }
    }
    HorizontalDivider(color = TidoColors.BorderSoft)
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (user != null) {
            Column(
                modifier = Modifier.fillMaxWidth().background(Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                    .border(1.dp, TidoColors.BorderSoft, RoundedCornerShape(14.dp)).padding(14.dp)
            ) {
                Text(user.displayName.ifBlank { user.username }, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("@${user.username} • ${user.role.uppercase()}", fontSize = 12.sp, color = TidoColors.TextMuted)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (user.unlimited) "Kuota harian: Unlimited" else "Kuota hari ini: ${user.remaining ?: 0} / ${user.dailyLimit ?: 0} lagu",
                    fontSize = 12.5.sp,
                    color = TidoColors.TextSecondary
                )
                if (user.expiresAt.isNotBlank() && !user.permanent) {
                    Text("Berlaku sampai: ${user.expiresAt}", fontSize = 11.5.sp, color = TidoColors.TextDim)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0x12FFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Mode Kartu Ultra-Ringan", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Otomatis aktif di perangkat entry-level (Helio G88)", fontSize = 11.5.sp, color = TidoColors.TextMuted)
            }
            Switch(checked = solidLite, onCheckedChange = onToggleSolidLite, colors = SwitchDefaults.colors(checkedTrackColor = TidoColors.AccentDefault))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (ignoringBatteryOpt) Color(0x1422C55E) else Color(0x1CF59E0B))
                .border(
                    1.dp,
                    if (ignoringBatteryOpt) Color(0x4022C55E) else Color(0x55F59E0B),
                    RoundedCornerShape(14.dp)
                )
                .clickable(onClick = onRequestIgnoreBatteryOpt)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Aktif di Background (Baterai)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    if (ignoringBatteryOpt) "Tanpa batasan — musik & unduhan aman di background"
                    else "Dibatasi Android — ketuk untuk mengizinkan",
                    fontSize = 11.5.sp,
                    color = if (ignoringBatteryOpt) Color(0xFF86EFAC) else Color(0xFFFCD34D)
                )
            }
            Text(
                if (ignoringBatteryOpt) "AKTIF" else "IZINKAN",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (ignoringBatteryOpt) Color(0xFF86EFAC) else Color(0xFFFCD34D)
            )
        }
        if (!notifGranted) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x1C38BDF8))
                    .border(1.dp, Color(0x5538BDF8), RoundedCornerShape(14.dp))
                    .clickable(onClick = onRequestNotifPermission)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Izin Notifikasi", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Diperlukan untuk kontrol musik & progres unduhan", fontSize = 11.5.sp, color = Color(0xFFBAE6FD))
                }
                Text("AKTIFKAN", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFBAE6FD))
            }
        }
        Button(
            onClick = onOpenDiscordLogin,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4752C4)),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) { Text("Pengaturan Login Discord RPC", color = Color.White, fontWeight = FontWeight.Bold) }
        Button(
            onClick = onLogout,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x33EF4444)),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
            Icon(TidoIcons.Logout, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Keluar", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CreatePlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(TidoColors.SheetTop)
                .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(18.dp)).padding(20.dp)
        ) {
            Text("Playlist Baru", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                placeholder = { Text("Nama playlist") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = TidoColors.AccentDefault,
                    unfocusedBorderColor = TidoColors.BorderGlass
                )
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Batal", color = TidoColors.TextMuted) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = TidoColors.AccentDefault)
                ) { Text("Buat", color = Color.White) }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    track: TrackItem,
    playlists: List<PlaylistItem>,
    onPick: (PlaylistItem) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(TidoColors.SheetTop)
                .border(1.dp, TidoColors.BorderGlass, RoundedCornerShape(18.dp)).padding(18.dp)
        ) {
            Text("Tambah ke Playlist", fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(track.title, fontSize = 12.sp, color = TidoColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0x242563EB))
                            .clickable(onClick = onCreateNew).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(TidoIcons.Plus, null, tint = Color(0xFF93C5FD), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Buat Playlist Baru", color = Color(0xFF93C5FD), fontWeight = FontWeight.Bold)
                    }
                }
                items(playlists.filter { !it.isLiked }, key = { "pick_${it.id}" }) { pl ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0x12FFFFFF))
                            .clickable { onPick(pl) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(TidoIcons.MusicNote, null, tint = TidoColors.TextMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(pl.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${pl.tracks.size}", color = TidoColors.TextDim, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FpQueuePage(
    queue: List<TrackItem>,
    currentIndex: Int,
    isPlayerPlaying: Boolean,
    autoplayRadio: Boolean,
    accent: Color,
    onTogglePlay: () -> Unit,
    onToggleAutoplayRadio: () -> Unit,
    onStartRadio: () -> Unit,
    onDownload: (() -> Unit)?,
    onAddTrackToPlaylist: (TrackItem) -> Unit,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstAlbum = queue.firstOrNull()?.album?.trim().orEmpty()
    val sameAlbum = queue.isNotEmpty() && firstAlbum.isNotBlank() &&
        queue.all { it.album.trim().equals(firstAlbum, ignoreCase = true) }

    val hdrTitle = when {
        queue.isEmpty() -> "Daftar Putar Kosong"
        sameAlbum -> "Album: $firstAlbum"
        else -> "Daftar Putar"
    }
    val hdrSub = when {
        queue.isEmpty() -> "Putar lagu dari Album, Playlist, atau Pencarian untuk mengisi Daftar Putar"
        sameAlbum && autoplayRadio -> "${queue.size} lagu album • Lagu terakhir memicu Radio otomatis"
        sameAlbum -> "${queue.size} lagu album"
        autoplayRadio -> "Mode Autoplay Radio aktif (${queue.size} lagu)"
        else -> "${queue.size} lagu dalam daftar putar"
    }

    Column(modifier = modifier.padding(top = 8.dp, bottom = 4.dp)) {
        // Header antrean seragam (.tido-q-hdr di [S7])
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    hdrTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF8FAFC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    hdrSub,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 2
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleAutoplayRadio)
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        "Autoplay Radio: ${if (autoplayRadio) "ON" else "OFF"}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF1F5F9),
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .drawBehind {
                            drawRoundRect(
                                color = accent.copy(alpha = 0.20f),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, 2.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(size.width, size.height),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(999.dp.toPx(), 999.dp.toPx())
                            )
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.copy(alpha = 0.32f))
                        .border(1.dp, accent.copy(alpha = 0.62f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onStartRadio)
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FpRadioWaveIcon(
                            color = Color(0xFFF8FAFC),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "Ganti ke Radio",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF8FAFC),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (queue.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Belum ada lagu dalam Daftar Putar.",
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        } else {
            val listState = rememberLazyListState()
            LaunchedEffect(currentIndex) {
                if (currentIndex in queue.indices) {
                    listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                itemsIndexed(queue, key = { i, t -> "fpq_${i}_${t.id}" }) { idx, tr ->
                    val isCurrent = idx == currentIndex
                    val showHairline = !isCurrent && idx != queue.lastIndex && idx != currentIndex - 1
                    val durText = if (tr.durationSec > 0) formatDurationMs(tr.durationSec * 1000L) else ""
                    val subText = listOf(tr.artist, tr.album, durText)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")

                    if (isCurrent) {
                        val cardShape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(cardShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.White.copy(alpha = 0.19f),
                                            0.45f to accent.copy(alpha = 0.13f),
                                            1.0f to Color.White.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.25f), cardShape)
                                .clickable { onSelect(idx) }
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.width(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                QueueEqBars(
                                    playing = isPlayerPlaying,
                                    color = Color.White,
                                    modifier = Modifier.size(width = 16.dp, height = 14.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .drawBehind {
                                        drawRoundRect(
                                            color = Color.Black.copy(alpha = 0.42f),
                                            topLeft = androidx.compose.ui.geometry.Offset(0f, 3.dp.toPx()),
                                            size = size,
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                        )
                                    }
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                            ) {
                                CoverImage(url = tr.cover, modifier = Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tr.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    subText,
                                    fontSize = 12.sp,
                                    color = Color(0xFFF1F5F9).copy(alpha = 0.84f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Tombol Play/Pause utama (34.dp, ring putih 1.5.dp + glow aksen)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .drawBehind {
                                            val r = size.minDimension / 2f
                                            drawCircle(
                                                color = accent.copy(alpha = 0.18f),
                                                radius = r + 5.dp.toPx()
                                            )
                                            drawCircle(
                                                color = accent.copy(alpha = 0.24f),
                                                radius = r + 2.dp.toPx()
                                            )
                                        }
                                        .clip(CircleShape)
                                        .background(Color(0xFF0F1624).copy(alpha = 0.36f))
                                        .background(
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.White.copy(alpha = 0.22f),
                                                    0.55f to accent.copy(alpha = 0.16f),
                                                    1.0f to Color(0xFF0C121E).copy(alpha = 0.36f)
                                                )
                                            )
                                        )
                                        .border(1.5.dp, Color.White.copy(alpha = 0.78f), CircleShape)
                                        .clickable(onClick = onTogglePlay),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isPlayerPlaying) {
                                        FpPauseOutlineIcon(
                                            color = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    } else {
                                        FpPlayIcon(
                                            color = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                FpActiveActionCircle(onClick = onStartRadio) {
                                    FpRadioWaveIcon(color = Color(0xFFF8FAFC).copy(alpha = 0.94f), modifier = Modifier.size(15.dp))
                                }
                                FpActiveActionCircle(onClick = { onDownload?.invoke() }) {
                                    FpDownloadIcon(color = Color(0xFFF8FAFC).copy(alpha = 0.94f), modifier = Modifier.size(15.dp))
                                }
                                FpActiveActionCircle(onClick = { onAddTrackToPlaylist(tr) }) {
                                    FpPlaylistAddIcon(color = Color(0xFFF8FAFC).copy(alpha = 0.94f), modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    } else {
                        // Baris non-aktif polos + hairline bawah (identik [S5])
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(idx) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${idx + 1}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFE2E8F0).copy(alpha = 0.62f),
                                    modifier = Modifier.width(24.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                                )
                                Spacer(Modifier.width(8.dp))
                                CoverImage(
                                    url = tr.cover,
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tr.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFF8FAFC),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        subText,
                                        fontSize = 12.sp,
                                        color = Color(0xFFCBD5E1).copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                val mutedIcon = Color(0xFFE2E8F0).copy(alpha = 0.72f)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FpPlainActionIcon(onClick = { onSelect(idx) }) {
                                        FpPlayIcon(color = mutedIcon, modifier = Modifier.size(14.dp))
                                    }
                                    FpPlainActionIcon(onClick = { onSelect(idx) }) {
                                        FpRadioWaveIcon(color = mutedIcon, modifier = Modifier.size(15.dp))
                                    }
                                    FpPlainActionIcon(onClick = { onDownload?.invoke() }) {
                                        FpDownloadIcon(color = mutedIcon, modifier = Modifier.size(15.dp))
                                    }
                                    FpPlainActionIcon(onClick = { onAddTrackToPlaylist(tr) }) {
                                        FpPlaylistAddIcon(color = mutedIcon, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                            if (showHairline) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.8.dp)
                                        .background(Color.White.copy(alpha = 0.085f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FpActiveActionCircle(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.11f))
            .border(1.dp, Color.White.copy(alpha = 0.19f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun FpPlainActionIcon(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun QueueEqBars(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val qEqFrames = remember {
        listOf(
            listOf(0.32f, 0.94f, 0.46f, 0.62f),
            listOf(0.48f, 0.74f, 0.64f, 0.48f),
            listOf(0.68f, 0.52f, 0.86f, 0.34f),
            listOf(0.58f, 0.40f, 0.78f, 0.44f),
            listOf(0.44f, 0.64f, 0.58f, 0.58f),
            listOf(0.36f, 0.84f, 0.42f, 0.70f)
        )
    }
    var qEqStep by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(playing) {
        if (!playing) {
            qEqStep = 0
            return@LaunchedEffect
        }
        while (true) {
            kotlinx.coroutines.delay(120L)
            qEqStep = (qEqStep + 1) % qEqFrames.size
        }
    }
    val levels = if (playing) qEqFrames[qEqStep] else listOf(0.42f, 0.86f, 0.64f, 0.34f)
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val barW = size.width * 0.16f
        val gap = (size.width - barW * 4f) / 3f
        val rad = barW / 2f
        levels.forEachIndexed { i, frac ->
            val bh = (size.height * frac).coerceAtLeast(barW)
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(i * (barW + gap), size.height - bh),
                size = androidx.compose.ui.geometry.Size(barW, bh),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(rad, rad)
            )
        }
    }
}

@Composable
private fun FpPlayIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(7.5f * s, 5.1f * s)
            cubicTo(7.5f * s, 4.3f * s, 8.38f * s, 3.81f * s, 9.06f * s, 4.24f * s)
            lineTo(19.66f * s, 11.14f * s)
            cubicTo(20.3f * s, 11.55f * s, 20.3f * s, 12.45f * s, 19.66f * s, 12.86f * s)
            lineTo(9.06f * s, 19.76f * s)
            cubicTo(8.38f * s, 20.19f * s, 7.5f * s, 19.7f * s, 7.5f * s, 18.9f * s)
            close()
        }
        drawPath(path = p, color = color)
    }
}

@Composable
private fun FpPauseOutlineIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val st = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.7f * s)
        val r = androidx.compose.ui.geometry.CornerRadius(1.1f * s, 1.1f * s)
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(7.0f * s, 5.2f * s),
            size = androidx.compose.ui.geometry.Size(3.4f * s, 13.6f * s),
            cornerRadius = r,
            style = st
        )
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(13.6f * s, 5.2f * s),
            size = androidx.compose.ui.geometry.Size(3.4f * s, 13.6f * s),
            cornerRadius = r,
            style = st
        )
    }
}

@Composable
private fun FpRadioWaveIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val st = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.8f * s,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = 1.9f * s,
            center = androidx.compose.ui.geometry.Offset(12f * s, 12f * s)
        )
        val innerTop = androidx.compose.ui.geometry.Offset(7f * s, 7f * s)
        val innerSize = androidx.compose.ui.geometry.Size(10f * s, 10f * s)
        drawArc(color, 135f, 90f, false, innerTop, innerSize, style = st)
        drawArc(color, -45f, 90f, false, innerTop, innerSize, style = st)
        val outerTop = androidx.compose.ui.geometry.Offset(3f * s, 3f * s)
        val outerSize = androidx.compose.ui.geometry.Size(18f * s, 18f * s)
        drawArc(color, 135f, 90f, false, outerTop, outerSize, style = st)
        drawArc(color, -45f, 90f, false, outerTop, outerSize, style = st)
    }
}

@Composable
private fun FpDownloadIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val st = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.8f * s,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(12f * s, 4f * s),
            end = androidx.compose.ui.geometry.Offset(12f * s, 15f * s),
            strokeWidth = 1.8f * s,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        val chev = androidx.compose.ui.graphics.Path().apply {
            moveTo(7.5f * s, 10.5f * s)
            lineTo(12f * s, 15f * s)
            lineTo(16.5f * s, 10.5f * s)
        }
        drawPath(chev, color = color, style = st)
        val tray = androidx.compose.ui.graphics.Path().apply {
            moveTo(4.5f * s, 17.5f * s)
            lineTo(4.5f * s, 19f * s)
            lineTo(6f * s, 20.5f * s)
            lineTo(18f * s, 20.5f * s)
            lineTo(19.5f * s, 19f * s)
            lineTo(19.5f * s, 17.5f * s)
        }
        drawPath(tray, color = color, style = st)
    }
}

@Composable
private fun FpPlaylistAddIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        val w = 1.8f * s
        drawLine(color, androidx.compose.ui.geometry.Offset(3f * s, 6f * s), androidx.compose.ui.geometry.Offset(17f * s, 6f * s), w, cap)
        drawLine(color, androidx.compose.ui.geometry.Offset(3f * s, 12f * s), androidx.compose.ui.geometry.Offset(17f * s, 12f * s), w, cap)
        drawLine(color, androidx.compose.ui.geometry.Offset(3f * s, 18f * s), androidx.compose.ui.geometry.Offset(13f * s, 18f * s), w, cap)
        drawLine(color, androidx.compose.ui.geometry.Offset(19f * s, 14f * s), androidx.compose.ui.geometry.Offset(19f * s, 20f * s), w, cap)
        drawLine(color, androidx.compose.ui.geometry.Offset(16f * s, 17f * s), androidx.compose.ui.geometry.Offset(22f * s, 17f * s), w, cap)
    }
}

private val FullLyricsNoteIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "FullLyricsNote",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 6f); lineTo(20f, 6f)
            moveTo(4f, 11f); lineTo(14f, 11f)
            moveTo(4f, 16f); lineTo(12f, 16f)
            moveTo(18f, 14f); lineTo(18f, 19f)
            arcToRelative(2f, 2f, 0f, true, true, -2f, -2f)
            moveTo(18f, 14f); lineTo(21f, 13f)
        }
    }.build()
}

internal fun Modifier.tidoDropShadow(
    color: Color = Color.Black,
    alpha: Float = 0.40f,
    blurRadius: Dp = 14.dp,
    offsetY: Dp = 6.dp,
    offsetX: Dp = 0.dp,
    spread: Dp = 0.dp,
    cornerRadius: Dp = 999.dp
): Modifier = this.drawWithCache {
    val blurPx = blurRadius.toPx()
    val spreadPx = spread.toPx()
    val dx = offsetX.toPx()
    val dy = offsetY.toPx()
    val left = -spreadPx + dx
    val top = -spreadPx + dy
    val right = size.width + spreadPx + dx
    val bottom = size.height + spreadPx + dy
    if (blurPx <= 0.5f || alpha <= 0.001f || right <= left || bottom <= top) {
        onDrawBehind {}
    } else {
        val maxR = minOf(right - left, bottom - top) / 2f
        val r = cornerRadius.toPx().coerceIn(0f, maxR)
        val rect = android.graphics.RectF(left, top, right, bottom)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            this.color = color.copy(alpha = alpha).toArgb()
            maskFilter = android.graphics.BlurMaskFilter(
                blurPx,
                android.graphics.BlurMaskFilter.Blur.NORMAL
            )
        }
        onDrawBehind {
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawRoundRect(rect, r, r, paint)
            }
        }
    }
}
