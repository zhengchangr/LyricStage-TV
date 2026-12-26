package com.lyricstage.tv.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.service.LyricParser
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvLiquidFocusDeform

/**
 * Tier 3 Content Card: pure artwork & typography first — no glass frame around the card,
 * only a whisper-thin play indicator badge on focus/playing.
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
        focusScale = 1.045f,
        maxShiftDp = 5.5.dp
    )

    Column(
        modifier = modifier
            .width(166.dp)
            .tvLiquidFocusDeform(focusState, isFocused = isFocused, sheenAlpha = 0.08f)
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
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0xFF1F2024))
                .then(
                    if (isFocused) {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(15.dp))
                    } else {
                        Modifier
                    }
                )
        ) {
            AsyncImage(
                model = song.coverUrlSized(360),
                contentDescription = song.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle optical highlight wash on focus
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.06f))
                )
            }

            if (isCurrent || isFocused) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp),
                    tier = GlassTier.FLOATING_PILL,
                    cornerRadius = 999.dp,
                    useBackdropBlur = false,
                    isFocused = isFocused
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Text(
            text = song.name,
            color = if (isCurrent) Color(0xFFFF6B81) else Color.White.copy(alpha = if (isFocused) 1.0f else 0.92f),
            fontSize = 14.sp,
            fontWeight = if (isCurrent || isFocused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = song.artists,
            color = Color.White.copy(alpha = 0.50f),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tier 3 Compact Track Row: clean surface wash without glass borders.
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
        focusScale = 1.035f,
        horizontalStretchRatio = 0.026f,
        verticalStretchRatio = 0.024f,
        maxShiftDp = 4.5.dp
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvLiquidFocusDeform(focusState, isFocused = isFocused, sheenAlpha = 0.07f)
            .clip(RoundedCornerShape(13.dp))
            .background(
                when {
                    isFocused -> Color.White.copy(alpha = 0.11f)
                    isCurrent -> Color.White.copy(alpha = 0.08f)
                    else -> Color.White.copy(alpha = 0.03f)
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
                color = if (isCurrent) Color(0xFFFF6B81) else Color.White.copy(alpha = 0.38f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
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
                        .background(Color.Black.copy(alpha = 0.32f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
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
                    color = if (isCurrent) Color(0xFFFF6B81) else Color.White.copy(alpha = 0.94f),
                    fontSize = 14.sp,
                    fontWeight = if (isCurrent || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (song.fee == 1) {
                    Text(
                        text = "VIP",
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = song.artists,
                color = Color.White.copy(alpha = 0.50f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (song.durationMs > 0) {
            Text(
                text = LyricParser.formatTime(song.durationMs),
                color = Color.White.copy(alpha = 0.34f),
                fontSize = 11.5.sp
            )
        }
    }
}
