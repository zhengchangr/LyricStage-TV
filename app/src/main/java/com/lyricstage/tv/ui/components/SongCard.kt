package com.lyricstage.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.service.LyricParser
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.drawTvFocusBackdropHalo
import com.lyricstage.tv.ui.theme.drawTvFocusRimAndSheen
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

/**
 * Tier 3 Content Card: pure artwork & typography with Apple TV floating artwork focus frame
 * (dual-contrast outer dark contour + crisp luminous rim + soft floating shadow).
 */
@Composable
fun SongCard(
    song: SongItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_CARD,
        maxShiftDp = 5.5.dp
    )

    Column(
        modifier = modifier
            .width(166.dp)
            .zIndex(if (isFocused) 12f else 0f)
            .graphicsLayer {
                focusState.applyToGraphicsLayer(this)
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .drawBehind {
                    drawTvFocusBackdropHalo(
                        cornerRadius = 15.dp,
                        focusProgress = focusState.focusProgress,
                        pressProgress = focusState.pressProgress,
                        energy = focusState.deformationEnergy,
                        style = TvFocusSurfaceStyle.ARTWORK
                    )
                }
                .drawWithContent {
                    drawContent()
                    drawTvFocusRimAndSheen(
                        cornerRadius = 15.dp,
                        state = focusState,
                        style = TvFocusSurfaceStyle.ARTWORK,
                        sheenAlpha = 0.14f
                    )
                }
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0xFF1F2024))
        ) {
            AsyncImage(
                model = song.coverUrlSized(360),
                contentDescription = song.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            if (isCurrent || isFocused) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp),
                    tier = GlassTier.FLOATING_PILL,
                    cornerRadius = 999.dp,
                    useBackdropBlur = false,
                    isFocused = isFocused
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = song.name,
            color = when {
                isCurrent && isFocused -> Color(0xFFFF8295)
                isCurrent -> Color(0xFFFF6B81)
                else -> TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.88f)
            },
            fontSize = 14.sp,
            fontWeight = if (isCurrent || isFocused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = song.artists,
            color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.50f),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tier 3 Compact Track Row: unified TV D-pad focus rim, floating shadow, and elevated text contrast.
 */
@Composable
fun SongListRow(
    index: Int,
    song: SongItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showIndex: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_ROW,
        horizontalStretchRatio = 0.026f,
        verticalStretchRatio = 0.024f,
        maxShiftDp = 4.5.dp
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 14.dp,
                style = TvFocusSurfaceStyle.DARK_CARD,
                sheenAlpha = 0.14f
            )
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isFocused -> Color.White.copy(alpha = 0.16f)
                    isCurrent -> Color.White.copy(alpha = 0.08f)
                    else -> Color.White.copy(alpha = 0.035f)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showIndex) {
            Text(
                text = "%02d".format(index + 1),
                color = if (isCurrent) Color(0xFFFF6B81) else TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.40f),
                fontSize = 13.sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.width(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1F2024))
        ) {
            AsyncImage(
                model = song.coverUrlSized(140),
                contentDescription = song.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isFocused || isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.34f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isCurrent) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color(0xFFFF6B81),
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = song.name,
                    color = when {
                        isCurrent && isFocused -> Color(0xFFFF8295)
                        isCurrent -> Color(0xFFFF6B81)
                        else -> TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.90f)
                    },
                    fontSize = 14.sp,
                    fontWeight = if (isCurrent || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (song.fee == 1) {
                    Text(
                        text = "VIP",
                        color = Color.White.copy(alpha = if (isFocused) 0.84f else 0.48f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = if (isFocused) 0.16f else 0.08f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = song.artists,
                color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.50f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (song.durationMs > 0) {
            Text(
                text = LyricParser.formatTime(song.durationMs),
                color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.36f),
                fontSize = 11.5.sp
            )
        }
    }
}
