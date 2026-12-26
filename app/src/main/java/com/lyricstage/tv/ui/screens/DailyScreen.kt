package com.lyricstage.tv.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.model.UserProfile
import com.lyricstage.tv.ui.components.SongListRow
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

@Composable
fun DailyScreen(
    user: UserProfile?,
    dailySongs: List<SongItem>,
    currentSongId: Long?,
    isPlaying: Boolean,
    contentFocusRequester: FocusRequester = FocusRequester.Default,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenLogin: () -> Unit
) {
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "登录网易云账号，解锁每日推荐",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "使用手机网易云 App 扫码即可同步专属日推与黑胶音质",
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(22.dp))
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val isPressed by interactionSource.collectIsPressedAsState()
                val focusState = rememberTvLiquidFocusState(
                    isFocused = isFocused,
                    isPressed = isPressed,
                    focusScale = TvFocusTokens.SCALE_STANDARD,
                    maxShiftDp = 4.dp
                )
                Row(
                    modifier = Modifier
                        .then(if (contentFocusRequester != FocusRequester.Default) Modifier.focusRequester(contentFocusRequester) else Modifier)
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
                            onClick = onOpenLogin
                        )
                        .padding(horizontal = 24.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color(0xFF141416), modifier = Modifier.size(19.dp))
                    Text("立即扫码登录", color = Color(0xFF141416), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, bottom = 148.dp, start = 48.dp, end = 48.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "daily_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "每日推荐",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "为 ${user.nickname} 定制的今日 ${dailySongs.size} 首好歌",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 14.sp
                    )
                }

                if (dailySongs.isNotEmpty()) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isFocused by interactionSource.collectIsFocusedAsState()
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val focusState = rememberTvLiquidFocusState(
                        isFocused = isFocused,
                        isPressed = isPressed,
                        focusScale = TvFocusTokens.SCALE_STANDARD,
                        maxShiftDp = 4.dp
                    )
                    Row(
                        modifier = Modifier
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
                                onClick = { onPlaySong(dailySongs.first(), dailySongs) }
                            )
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF141416), modifier = Modifier.size(18.dp))
                        Text("播放全部", color = Color(0xFF141416), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        itemsIndexed(dailySongs, key = { _, song -> "daily_${song.id}" }) { index, song ->
            SongListRow(
                index = index,
                song = song,
                isCurrent = song.id == currentSongId,
                isPlaying = isPlaying,
                onClick = { onPlaySong(song, dailySongs) },
                modifier = if (index == 0 && contentFocusRequester != FocusRequester.Default) {
                    Modifier.focusRequester(contentFocusRequester)
                } else {
                    Modifier
                }
            )
        }
    }
}
