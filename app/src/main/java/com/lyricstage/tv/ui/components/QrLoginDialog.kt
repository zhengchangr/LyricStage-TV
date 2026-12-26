package com.lyricstage.tv.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

/**
 * Single-layer real-time blurred Liquid Glass modal — internal buttons use clean flat pills
 * so there is never glass stacked on top of glass.
 */
@Composable
fun QrLoginDialog(
    qrBitmap: Bitmap?,
    statusText: String,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val refreshRequester = remember { FocusRequester() }
    val closeRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { refreshRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.54f)),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier.width(440.dp),
            tier = GlassTier.NAVIGATION,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(30.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "网易云音乐扫码登录",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "登录后可同步每日推荐与黑胶 VIP 完整音质",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .size(214.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "网易云登录二维码",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            color = Color(0xFF1A1C22),
                            strokeWidth = 2.6.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = statusText,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ModalFlatPill(
                        text = "刷新二维码",
                        primary = true,
                        onClick = onRefresh,
                        modifier = Modifier
                            .focusRequester(refreshRequester)
                            .focusProperties {
                                up = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                                left = FocusRequester.Cancel
                                right = closeRequester
                            }
                    )
                    ModalFlatPill(
                        text = "关闭",
                        primary = false,
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(closeRequester)
                            .focusProperties {
                                up = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                                left = refreshRequester
                                right = FocusRequester.Cancel
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalFlatPill(
    text: String,
    primary: Boolean,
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
                style = if (primary) TvFocusSurfaceStyle.LIGHT_PRIMARY else TvFocusSurfaceStyle.GLASS,
                sheenAlpha = 0.16f
            )
            .clip(CircleShape)
            .background(
                when {
                    primary -> Color.White.copy(alpha = if (isFocused) 1.0f else 0.90f)
                    isFocused -> Color.White.copy(alpha = 0.26f)
                    else -> Color.White.copy(alpha = 0.11f)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            color = if (primary) Color(0xFF141416) else TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.90f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
