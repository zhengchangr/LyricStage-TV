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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

/**
 * 1:1 Adaptation of macOS LyricStageNative GlobalSearchOverlay:
 * Centered Spotlight-style Liquid Glass search panel with AGSL backdrop refraction,
 * recent searches, 2-column "猜你想搜" catalog cards, live typing suggestions, and footer hints.
 */
@Composable
fun GlobalSearchOverlay(
    query: String,
    recentSearches: List<String>,
    guessSongs: List<SongItem>,
    liveSuggestions: List<SongItem>,
    loadingSuggestions: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onPlaySong: (SongItem) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val trimmed = query.trim()
    val isTyping = trimmed.isNotEmpty()
    val inputFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { inputFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        // Centered 640dp Spotlight Liquid Glass Panel (real AGSL refraction over live scene)
        LiquidGlassSurface(
            modifier = Modifier
                .widthIn(max = 650.dp)
                .fillMaxWidth(0.76f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            tier = GlassTier.NAVIGATION,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(0.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Part 1: Spotlight Search Input Bar
                var inputFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (inputFocused) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TvFocusTokens.primaryContentColor(inputFocused, defaultAlpha = 0.65f),
                        modifier = Modifier.size(21.dp)
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "搜单曲、歌手、专辑……",
                                color = Color.White.copy(alpha = if (inputFocused) 0.62f else 0.42f),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            cursorBrush = SolidColor(Color.White),
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(inputFocusRequester)
                                .onFocusChanged { inputFocused = it.isFocused }
                        )
                    }

                    if (loadingSuggestions && isTyping) {
                        CircularProgressIndicator(
                            color = Color.White.copy(alpha = 0.75f),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (query.isNotEmpty()) {
                        SpotlightMiniCircleButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "清空",
                            onClick = { onQueryChange("") }
                        )
                    }

                    SpotlightMiniCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "关闭搜索",
                        onClick = onDismiss
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.75.dp)

                // Part 2: Scrollable Discover (Recent + Guess) OR Live Suggestions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (isTyping) {
                        if (liveSuggestions.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (loadingSuggestions) "正在搜索建议…" else "按回车搜索 “$trimmed”",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 13.5.sp
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                liveSuggestions.forEach { song ->
                                    SpotlightSuggestionRow(
                                        song = song,
                                        onClick = { onPlaySong(song) }
                                    )
                                }
                            }
                        }
                    } else {
                        // Recent Searches
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.58f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "最近搜索",
                                        color = Color.White.copy(alpha = 0.64f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (recentSearches.isNotEmpty()) {
                                    val clearInteraction = remember { MutableInteractionSource() }
                                    val clearFocused by clearInteraction.collectIsFocusedAsState()
                                    val clearPressed by clearInteraction.collectIsPressedAsState()
                                    val clearFocusState = rememberTvLiquidFocusState(
                                        isFocused = clearFocused,
                                        isPressed = clearPressed,
                                        focusScale = TvFocusTokens.SCALE_STANDARD,
                                        maxShiftDp = 3.dp
                                    )
                                    Text(
                                        text = "清空全部",
                                        color = TvFocusTokens.primaryContentColor(clearFocused, defaultAlpha = 0.56f),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (clearFocused) FontWeight.SemiBold else FontWeight.Medium,
                                        modifier = Modifier
                                            .tvFocusVisual(
                                                state = clearFocusState,
                                                cornerRadius = 999.dp,
                                                style = TvFocusSurfaceStyle.GLASS,
                                                sheenAlpha = 0.14f
                                            )
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f * clearFocusState.focusProgress))
                                            .clickable(
                                                interactionSource = clearInteraction,
                                                indication = null,
                                                onClick = onClearHistory
                                            )
                                            .padding(horizontal = 9.dp, vertical = 3.5.dp)
                                    )
                                }
                            }

                            if (recentSearches.isEmpty()) {
                                Text(
                                    text = "暂无搜索记录，输入关键词按回车即可开始搜索",
                                    color = Color.White.copy(alpha = 0.40f),
                                    fontSize = 12.sp
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(recentSearches, key = { it }) { keyword ->
                                        SpotlightRecentChip(
                                            text = keyword,
                                            onClick = { onSubmitSearch(keyword) }
                                        )
                                    }
                                }
                            }
                        }

                        // Guess You Want to Search (2-column real catalog cards)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.58f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "猜你想搜",
                                        color = Color.White.copy(alpha = 0.64f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "基于当前推荐曲库",
                                    color = Color.White.copy(alpha = 0.40f),
                                    fontSize = 11.sp
                                )
                            }

                            val rows = guessSongs.take(6).chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { song ->
                                            SpotlightGuessCard(
                                                song = song,
                                                onClick = { onPlaySong(song) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.75.dp)

                // Part 3: Keyboard / Remote Hint Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SpotlightHintBadge("↑ ↓", "选择建议")
                    SpotlightHintBadge("OK / ↩", "确认搜索")
                    SpotlightHintBadge("Esc / 返回", "关闭")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "匹配单曲、歌手与专辑",
                        color = Color.White.copy(alpha = 0.36f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightMiniCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_COMPACT,
        maxShiftDp = 3.dp
    )

    Box(
        modifier = Modifier
            .size(30.dp)
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = TvFocusSurfaceStyle.GLASS,
                sheenAlpha = 0.16f
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f + focusState.focusProgress * 0.16f))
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
            tint = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.72f),
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun SpotlightRecentChip(text: String, onClick: () -> Unit) {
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
        text = text,
        color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.86f),
        fontSize = 12.5.sp,
        fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = TvFocusSurfaceStyle.DARK_CARD,
                sheenAlpha = 0.14f
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.09f + focusState.focusProgress * 0.15f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 6.dp)
    )
}

@Composable
private fun SpotlightGuessCard(
    song: SongItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_ROW,
        maxShiftDp = 4.dp
    )

    Row(
        modifier = modifier
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 13.dp,
                style = TvFocusSurfaceStyle.DARK_CARD,
                sheenAlpha = 0.14f
            )
            .clip(RoundedCornerShape(13.dp))
            .background(Color.White.copy(alpha = 0.06f + focusState.focusProgress * 0.12f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AsyncImage(
            model = song.coverUrlSized(100),
            contentDescription = song.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color.White.copy(alpha = 0.08f))
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = song.name,
                color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.94f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artists,
                color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.56f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = "单曲",
            color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.58f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isFocused) 0.16f else 0.08f))
                .padding(horizontal = 7.dp, vertical = 2.5.dp)
        )
    }
}

@Composable
private fun SpotlightSuggestionRow(
    song: SongItem,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_ROW,
        maxShiftDp = 3.5.dp
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 12.dp,
                style = TvFocusSurfaceStyle.DARK_CARD,
                sheenAlpha = 0.14f
            )
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.14f * focusState.focusProgress))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = song.coverUrlSized(100),
            contentDescription = song.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color.White.copy(alpha = 0.08f))
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = song.name,
                color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.94f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (song.album.isNotBlank()) "${song.artists} · ${song.album}" else song.artists,
                color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.56f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = "单曲",
            color = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.56f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isFocused) 0.16f else 0.08f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SpotlightHintBadge(keys: String, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = keys,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = 0.09f))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.42f),
            fontSize = 11.sp
        )
    }
}
