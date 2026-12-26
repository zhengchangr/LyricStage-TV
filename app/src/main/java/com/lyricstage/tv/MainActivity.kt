package com.lyricstage.tv

import android.os.Bundle
import android.view.KeyEvent
import android.view.SoundEffectConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.lyricstage.tv.model.StageDisplayMode
import com.lyricstage.tv.model.TvNavTab
import com.lyricstage.tv.state.TvAppViewModel
import com.lyricstage.tv.ui.components.GlobalSearchOverlay
import com.lyricstage.tv.ui.components.QrLoginDialog
import com.lyricstage.tv.ui.components.TvControlDock
import com.lyricstage.tv.ui.components.TvTopNavBar
import com.lyricstage.tv.ui.components.UpdateDialog
import com.lyricstage.tv.ui.screens.DailyScreen
import com.lyricstage.tv.ui.screens.HomeScreen
import com.lyricstage.tv.ui.screens.LyricStageScreen
import com.lyricstage.tv.ui.screens.SearchScreen
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.LocalAmbientGlassColor
import com.lyricstage.tv.ui.theme.LocalLiquidBackdrop
import com.lyricstage.tv.ui.theme.TvFocusDirectionBus
import com.lyricstage.tv.ui.theme.TvMoveDirection

class MainActivity : ComponentActivity() {
    private val viewModel: TvAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.isSoundEffectsEnabled = true

        setContent {
            LyricStageTvRoot(viewModel = viewModel)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Non-blocking capture of real D-Pad direction + native Android TV / Xiaomi TV system navigation sounds
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    TvFocusDirectionBus.record(TvMoveDirection.LEFT)
                    window.decorView.playSoundEffect(SoundEffectConstants.NAVIGATION_LEFT)
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    TvFocusDirectionBus.record(TvMoveDirection.RIGHT)
                    window.decorView.playSoundEffect(SoundEffectConstants.NAVIGATION_RIGHT)
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    TvFocusDirectionBus.record(TvMoveDirection.UP)
                    window.decorView.playSoundEffect(SoundEffectConstants.NAVIGATION_UP)
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    TvFocusDirectionBus.record(TvMoveDirection.DOWN)
                    window.decorView.playSoundEffect(SoundEffectConstants.NAVIGATION_DOWN)
                }
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (event.repeatCount == 0) {
                        window.decorView.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
            }
        }
        if (event.action == KeyEvent.ACTION_UP) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_MEDIA_PLAY,
                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    viewModel.togglePlay()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    viewModel.nextTrack()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    viewModel.prevTrack()
                    return true
                }
                KeyEvent.KEYCODE_MENU -> {
                    if (viewModel.uiState.value.activeTab == TvNavTab.STAGE) {
                        viewModel.toggleStageMode()
                    } else {
                        viewModel.selectTab(TvNavTab.STAGE)
                    }
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    val state = viewModel.uiState.value
                    when {
                        state.updateDialogOpen -> {
                            viewModel.closeUpdateDialog()
                            return true
                        }
                        state.loginDialogOpen -> {
                            viewModel.closeLoginDialog()
                            return true
                        }
                        state.searchOverlayOpen -> {
                            viewModel.closeSearchOverlay()
                            return true
                        }
                        state.activeTab != TvNavTab.HOME -> {
                            viewModel.selectTab(TvNavTab.HOME)
                            return true
                        }
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun LyricStageTvRoot(viewModel: TvAppViewModel) {
    val state by viewModel.uiState.collectAsState()
    val backdrop = rememberLayerBackdrop()
    val contentFocusRequester = remember { FocusRequester() }
    val topNavHomeRequester = remember { FocusRequester() }
    val baseScale by animateFloatAsState(
        targetValue = if (state.searchOverlayOpen) 0.988f else 1.0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
        label = "spotlightBaseScale"
    )

    CompositionLocalProvider(
        LocalLiquidBackdrop provides backdrop,
        LocalAmbientGlassColor provides state.palette.primary
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141416))
        ) {
            // Live scene layer recorded into GraphicsLayer for real-time AGSL lens refraction & blur
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(baseScale)
                    .background(Color(0xFF141416))
                    .layerBackdrop(backdrop)
            ) {
                when (state.activeTab) {
                    TvNavTab.HOME -> HomeScreen(
                        user = state.user,
                        dailySongs = state.dailySongs,
                        featuredSongs = state.featuredSongs,
                        topSongs = state.topSongs,
                        activeRegion = state.activeRegion,
                        currentSongId = state.currentSong?.id,
                        isPlaying = state.isPlaying,
                        loadingHome = state.loadingHome,
                        loadingRegion = state.loadingRegion,
                        contentFocusRequester = contentFocusRequester,
                        topNavFocusRequester = topNavHomeRequester,
                        onSelectRegion = viewModel::selectRegion,
                        onPlaySong = { song, queue, openStage ->
                            if (state.currentSong?.id == song.id && !openStage) {
                                viewModel.togglePlay()
                            } else {
                                viewModel.playSong(song, queue, openStage = openStage)
                            }
                        },
                        onOpenDaily = { viewModel.selectTab(TvNavTab.DAILY) },
                        onStartPersonalFm = viewModel::startPersonalFm,
                        onOpenLogin = viewModel::openLoginDialog
                    )

                    TvNavTab.DAILY -> DailyScreen(
                        user = state.user,
                        dailySongs = state.dailySongs,
                        currentSongId = state.currentSong?.id,
                        isPlaying = state.isPlaying,
                        contentFocusRequester = contentFocusRequester,
                        onPlaySong = { song, queue -> viewModel.playSong(song, queue) },
                        onOpenLogin = viewModel::openLoginDialog
                    )

                    TvNavTab.SEARCH -> SearchScreen(
                        query = state.searchQuery,
                        results = state.searchSongs,
                        loading = state.loadingSearch,
                        currentSongId = state.currentSong?.id,
                        isPlaying = state.isPlaying,
                        contentFocusRequester = contentFocusRequester,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSearch = viewModel::executeSearch,
                        onPlaySong = { song, queue -> viewModel.playSong(song, queue) }
                    )

                    TvNavTab.STAGE -> LyricStageScreen(
                        song = state.currentSong,
                        lines = state.lyrics,
                        activeIndex = state.activeLyricIndex,
                        playbackTimeMsFlow = viewModel.playbackTimeMs,
                        isPlaying = state.isPlaying,
                        loadingLyrics = state.loadingLyrics,
                        showTranslation = state.showTranslation,
                        stageMode = state.stageMode,
                        palette = state.palette,
                        contentFocusRequester = contentFocusRequester,
                        onSelectStageMode = viewModel::setStageMode,
                        onSeekLine = viewModel::seekToLine
                    )
                }
            }

            // Tier 1: Top Floating Liquid Glass Navigation Bar (real AGSL refraction)
            TvTopNavBar(
                activeTab = state.activeTab,
                user = state.user,
                hasUpdate = state.latestRelease?.hasUpdate == true,
                homeTabFocusRequester = topNavHomeRequester,
                downFocusRequester = contentFocusRequester,
                onSelectTab = { tab ->
                    if (tab == TvNavTab.SEARCH) {
                        viewModel.openSearchOverlay()
                    } else {
                        viewModel.selectTab(tab)
                    }
                },
                onOpenUpdate = viewModel::openUpdateDialog,
                onOpenLogin = viewModel::openLoginDialog,
                onLogout = viewModel::logout,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Tier 2: Ultra-Clear Bottom Floating Playback Control Dock (hidden in Cover Pure mode)
            val hideDock = state.activeTab == TvNavTab.STAGE &&
                state.stageMode == StageDisplayMode.COVER &&
                state.currentSong != null

            AnimatedVisibility(
                visible = !hideDock,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                TvControlDock(
                    song = state.currentSong,
                    isPlaying = state.isPlaying,
                    isLoadingAudio = state.loadingAudio,
                    isTrial = state.isTrial,
                    playbackTimeMsFlow = viewModel.playbackTimeMs,
                    durationMs = state.durationMs,
                    playMode = state.playMode,
                    showTranslation = state.showTranslation,
                    inStage = state.activeTab == TvNavTab.STAGE,
                    upFocusRequester = contentFocusRequester,
                    onTogglePlay = viewModel::togglePlay,
                    onPrev = viewModel::prevTrack,
                    onNext = viewModel::nextTrack,
                    onCyclePlayMode = viewModel::cyclePlayMode,
                    onToggleTranslation = viewModel::toggleTranslation,
                    onToggleStage = {
                        viewModel.selectTab(if (state.activeTab == TvNavTab.STAGE) TvNavTab.HOME else TvNavTab.STAGE)
                    }
                )
            }

            // Floating Liquid Glass Toast
            AnimatedVisibility(
                visible = state.toast != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 74.dp)
            ) {
                state.toast?.let { msg ->
                    LiquidGlassSurface(
                        tier = GlassTier.FLOATING_PILL,
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Spotlight Global Liquid Glass Search Overlay (matching macOS GlobalSearchOverlay)
            AnimatedVisibility(
                visible = state.searchOverlayOpen,
                enter = fadeIn() + scaleIn(initialScale = 0.95f),
                exit = fadeOut() + scaleOut(targetScale = 0.96f)
            ) {
                GlobalSearchOverlay(
                    query = state.searchQuery,
                    recentSearches = state.recentSearches,
                    guessSongs = state.featuredSongs.ifEmpty { state.topSongs },
                    liveSuggestions = state.liveSuggestions,
                    loadingSuggestions = state.loadingSuggestions,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSubmitSearch = viewModel::executeSearch,
                    onPlaySong = { song ->
                        viewModel.closeSearchOverlay()
                        viewModel.playSong(song, state.liveSuggestions.ifEmpty { state.featuredSongs })
                    },
                    onClearHistory = viewModel::clearRecentSearches,
                    onDismiss = viewModel::closeSearchOverlay
                )
            }

            // NetEase QR Login Modal
            if (state.loginDialogOpen) {
                QrLoginDialog(
                    qrBitmap = state.qrBitmap,
                    statusText = state.qrStatusText,
                    onRefresh = viewModel::refreshQrCode,
                    onDismiss = viewModel::closeLoginDialog
                )
            }

            // GitHub Release Auto-Update Modal
            if (state.updateDialogOpen) {
                UpdateDialog(
                    currentVersion = viewModel.currentVersionName,
                    releaseInfo = state.latestRelease,
                    isChecking = state.checkingUpdate,
                    isDownloading = state.downloadingUpdate,
                    downloadProgress = state.downloadProgress,
                    statusText = state.updateStatusText,
                    onCheckAgain = { viewModel.checkForUpdates(silent = false) },
                    onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
                    onDismiss = viewModel::closeUpdateDialog
                )
            }
        }
    }
}
