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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.ui.components.SongListRow
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import com.lyricstage.tv.ui.theme.LocalLiquidBackdrop
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

private val HotKeywords = listOf(
    "周杰伦", "陈奕迅", "林俊杰", "邓紫棋", "毛不易",
    "Taylor Swift", "YOASOBI", "米津玄师", "告五人", "方大同"
)

@Composable
fun SearchScreen(
    query: String,
    results: List<SongItem>,
    loading: Boolean,
    currentSongId: Long?,
    isPlaying: Boolean,
    contentFocusRequester: FocusRequester = FocusRequester.Default,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit
) {
    val searchBackdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(searchBackdrop),
            contentPadding = PaddingValues(top = 166.dp, bottom = 148.dp, start = 48.dp, end = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hot_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "客厅热搜直达",
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        items(HotKeywords, key = { it }) { word ->
                            val active = query == word
                            val interaction = remember { MutableInteractionSource() }
                            val focused by interaction.collectIsFocusedAsState()
                            val pressed by interaction.collectIsPressedAsState()
                            val chipFocusState = rememberTvLiquidFocusState(
                                isFocused = focused,
                                isPressed = pressed,
                                focusScale = TvFocusTokens.SCALE_STANDARD,
                                maxShiftDp = 3.5.dp
                            )
                            Text(
                                text = word,
                                color = if (active) Color(0xFF141416) else TvFocusTokens.primaryContentColor(focused, defaultAlpha = 0.80f),
                                fontSize = 13.5.sp,
                                fontWeight = if (active || focused) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier
                                    .tvFocusVisual(
                                        state = chipFocusState,
                                        cornerRadius = 999.dp,
                                        style = if (active) TvFocusSurfaceStyle.LIGHT_PRIMARY else TvFocusSurfaceStyle.DARK_CARD,
                                        sheenAlpha = 0.14f
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> Color.White.copy(alpha = if (focused) 1.0f else 0.94f)
                                            focused -> Color.White.copy(alpha = 0.22f)
                                            else -> Color.White.copy(alpha = 0.07f)
                                        }
                                    )
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = { onSearch(word) }
                                    )
                                    .padding(horizontal = 15.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (loading) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White.copy(alpha = 0.80f), strokeWidth = 2.6.dp)
                    }
                }
            } else if (results.isEmpty() && query.isNotBlank()) {
                item(key = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "没有找到与“$query”相关的歌曲",
                            color = Color.White.copy(alpha = 0.54f),
                            fontSize = 15.sp
                        )
                    }
                }
            } else {
                itemsIndexed(results, key = { _, s -> "search_${s.id}" }) { index, song ->
                    SongListRow(
                        index = index,
                        song = song,
                        isCurrent = song.id == currentSongId,
                        isPlaying = isPlaying,
                        onClick = { onPlaySong(song, results) }
                    )
                }
            }
        }

        // Floating Liquid Glass Search Panel sampling the live search list beneath it
        CompositionLocalProvider(LocalLiquidBackdrop provides searchBackdrop) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 88.dp, start = 48.dp, end = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                var inputFocused by remember { mutableStateOf(false) }
                val inputFocusState = rememberTvLiquidFocusState(
                    isFocused = inputFocused,
                    focusScale = 1.02f,
                    maxShiftDp = 3.dp
                )
                LiquidGlassSurface(
                    modifier = Modifier.weight(1f),
                    tier = GlassTier.NAVIGATION,
                    cornerRadius = 999.dp,
                    isFocused = inputFocused,
                    focusState = inputFocusState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TvFocusTokens.primaryContentColor(inputFocused, defaultAlpha = 0.70f),
                            modifier = Modifier.size(20.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "输入歌名、歌手或专辑（按确定键调出电视键盘）",
                                    color = Color.White.copy(alpha = if (inputFocused) 0.66f else 0.48f),
                                    fontSize = 15.sp
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                cursorBrush = SolidColor(Color.White),
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (contentFocusRequester != FocusRequester.Default) Modifier.focusRequester(contentFocusRequester) else Modifier)
                                    .onFocusChanged { inputFocused = it.isFocused }
                            )
                        }
                    }
                }

                val btnInteraction = remember { MutableInteractionSource() }
                val btnFocused by btnInteraction.collectIsFocusedAsState()
                val btnPressed by btnInteraction.collectIsPressedAsState()
                val btnFocusState = rememberTvLiquidFocusState(
                    isFocused = btnFocused,
                    isPressed = btnPressed,
                    focusScale = TvFocusTokens.SCALE_STANDARD,
                    maxShiftDp = 4.dp
                )
                Box(
                    modifier = Modifier
                        .tvFocusVisual(
                            state = btnFocusState,
                            cornerRadius = 999.dp,
                            style = TvFocusSurfaceStyle.LIGHT_PRIMARY
                        )
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (btnFocused) 1.0f else 0.92f))
                        .clickable(
                            interactionSource = btnInteraction,
                            indication = null,
                            onClick = { onSearch(query) }
                        )
                        .padding(horizontal = 24.dp, vertical = 13.dp)
                ) {
                    Text("搜索", color = Color(0xFF141416), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
