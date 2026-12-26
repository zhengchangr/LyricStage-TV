package com.lyricstage.tv.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lyricstage.tv.model.NewSongRegion
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.model.UserProfile
import com.lyricstage.tv.service.ArtworkPalette
import com.lyricstage.tv.service.ArtworkPaletteExtractor
import com.lyricstage.tv.ui.components.SongCard
import com.lyricstage.tv.ui.components.SongListRow
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassButton
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual
import java.util.Calendar

private data class HeroSlide(
    val id: String,
    val eyebrow: String,
    val eyebrowIcon: ImageVector,
    val title: String,
    val subtitle: String,
    val detailLine: String,
    val primarySong: SongItem,
    val queue: List<SongItem>
)

private data class ForYouCard(
    val id: String,
    val tag: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    user: UserProfile?,
    dailySongs: List<SongItem>,
    featuredSongs: List<SongItem>,
    topSongs: List<SongItem>,
    activeRegion: NewSongRegion,
    currentSongId: Long?,
    isPlaying: Boolean,
    loadingHome: Boolean,
    loadingRegion: Boolean,
    contentFocusRequester: FocusRequester = FocusRequester.Default,
    topNavFocusRequester: FocusRequester = FocusRequester.Default,
    onSelectRegion: (NewSongRegion) -> Unit,
    onPlaySong: (SongItem, List<SongItem>, Boolean) -> Unit,
    onOpenDaily: () -> Unit,
    onStartPersonalFm: () -> Unit,
    onOpenLogin: () -> Unit
) {
    if (loadingHome && featuredSongs.isEmpty() && topSongs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Color.White.copy(alpha = 0.80f), strokeWidth = 2.4.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text("正在准备精选推荐…", color = Color.White.copy(alpha = 0.56f), fontSize = 14.5.sp)
            }
        }
        return
    }

    val calendar = remember { Calendar.getInstance() }
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 6 -> "夜深了"
        hour < 12 -> "早上好"
        hour < 18 -> "下午好"
        else -> "晚上好"
    }
    val dayNum = calendar.get(Calendar.DAY_OF_MONTH)
    val dateLabel = "${calendar.get(Calendar.MONTH) + 1}月${dayNum}日"

    val heroSlides = remember(dailySongs, featuredSongs, topSongs, activeRegion) {
        buildHeroSlides(dailySongs, featuredSongs, topSongs, activeRegion)
    }
    val forYouCards = remember(user, dailySongs, featuredSongs, topSongs, dayNum) {
        buildForYouCards(
            user = user,
            dailySongs = dailySongs,
            featuredSongs = featuredSongs,
            topSongs = topSongs,
            dayNum = dayNum,
            onPlaySong = { s, q -> onPlaySong(s, q, false) },
            onStartPersonalFm = onStartPersonalFm,
            onOpenLogin = onOpenLogin
        )
    }
    val trendingSongs = remember(featuredSongs, topSongs) {
        (featuredSongs.ifEmpty { topSongs }).take(12)
    }

    // Explicit TV D-Pad vertical focus chain so the floating top nav & bottom dock
    // never trap focus or skip past songs.
    val heroPlayRequester = remember { FocusRequester() }
    val forYouRequester = remember { FocusRequester() }
    val trendingRequester = remember { FocusRequester() }
    val newReleasesRequester = remember { FocusRequester() }
    val firstAlbumCardRequester = remember { FocusRequester() }

    LaunchedEffect(heroSlides.isNotEmpty()) {
        if (heroSlides.isNotEmpty()) {
            runCatching { heroPlayRequester.requestFocus() }
        }
    }

    val scrollState = rememberScrollState()
    val hasContentRequester = contentFocusRequester != FocusRequester.Default
    val scrollTargetSection by remember(heroSlides.size, forYouCards.size, trendingSongs.size, topSongs.size) {
        derivedStateOf {
            when {
                heroSlides.isNotEmpty() && scrollState.value < 220 -> 0
                forYouCards.isNotEmpty() && scrollState.value < 440 -> 1
                trendingSongs.isNotEmpty() && scrollState.value < 760 -> 2
                topSongs.isNotEmpty() -> 3
                heroSlides.isNotEmpty() -> 0
                forYouCards.isNotEmpty() -> 1
                else -> 2
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = 78.dp, bottom = 148.dp, start = 44.dp, end = 44.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        // 0. Editorial Greeting
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (user != null) "$greeting，${user.nickname}" else greeting,
                color = Color.White.copy(alpha = 0.96f),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )
            Text(
                text = dateLabel,
                color = Color.White.copy(alpha = 0.44f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // 1. Widescreen Editorial Hero Banner (restrained low-saturation ambient tint)
        if (heroSlides.isNotEmpty()) {
            WidescreenHeroBanner(
                slides = heroSlides,
                currentSongId = currentSongId,
                isPlaying = isPlaying,
                playButtonRequester = heroPlayRequester,
                extraPlayFocusRequester = if (hasContentRequester && scrollTargetSection == 0) contentFocusRequester else FocusRequester.Default,
                upFocusRequester = topNavFocusRequester,
                downFocusRequester = forYouRequester,
                onPlaySlide = { slide -> onPlaySong(slide.primarySong, slide.queue, false) },
                onOpenLyrics = { slide -> onPlaySong(slide.primarySong, slide.queue, true) }
            )
        }

        // 2. 为你推荐 (content-first editorial cards, restrained dark tint, no plastic glass shell)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionHeader(title = "为你推荐", subtitle = "根据你的收听偏好实时精选")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                forYouCards.forEachIndexed { idx, card ->
                    ForYouEditorialCard(
                        card = card,
                        modifier = Modifier
                            .weight(1f)
                            .then(if (idx == 0) Modifier.focusRequester(forYouRequester) else Modifier)
                            .then(if (idx == 0 && hasContentRequester && scrollTargetSection == 1) Modifier.focusRequester(contentFocusRequester) else Modifier)
                            .focusProperties {
                                up = heroPlayRequester
                                down = if (trendingSongs.isNotEmpty()) trendingRequester else newReleasesRequester
                            }
                    )
                }
            }
        }

        // 3. 大家都在听
        if (trendingSongs.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader(title = "大家都在听", subtitle = "精选 ${trendingSongs.size} 首热门单曲")
                    SmallActionPill(
                        text = "播放全部",
                        onClick = { onPlaySong(trendingSongs.first(), trendingSongs, false) }
                    )
                }

                val rows = trendingSongs.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEachIndexed { rowIdx, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowItems.forEachIndexed { colIdx, song ->
                                SongListRow(
                                    index = rowIdx * 3 + colIdx,
                                    song = song,
                                    isCurrent = song.id == currentSongId,
                                    isPlaying = isPlaying,
                                    showIndex = false,
                                    onClick = { onPlaySong(song, trendingSongs, false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(if (rowIdx == 0 && colIdx == 0) Modifier.focusRequester(trendingRequester) else Modifier)
                                        .then(if (rowIdx == 0 && colIdx == 0 && hasContentRequester && scrollTargetSection == 2) Modifier.focusRequester(contentFocusRequester) else Modifier)
                                        .focusProperties {
                                            if (rowIdx == 0) up = forYouRequester
                                            if (rowIdx == rows.lastIndex) down = newReleasesRequester
                                        }
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 4. 最新发行
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "最新发行",
                        color = Color.White.copy(alpha = 0.96f),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp
                    )

                    Row(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.06f), CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NewSongRegion.entries.forEachIndexed { idx, region ->
                            RegionSegmentChip(
                                label = region.label,
                                isActive = region == activeRegion,
                                onClick = { onSelectRegion(region) },
                                modifier = if (idx == 0) Modifier.focusRequester(newReleasesRequester) else Modifier
                            )
                        }
                    }
                }

                if (topSongs.isNotEmpty()) {
                    SmallActionPill(
                        text = "播放全部",
                        onClick = { onPlaySong(topSongs.first(), topSongs, false) }
                    )
                }
            }

            if (loadingRegion) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White.copy(alpha = 0.78f), strokeWidth = 2.4.dp)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    val firstRow = topSongs.take(18)
                    val secondRow = topSongs.drop(18)
                    if (firstRow.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)
                        ) {
                            items(firstRow.size, key = { "nr1_${firstRow[it].id}" }) { index ->
                                val song = firstRow[index]
                                SongCard(
                                    song = song,
                                    isCurrent = song.id == currentSongId,
                                    isPlaying = isPlaying,
                                    onClick = { onPlaySong(song, topSongs, false) },
                                    modifier = Modifier
                                        .then(if (index == 0) Modifier.focusRequester(firstAlbumCardRequester) else Modifier)
                                        .then(if (index == 0 && hasContentRequester && scrollTargetSection == 3) Modifier.focusRequester(contentFocusRequester) else Modifier)
                                )
                            }
                        }
                    }
                    if (secondRow.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)
                        ) {
                            items(secondRow, key = { "nr2_${it.id}" }) { song ->
                                SongCard(
                                    song = song,
                                    isCurrent = song.id == currentSongId,
                                    isPlaying = isPlaying,
                                    onClick = { onPlaySong(song, topSongs, false) }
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
private fun WidescreenHeroBanner(
    slides: List<HeroSlide>,
    currentSongId: Long?,
    isPlaying: Boolean,
    playButtonRequester: FocusRequester,
    extraPlayFocusRequester: FocusRequester = FocusRequester.Default,
    upFocusRequester: FocusRequester = FocusRequester.Default,
    downFocusRequester: FocusRequester,
    onPlaySlide: (HeroSlide) -> Unit,
    onOpenLyrics: (HeroSlide) -> Unit
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, slides.lastIndex)
    val slide = slides[safeIdx]
    val isSlidePlaying = currentSongId == slide.primarySong.id && isPlaying

    val context = LocalContext.current
    var heroPalette by remember { mutableStateOf(ArtworkPalette.DefaultCinematic) }
    LaunchedEffect(slide.id) {
        heroPalette = ArtworkPaletteExtractor.extract(context, slide.primarySong.coverUrlSized(320))
    }

    val deepBase by animateColorAsState(heroPalette.deepBase, tween(750), label = "heroDeep")
    val primary by animateColorAsState(heroPalette.primary, tween(750), label = "heroPrimary")
    val secondary by animateColorAsState(heroPalette.secondary, tween(750), label = "heroSecondary")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        // Refined organic ambient backdrop: smooth multi-stop blue/artwork transition blending into #141416
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF141720),
                        deepBase,
                        Color(0xFF13161E)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
            val w = size.width
            val h = size.height

            // Soft artwork ambient halo centered behind the right cover
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to primary.copy(alpha = 0.36f),
                        0.45f to primary.copy(alpha = 0.16f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(w * 0.80f, h * 0.48f),
                    radius = maxOf(w, h) * 0.50f
                ),
                radius = maxOf(w, h) * 0.50f,
                center = Offset(w * 0.80f, h * 0.48f)
            )
            // Subtle cool secondary ambient wash across mid-left
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to secondary.copy(alpha = 0.22f),
                        0.55f to secondary.copy(alpha = 0.08f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(w * 0.30f, h * 0.72f),
                    radius = maxOf(w, h) * 0.48f
                ),
                radius = maxOf(w, h) * 0.48f,
                center = Offset(w * 0.30f, h * 0.72f)
            )
            // Seamless left readability & edge blending into the dark page canvas
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF141416).copy(alpha = 0.62f),
                        0.46f to Color(0xFF141416).copy(alpha = 0.24f),
                        1.0f to Color(0xFF141416).copy(alpha = 0.14f)
                    )
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Lightweight translucent eyebrow pill (no heavy rim)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(slide.eyebrowIcon, contentDescription = null, tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(12.5.dp))
                    Text(slide.eyebrow, color = Color.White.copy(alpha = 0.90f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = slide.title,
                        color = Color.White,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.subtitle,
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.detailLine,
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WhitePrimaryCapsuleButton(
                        icon = if (isSlidePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        text = if (isSlidePlaying) "正在播放" else "立即播放",
                        onClick = { onPlaySlide(slide) },
                        modifier = Modifier
                            .focusRequester(playButtonRequester)
                            .then(if (extraPlayFocusRequester != FocusRequester.Default) Modifier.focusRequester(extraPlayFocusRequester) else Modifier)
                            .focusProperties {
                                if (upFocusRequester != FocusRequester.Default) up = upFocusRequester
                                down = downFocusRequester
                            }
                    )

                    LiquidGlassButton(
                        onClick = { onOpenLyrics(slide) },
                        tier = GlassTier.FLOATING_PILL,
                        useBackdropBlur = false,
                        ambientOverride = primary,
                        focusScale = TvFocusTokens.SCALE_STANDARD,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.5.dp),
                        modifier = Modifier.focusProperties {
                            if (upFocusRequester != FocusRequester.Default) up = upFocusRequester
                            down = downFocusRequester
                        }
                    ) { isFocused ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.88f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "进入歌词舞台",
                                color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.88f),
                                fontSize = 13.5.sp,
                                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (slides.size > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.22f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                slides.indices.forEach { idx ->
                                    Box(
                                        modifier = Modifier
                                            .width(if (idx == safeIdx) 18.dp else 6.dp)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = if (idx == safeIdx) 0.90f else 0.28f))
                                    )
                                }
                            }

                            LiquidGlassButton(
                                onClick = { selectedIdx = (safeIdx - 1 + slides.size) % slides.size },
                                useBackdropBlur = false,
                                ambientOverride = primary,
                                focusScale = TvFocusTokens.SCALE_COMPACT,
                                contentPadding = PaddingValues(6.dp),
                                modifier = Modifier.focusProperties { down = downFocusRequester }
                            ) { isFocused ->
                                Icon(
                                    Icons.Rounded.ChevronLeft,
                                    contentDescription = "上一个推荐",
                                    tint = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.86f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            LiquidGlassButton(
                                onClick = { selectedIdx = (safeIdx + 1) % slides.size },
                                useBackdropBlur = false,
                                ambientOverride = primary,
                                focusScale = TvFocusTokens.SCALE_COMPACT,
                                contentPadding = PaddingValues(6.dp),
                                modifier = Modifier.focusProperties { down = downFocusRequester }
                            ) { isFocused ->
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "下一个推荐",
                                    tint = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.86f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Elevated album artwork with soft ambient light glow & unified artwork focus
            Box(
                modifier = Modifier.size(204.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.38f),
                                Color.Black.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height * 0.54f),
                            radius = size.width * 0.62f
                        ),
                        radius = size.width * 0.62f
                    )
                }
                val coverInteraction = remember { MutableInteractionSource() }
                val coverFocused by coverInteraction.collectIsFocusedAsState()
                val coverPressed by coverInteraction.collectIsPressedAsState()
                val coverFocusState = rememberTvLiquidFocusState(
                    isFocused = coverFocused,
                    isPressed = coverPressed,
                    focusScale = TvFocusTokens.SCALE_CARD,
                    maxShiftDp = 5.dp
                )
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .focusProperties { down = downFocusRequester }
                        .tvFocusVisual(
                            state = coverFocusState,
                            cornerRadius = 18.dp,
                            style = TvFocusSurfaceStyle.ARTWORK,
                            sheenAlpha = 0.14f
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1A1A1E))
                        .clickable(
                            interactionSource = coverInteraction,
                            indication = null,
                            onClick = { onPlaySlide(slide) }
                        )
                ) {
                    AsyncImage(
                        model = slide.primarySong.coverUrlSized(512),
                        contentDescription = slide.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun WhitePrimaryCapsuleButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_STANDARD,
        maxShiftDp = 4.5.dp
    )

    Row(
        modifier = modifier
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = TvFocusSurfaceStyle.LIGHT_PRIMARY
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (isFocused) 1.0f else 0.92f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF121214), modifier = Modifier.size(18.dp))
        Text(text, color = Color(0xFF121214), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Tier 3 Content Card ("为你推荐"):
 * Restrained dark neutral base with whisper-subtle accent bleed — no heavy saturated gradients,
 * no plastic glass shell or thick white border.
 */
@Composable
private fun ForYouEditorialCard(
    card: ForYouCard,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_CARD,
        horizontalStretchRatio = 0.030f,
        verticalStretchRatio = 0.025f,
        maxShiftDp = 5.dp
    )

    Box(
        modifier = modifier
            .height(122.dp)
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 18.dp,
                style = TvFocusSurfaceStyle.DARK_CARD,
                sheenAlpha = 0.15f
            )
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        card.accent.copy(alpha = if (isFocused) 0.28f else 0.14f),
                        Color(0xFF1C1D22)
                    )
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = card.onClick
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF23242A))
            ) {
                AsyncImage(
                    model = card.coverUrl,
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isFocused) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(28.dp),
                        tier = GlassTier.FLOATING_PILL,
                        cornerRadius = 999.dp,
                        useBackdropBlur = false
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = card.tag,
                        color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.86f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (isFocused) 0.20f else 0.10f))
                            .padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                    Text(
                        text = card.badge,
                        color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.56f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = card.title,
                    color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.94f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = card.subtitle,
                    color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.58f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    lineHeight = 16.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RegionSegmentChip(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_STANDARD,
        maxShiftDp = 3.5.dp
    )

    Text(
        text = label,
        color = if (isActive) Color(0xFF141416) else TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.64f),
        fontSize = 12.5.sp,
        fontWeight = if (isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium,
        modifier = modifier
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = if (isActive) TvFocusSurfaceStyle.LIGHT_PRIMARY else TvFocusSurfaceStyle.DARK_CARD,
                sheenAlpha = 0.14f
            )
            .clip(CircleShape)
            .background(
                when {
                    isActive -> Color.White.copy(alpha = if (isFocused) 1.0f else 0.94f)
                    isFocused -> Color.White.copy(alpha = 0.20f)
                    else -> Color.Transparent
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 5.5.dp)
    )
}

@Composable
private fun SmallActionPill(
    text: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_STANDARD,
        maxShiftDp = 3.5.dp
    )

    Row(
        modifier = Modifier
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = TvFocusSurfaceStyle.GLASS,
                sheenAlpha = 0.15f
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (isFocused) 0.22f else 0.08f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 6.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.88f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text,
            color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.88f),
            fontSize = 12.5.sp,
            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.96f),
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = Color.White.copy(alpha = 0.46f),
            fontSize = 12.5.sp
        )
    }
}

private fun buildHeroSlides(
    dailySongs: List<SongItem>,
    featuredSongs: List<SongItem>,
    topSongs: List<SongItem>,
    activeRegion: NewSongRegion
): List<HeroSlide> {
    val slides = mutableListOf<HeroSlide>()
    val used = mutableSetOf<Long>()

    if (dailySongs.isNotEmpty() && used.add(dailySongs.first().id)) {
        val s = dailySongs.first()
        slides.add(
            HeroSlide(
                id = "hero-daily-${s.id}",
                eyebrow = "每日推荐焦点",
                eyebrowIcon = Icons.Rounded.AutoAwesome,
                title = s.name,
                subtitle = s.artists,
                detailLine = if (s.album.isNotBlank()) "收录于专辑《${s.album}》 · 今日共 ${dailySongs.size} 首精选" else "根据你的听歌品味每日更新",
                primarySong = s,
                queue = dailySongs
            )
        )
    } else if (featuredSongs.isNotEmpty() && used.add(featuredSongs.first().id)) {
        val s = featuredSongs.first()
        slides.add(
            HeroSlide(
                id = "hero-featured-${s.id}",
                eyebrow = "今日精选推荐",
                eyebrowIcon = Icons.Rounded.AutoAwesome,
                title = s.name,
                subtitle = s.artists,
                detailLine = if (s.album.isNotBlank()) "收录于《${s.album}》 · 精选推荐队列" else "今日人气推荐单曲",
                primarySong = s,
                queue = featuredSongs
            )
        )
    }

    topSongs.firstOrNull { used.add(it.id) }?.let { s ->
        slides.add(
            HeroSlide(
                id = "hero-new-${s.id}",
                eyebrow = "新歌首发",
                eyebrowIcon = Icons.Rounded.LocalFireDepartment,
                title = s.name,
                subtitle = s.artists,
                detailLine = if (s.album.isNotBlank()) "最新发行《${s.album}》 · 实时同步新歌速递" else "新歌速递 · ${activeRegion.label}最新上线",
                primarySong = s,
                queue = topSongs
            )
        )
    }

    featuredSongs.firstOrNull { used.add(it.id) }?.let { s ->
        slides.add(
            HeroSlide(
                id = "hero-spot-${s.id}",
                eyebrow = "编辑精选",
                eyebrowIcon = Icons.Rounded.Headphones,
                title = s.name,
                subtitle = s.artists,
                detailLine = if (s.album.isNotBlank()) "专辑《${s.album}》 · 编辑精选热播" else "大家都在听的热门单曲",
                primarySong = s,
                queue = featuredSongs
            )
        )
    }

    return slides
}

private fun buildForYouCards(
    user: UserProfile?,
    dailySongs: List<SongItem>,
    featuredSongs: List<SongItem>,
    topSongs: List<SongItem>,
    dayNum: Int,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onStartPersonalFm: () -> Unit,
    onOpenLogin: () -> Unit
): List<ForYouCard> {
    val dailyPool = dailySongs.ifEmpty { featuredSongs }
    val roamPool = featuredSongs + topSongs
    val guessPool = (if (dailySongs.size > 4) dailySongs.drop(2) else featuredSongs.drop(2))
        .ifEmpty { featuredSongs.ifEmpty { topSongs } }

    return listOf(
        ForYouCard(
            id = "fy-daily",
            tag = "每日推荐",
            badge = "${dayNum}日",
            title = "今日专属推荐",
            subtitle = if (user != null && dailySongs.isNotEmpty()) {
                "为你精选 ${dailySongs.size} 首好歌，点击即播"
            } else {
                "点击即播精选歌单，登录可同步专属推荐"
            },
            coverUrl = dailyPool.firstOrNull()?.coverUrlSized(320).orEmpty(),
            accent = Color(0xFFB55464),
            onClick = {
                val first = dailyPool.firstOrNull()
                if (first != null) onPlaySong(first, dailyPool) else onOpenLogin()
            }
        ),
        ForYouCard(
            id = "fy-roam",
            tag = "私人漫游",
            badge = "FM",
            title = "随心私人漫游",
            subtitle = "网易云私人 FM · 播完自动续拉新歌",
            coverUrl = (roamPool.drop(1).firstOrNull() ?: roamPool.firstOrNull())?.coverUrlSized(320).orEmpty(),
            accent = Color(0xFF4F6B94),
            onClick = onStartPersonalFm
        ),
        ForYouCard(
            id = "fy-guess",
            tag = "猜你喜欢",
            badge = "精选",
            title = "符合你的口味",
            subtitle = guessPool.firstOrNull()?.let { "${it.name} · ${it.artists} 等" } ?: "精选契合你偏好的热门单曲",
            coverUrl = (guessPool.firstOrNull() ?: topSongs.drop(1).firstOrNull())?.coverUrlSized(320).orEmpty(),
            accent = Color(0xFF725B85),
            onClick = {
                guessPool.firstOrNull()?.let { onPlaySong(it, guessPool) }
            }
        )
    )
}
