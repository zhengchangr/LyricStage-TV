package com.lyricstage.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricstage.tv.service.ReleaseInfo
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

@Composable
fun UpdateDialog(
    currentVersion: String,
    releaseInfo: ReleaseInfo?,
    isChecking: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    statusText: String?,
    onCheckAgain: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocusRequester = remember { FocusRequester() }
    val actionFocusRequester = remember { FocusRequester() }
    val hasActionButton = (releaseInfo?.hasUpdate == true && !releaseInfo.apkDownloadUrl.isNullOrBlank()) ||
        (!isChecking && !isDownloading)

    LaunchedEffect(isChecking, isDownloading, hasActionButton) {
        runCatching {
            if (hasActionButton) {
                actionFocusRequester.requestFocus()
            } else if (!isDownloading) {
                closeFocusRequester.requestFocus()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.54f))
            .pointerInput(isDownloading) {
                detectTapGestures { if (!isDownloading) onDismiss() }
            },
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .width(500.dp)
                .pointerInput(Unit) { detectTapGestures {} },
            tier = GlassTier.NAVIGATION,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(28.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (releaseInfo?.hasUpdate == true) "发现新版本 ${releaseInfo.tagName}" else "软件更新",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "当前版本 v$currentVersion · GitHub Releases",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 12.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                when {
                    isChecking -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = Color.White.copy(alpha = 0.85f),
                                strokeWidth = 2.4.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("正在从 GitHub 检查最新版本…", color = Color.White.copy(alpha = 0.80f), fontSize = 14.sp)
                        }
                    }

                    releaseInfo != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = if (releaseInfo.hasUpdate) releaseInfo.title else "当前已是最新版本 (${releaseInfo.tagName})",
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = releaseInfo.notes,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = statusText ?: "暂未获取到版本信息，请检查电视网络后重试。",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }

                if (isDownloading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val pct = (downloadProgress * 100).toInt().coerceIn(0, 100)
                    Text(
                        text = "正在下载安装包… $pct%",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(downloadProgress.coerceIn(0.02f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                } else if (!statusText.isNullOrBlank() && releaseInfo != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusText,
                        color = Color(0xFFFFC168),
                        fontSize = 12.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (!isDownloading) {
                        UpdatePillButton(
                            text = "关闭",
                            primary = false,
                            onClick = onDismiss,
                            modifier = Modifier
                                .focusRequester(closeFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    left = FocusRequester.Cancel
                                    right = if (hasActionButton) actionFocusRequester else FocusRequester.Cancel
                                }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    if (releaseInfo?.hasUpdate == true && !releaseInfo.apkDownloadUrl.isNullOrBlank()) {
                        UpdatePillButton(
                            text = if (isDownloading) "下载中…" else "立即下载更新",
                            primary = true,
                            enabled = !isDownloading,
                            onClick = onDownloadAndInstall,
                            modifier = Modifier
                                .focusRequester(actionFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                    left = if (!isDownloading) closeFocusRequester else FocusRequester.Cancel
                                }
                        )
                    } else if (!isChecking && !isDownloading) {
                        UpdatePillButton(
                            text = "重新检查",
                            primary = true,
                            onClick = onCheckAgain,
                            modifier = Modifier
                                .focusRequester(actionFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                    left = closeFocusRequester
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdatePillButton(
    text: String,
    primary: Boolean,
    enabled: Boolean = true,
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

    Box(
        modifier = modifier
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = if (primary && enabled) TvFocusSurfaceStyle.LIGHT_PRIMARY else TvFocusSurfaceStyle.GLASS,
                sheenAlpha = 0.16f
            )
            .clip(CircleShape)
            .background(
                when {
                    !enabled -> Color.White.copy(alpha = 0.16f)
                    primary -> Color.White.copy(alpha = if (isFocused) 1.0f else 0.92f)
                    isFocused -> Color.White.copy(alpha = 0.26f)
                    else -> Color.White.copy(alpha = 0.11f)
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            color = if (primary && enabled) Color(0xFF141416) else TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.90f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
