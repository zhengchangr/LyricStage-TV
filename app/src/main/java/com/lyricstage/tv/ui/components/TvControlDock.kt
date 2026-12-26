package com.lyricstage.tv.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lyricstage.tv.model.PlayMode
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.service.LyricParser
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

/**
 * Tier 2 Control Dock: ultra-clear Liquid Glass that lets scrolling album art
 * and ambient scene colors naturally blur and bleed through, with unified 10ft TV focus feedback.
 */
@Composable
fun TvControlDock(
    song: SongItem?,
    isPlaying: Boolean,
    isLoadingAudio: Boolean,
    isTrial: Boolean,
    playbackTimeMsFlow: StateFlow<Long>,
    durationMs: Long,
    playMode: PlayMode,
    showTranslation: Boolean,
    inStage: Boolean,
    upFocusRequester: FocusRequester = FocusRequester.Default,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCyclePlayMode: () -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val upProps = Modifier.focusProperties {
        if (upFocusRequester != FocusRequester.Default) {
            up = upFocusRequester
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp),
            tier = GlassTier.DOCK,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Isolated progress strip so playback ticks never recompose buttons or parent dock
                DockProgressStrip(
                    playbackTimeMsFlow = playbackTimeMsFlow,
                    durationMs = durationMs
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Song info / Lyric Stage entry with unified TV focus feedback
                    val infoInteraction = remember { MutableInteractionSource() }
                    val infoFocused by infoInteraction.collectIsFocusedAsState()
                    val infoPressed by infoInteraction.collectIsPressedAsState()
                    val infoFocusState = rememberTvLiquidFocusState(
                        isFocused = infoFocused,
                        isPressed = infoPressed,
                        focusScale = TvFocusTokens.SCALE_ROW,
                        horizontalStretchRatio = 0.024f,
                        verticalStretchRatio = 0.022f,
                        maxShiftDp = 3.5.dp
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                            .then(upProps)
                            .tvFocusVisual(
                                state = infoFocusState,
                                cornerRadius = 14.dp,
                                style = TvFocusSurfaceStyle.GLASS,
                                sheenAlpha = 0.14f
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (infoFocused) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable(
                                enabled = song != null,
                                interactionSource = infoInteraction,
                                indication = null,
                                onClick = onToggleStage
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (song != null) {
                            AsyncImage(
                                model = song.coverUrlSized(120),
                                contentDescription = song.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = song.name,
                                        color = TvFocusTokens.primaryContentColor(infoFocused, defaultAlpha = 0.94f),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isTrial) {
                                        Text(
                                            text = "试听版",
                                            color = Color(0xFFFFC168),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFFFFC168).copy(alpha = 0.16f))
                                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = song.artists,
                                    color = TvFocusTokens.secondaryContentColor(infoFocused, defaultAlpha = 0.62f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = "未在播放",
                                color = Color.White.copy(alpha = 0.54f),
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Center: Transport Controls (no nested glass)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val modeIcon = when (playMode) {
                            PlayMode.LIST -> Icons.Rounded.Repeat
                            PlayMode.SINGLE -> Icons.Rounded.RepeatOne
                            PlayMode.SHUFFLE -> Icons.Rounded.Shuffle
                        }
                        DockIconButton(
                            icon = modeIcon,
                            contentDescription = playMode.label,
                            isActive = playMode != PlayMode.LIST,
                            onClick = onCyclePlayMode,
                            modifier = upProps
                        )

                        DockIconButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = "上一首",
                            iconSize = 22,
                            onClick = onPrev,
                            modifier = upProps
                        )

                        PrimaryPlayPauseCircle(
                            isPlaying = isPlaying,
                            isLoading = isLoadingAudio,
                            onClick = onTogglePlay,
                            modifier = upProps
                        )

                        DockIconButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = "下一首",
                            iconSize = 22,
                            onClick = onNext,
                            modifier = upProps
                        )
                    }

                    // Right: Lyrics & Translation toggles
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockIconButton(
                            icon = Icons.Rounded.FormatQuote,
                            contentDescription = if (inStage) "返回曲库" else "展开歌词",
                            isActive = inStage,
                            onClick = onToggleStage,
                            modifier = upProps
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        DockIconButton(
                            icon = Icons.Rounded.Translate,
                            contentDescription = "切换歌词翻译",
                            isActive = showTranslation,
                            onClick = onToggleTranslation,
                            modifier = upProps
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockProgressStrip(
    playbackTimeMsFlow: StateFlow<Long>,
    durationMs: Long
) {
    val currentTimeMs by playbackTimeMsFlow.collectAsState()
    val progress = if (durationMs > 0L) {
        (currentTimeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = LyricParser.formatTime(currentTimeMs),
            color = Color.White.copy(alpha = 0.66f),
            fontSize = 11.sp,
            modifier = Modifier.width(34.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.90f))
            )
        }
        Text(
            text = LyricParser.formatTime(durationMs),
            color = Color.White.copy(alpha = 0.66f),
            fontSize = 11.sp,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun PrimaryPlayPauseCircle(
    isPlaying: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_COMPACT,
        maxShiftDp = 4.dp
    )

    Box(
        modifier = modifier
            .size(44.dp)
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = TvFocusSurfaceStyle.LIGHT_PRIMARY
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isFocused) 1.0f else 0.94f),
                        Color(0xFFEAECEF).copy(alpha = if (isFocused) 0.98f else 0.86f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(44f, 44f)
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color(0xFF141416),
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(19.dp)
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "播放/暂停",
                tint = Color(0xFF141416),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean = false,
    iconSize: Int = 18,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_COMPACT,
        maxShiftDp = 3.5.dp
    )

    // Independent translucent optical glass orb with unified directional liquid focus rim
    Box(
        modifier = modifier
            .size(36.dp)
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = TvFocusSurfaceStyle.GLASS,
                sheenAlpha = 0.18f
            )
            .clip(CircleShape)
            .drawBehind {
                val p = focusState.focusProgress
                val baseAlpha = (if (isActive) 0.14f else 0.06f) + p * 0.18f + focusState.deformationEnergy * 0.06f
                val center = focusState.highlightCenterFraction()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (baseAlpha * 1.25f).coerceAtMost(0.40f)),
                            Color.White.copy(alpha = baseAlpha * 0.50f),
                            Color.White.copy(alpha = baseAlpha * 0.20f)
                        ),
                        center = Offset(size.width * center.x, size.height * center.y),
                        radius = size.width * 0.82f
                    )
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = TvFocusTokens.primaryContentColor(isFocused, isActive = isActive, defaultAlpha = 0.72f),
            modifier = Modifier.size(iconSize.dp)
        )
    }
}
