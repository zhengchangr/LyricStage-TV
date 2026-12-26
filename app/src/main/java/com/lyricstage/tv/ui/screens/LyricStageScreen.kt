package com.lyricstage.tv.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lyricstage.tv.model.LyricLine
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.model.StageDisplayMode
import com.lyricstage.tv.service.ArtworkPalette
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.LocalLiquidBackdrop
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LyricStageScreen(
    song: SongItem?,
    lines: List<LyricLine>,
    activeIndex: Int,
    playbackTimeMsFlow: StateFlow<Long>,
    isPlaying: Boolean,
    loadingLyrics: Boolean,
    showTranslation: Boolean,
    stageMode: StageDisplayMode,
    palette: ArtworkPalette,
    contentFocusRequester: FocusRequester = FocusRequester.Default,
    onSelectStageMode: (StageDisplayMode) -> Unit,
    onSeekLine: (LyricLine) -> Unit
) {
    val stageBackdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(stageBackdrop)
        ) {
            CinematicTvBackdrop(palette = palette, isPlaying = isPlaying)
        }

        if (song == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LyricStage 客厅歌词舞台",
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "在首页或搜索中选择任意歌曲，即可体验大屏逐字歌词舞台",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 15.sp
                    )
                }
            }
            return
        }

        // Single-layer Liquid Glass Mode Switcher sampling live stage ambient light via AGSL lens
        CompositionLocalProvider(LocalLiquidBackdrop provides stageBackdrop) {
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 86.dp, end = 42.dp),
                tier = GlassTier.FLOATING_PILL,
                cornerRadius = 999.dp,
                useBackdropBlur = true,
                ambientOverride = palette.primary,
                contentPadding = PaddingValues(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    StageDisplayMode.entries.forEachIndexed { idx, mode ->
                        val selected = mode == stageMode
                        val interactionSource = remember { MutableInteractionSource() }
                        val isFocused by interactionSource.collectIsFocusedAsState()
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val modeFocusState = rememberTvLiquidFocusState(
                            isFocused = isFocused,
                            isPressed = isPressed,
                            focusScale = TvFocusTokens.SCALE_STANDARD,
                            maxShiftDp = 3.5.dp
                        )
                        Row(
                            modifier = Modifier
                                .then(if (idx == 0 && contentFocusRequester != FocusRequester.Default) Modifier.focusRequester(contentFocusRequester) else Modifier)
                                .tvFocusVisual(
                                    state = modeFocusState,
                                    cornerRadius = 999.dp,
                                    style = TvFocusSurfaceStyle.GLASS,
                                    sheenAlpha = 0.16f
                                )
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isFocused -> Color.White.copy(alpha = 0.26f)
                                        selected -> Color.White.copy(alpha = 0.14f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onSelectStageMode(mode) }
                                )
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (mode == StageDisplayMode.LYRICS) Icons.Rounded.Lyrics else Icons.Rounded.Album,
                                contentDescription = null,
                                tint = TvFocusTokens.primaryContentColor(isFocused, isActive = selected, defaultAlpha = 0.65f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = mode.label,
                                color = TvFocusTokens.primaryContentColor(isFocused, isActive = selected, defaultAlpha = 0.68f),
                                fontSize = 13.sp,
                                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        if (stageMode == StageDisplayMode.COVER) {
            CoverPureStage(song = song, isPlaying = isPlaying)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 92.dp, bottom = 136.dp, start = 56.dp, end = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(52.dp)
            ) {
                // Pure clean album artwork (no glass wrapper around artwork)
                Column(
                    modifier = Modifier.width(292.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val coverScale by animateFloatAsState(
                        targetValue = if (isPlaying) 1.0f else 0.94f,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow),
                        label = "stageCoverScale"
                    )

                    AsyncImage(
                        model = song.coverUrlSized(640),
                        contentDescription = song.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(268.dp)
                            .scale(coverScale)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF151926))
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = song.name,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = song.artists,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (song.album.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = song.album,
                            color = Color.White.copy(alpha = 0.44f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    when {
                        loadingLyrics -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White.copy(alpha = 0.82f),
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text("正在加载逐字歌词…", color = Color.White.copy(alpha = 0.68f), fontSize = 16.sp)
                            }
                        }

                        lines.isEmpty() -> {
                            Text(
                                text = "纯音乐或暂无同步歌词，请静心欣赏",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 16.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            )
                        }

                        else -> {
                            TvLyricList(
                                lines = lines,
                                activeIndex = activeIndex,
                                playbackTimeMsFlow = playbackTimeMsFlow,
                                showTranslation = showTranslation,
                                glowColor = palette.glow,
                                onSeekLine = onSeekLine
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverPureStage(
    song: SongItem,
    isPlaying: Boolean
) {
    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow),
        label = "pureCoverScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 86.dp, bottom = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AsyncImage(
            model = song.coverUrlSized(800),
            contentDescription = song.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(316.dp)
                .scale(coverScale)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF151926))
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = song.name,
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (song.album.isNotBlank()) "${song.artists} · ${song.album}" else song.artists,
            color = Color.White.copy(alpha = 0.70f),
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvLyricList(
    lines: List<LyricLine>,
    activeIndex: Int,
    playbackTimeMsFlow: StateFlow<Long>,
    showTranslation: Boolean,
    glowColor: Color,
    onSeekLine: (LyricLine) -> Unit
) {
    val listState = rememberLazyListState()
    val currentTimeMs by playbackTimeMsFlow.collectAsState()

    LaunchedEffect(activeIndex, lines.size) {
        if (activeIndex >= 0 && activeIndex < lines.size) {
            val targetIdx = (activeIndex - 1).coerceAtLeast(0)
            listState.animateScrollToItem(index = targetIdx, scrollOffset = -60)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 72.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        itemsIndexed(lines, key = { _, line -> line.id }) { idx, line ->
            val isActive = idx == activeIndex
            val distance = if (activeIndex < 0) 1 else abs(idx - activeIndex)
            TvLyricRow(
                line = line,
                isActive = isActive,
                distance = distance,
                currentTimeMs = currentTimeMs,
                showTranslation = showTranslation,
                glowColor = glowColor,
                onClick = { onSeekLine(line) }
            )
        }
    }
}

@Composable
private fun TvLyricRow(
    line: LyricLine,
    isActive: Boolean,
    distance: Int,
    currentTimeMs: Long,
    showTranslation: Boolean,
    glowColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_ROW,
        horizontalStretchRatio = 0.020f,
        verticalStretchRatio = 0.022f,
        maxShiftDp = 4.dp
    )

    val targetAlpha = when {
        isActive || isFocused -> 1.0f
        distance == 1 -> 0.48f
        distance == 2 -> 0.28f
        else -> 0.16f
    }
    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 360),
        label = "lyricAlpha"
    )
    val baseActiveScale by animateFloatAsState(
        targetValue = if (isActive && !isFocused) 1.03f else if (isFocused) 1.0f else 0.97f,
        animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow),
        label = "lyricScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .scale(baseActiveScale)
            .alpha(animatedAlpha)
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 14.dp,
                style = TvFocusSurfaceStyle.GLASS,
                sheenAlpha = 0.14f
            )
            .clip(RoundedCornerShape(14.dp))
            .background(if (isFocused) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        val words = line.words
        if (isActive && !words.isNullOrEmpty()) {
            val annotated = buildAnnotatedString {
                for (w in words) {
                    val progress = if (w.durationMs <= 0L) {
                        if (currentTimeMs >= w.startMs) 1f else 0f
                    } else {
                        ((currentTimeMs - w.startMs).toFloat() / w.durationMs.toFloat()).coerceIn(0f, 1f)
                    }
                    val color = when {
                        progress >= 0.95f -> Color.White
                        progress > 0.05f -> Color.White.copy(alpha = 0.52f + 0.48f * progress)
                        else -> Color.White.copy(alpha = 0.36f)
                    }
                    withStyle(
                        SpanStyle(
                            color = color,
                            fontWeight = FontWeight.Bold,
                            shadow = if (progress > 0.2f) {
                                Shadow(color = glowColor.copy(alpha = 0.42f), blurRadius = 16f)
                            } else null
                        )
                    ) {
                        append(w.text)
                    }
                }
            }
            Text(text = annotated, fontSize = 34.sp, lineHeight = 46.sp)
        } else {
            Text(
                text = line.text,
                style = TextStyle(
                    color = Color.White,
                    fontSize = if (isActive) 34.sp else 27.sp,
                    lineHeight = if (isActive) 46.sp else 36.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    shadow = if (isActive) Shadow(color = glowColor.copy(alpha = 0.40f), blurRadius = 14f) else null
                )
            )
        }

        if (showTranslation && !line.translation.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = line.translation,
                color = Color.White.copy(alpha = if (isActive) 0.76f else 0.50f),
                fontSize = if (isActive) 19.sp else 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun CinematicTvBackdrop(
    palette: ArtworkPalette,
    isPlaying: Boolean
) {
    val deepBase by animateColorAsState(palette.deepBase, tween(900), label = "deepBase")
    val primary by animateColorAsState(palette.primary, tween(900), label = "primary")
    val secondary by animateColorAsState(palette.secondary, tween(900), label = "secondary")

    val infiniteTransition = rememberInfiniteTransition(label = "ambientOrbs")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbPhase"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = deepBase)

        val w = size.width
        val h = size.height
        val intensity = if (isPlaying) 1.0f else 0.58f

        val orb1Center = Offset(
            x = w * (0.28f + 0.10f * cos(phase)),
            y = h * (0.30f + 0.08f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.36f * intensity), Color.Transparent),
                center = orb1Center,
                radius = maxOf(w, h) * 0.58f
            ),
            radius = maxOf(w, h) * 0.58f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.74f + 0.11f * sin(phase + 1.2f)),
            y = h * (0.68f + 0.09f * cos(phase + 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.28f * intensity), Color.Transparent),
                center = orb2Center,
                radius = maxOf(w, h) * 0.54f
            ),
            radius = maxOf(w, h) * 0.54f,
            center = orb2Center
        )

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Black.copy(alpha = 0.44f),
                    0.26f to Color.Black.copy(alpha = 0.16f),
                    0.74f to Color.Black.copy(alpha = 0.20f),
                    1.0f to Color.Black.copy(alpha = 0.54f)
                )
            )
        )
    }
}
