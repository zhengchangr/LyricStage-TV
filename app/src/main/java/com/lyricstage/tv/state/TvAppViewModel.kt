package com.lyricstage.tv.state

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.lyricstage.tv.model.LyricLine
import com.lyricstage.tv.model.NewSongRegion
import com.lyricstage.tv.model.PlayMode
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.model.StageDisplayMode
import com.lyricstage.tv.model.TvNavTab
import com.lyricstage.tv.model.UserProfile
import com.lyricstage.tv.service.AppUpdater
import com.lyricstage.tv.service.ArtworkPalette
import com.lyricstage.tv.service.ArtworkPaletteExtractor
import com.lyricstage.tv.service.AudioPlayerController
import com.lyricstage.tv.service.LyricParser
import com.lyricstage.tv.service.NeteaseApiClient
import com.lyricstage.tv.service.ReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TvUiState(
    val user: UserProfile? = null,
    val activeTab: TvNavTab = TvNavTab.HOME,
    val stageMode: StageDisplayMode = StageDisplayMode.LYRICS,
    val featuredSongs: List<SongItem> = emptyList(),
    val topSongs: List<SongItem> = emptyList(),
    val dailySongs: List<SongItem> = emptyList(),
    val searchSongs: List<SongItem> = emptyList(),
    val activeRegion: NewSongRegion = NewSongRegion.ALL,
    val searchQuery: String = "",
    val loadingHome: Boolean = true,
    val loadingRegion: Boolean = false,
    val loadingSearch: Boolean = false,
    val loadingLyrics: Boolean = false,
    val loadingAudio: Boolean = false,

    val playQueue: List<SongItem> = emptyList(),
    val currentSong: SongItem? = null,
    val lyrics: List<LyricLine> = emptyList(),
    val activeLyricIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isTrial: Boolean = false,
    val durationMs: Long = 0L,
    val playMode: PlayMode = PlayMode.LIST,
    val showTranslation: Boolean = true,
    val palette: ArtworkPalette = ArtworkPalette.DefaultCinematic,

    val loginDialogOpen: Boolean = false,
    val qrBitmap: Bitmap? = null,
    val qrStatusText: String = "正在生成网易云二维码…",
    val searchOverlayOpen: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val liveSuggestions: List<SongItem> = emptyList(),
    val loadingSuggestions: Boolean = false,
    val updateDialogOpen: Boolean = false,
    val latestRelease: ReleaseInfo? = null,
    val checkingUpdate: Boolean = false,
    val downloadingUpdate: Boolean = false,
    val downloadProgress: Float = 0f,
    val updateStatusText: String? = null,
    val toast: String? = null
)

class TvAppViewModel(application: Application) : AndroidViewModel(application) {
    private val api = NeteaseApiClient(application)
    private val updater = AppUpdater(application)
    private val _uiState = MutableStateFlow(TvUiState())
    val uiState: StateFlow<TvUiState> = _uiState.asStateFlow()

    /** Isolated playback clock so 25Hz/2Hz ticks NEVER recompose HomeScreen or TopNavBar. */
    private val _playbackTimeMs = MutableStateFlow(0L)
    val playbackTimeMs: StateFlow<Long> = _playbackTimeMs.asStateFlow()

    val currentVersionName: String get() = updater.currentVersionName()

    private val playerController = AudioPlayerController(
        context = application,
        onPlayingChanged = { playing ->
            _uiState.update { it.copy(isPlaying = playing, loadingAudio = if (playing) false else it.loadingAudio) }
        },
        onDurationChanged = { dur ->
            _uiState.update { it.copy(durationMs = dur, loadingAudio = false) }
        },
        onTrackEnded = { handleTrackEnded() },
        onError = { msg ->
            _uiState.update { it.copy(loadingAudio = false) }
            showToast(msg)
        }
    )

    private var toastJob: Job? = null
    private var qrPollJob: Job? = null
    private var playJob: Job? = null
    private var suggestJob: Job? = null

    init {
        loadAuthAndHome()
        startProgressTicker()
        checkForUpdates(silent = true)
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (isActive) {
                val state = _uiState.value
                val inStage = state.activeTab == TvNavTab.STAGE
                if (state.currentSong != null && state.isPlaying) {
                    val pos = playerController.currentPositionMs()
                    if (pos != _playbackTimeMs.value) {
                        _playbackTimeMs.value = pos
                    }
                    if (inStage) {
                        val idx = findActiveLyricIndex(state.lyrics, pos)
                        if (idx != state.activeLyricIndex) {
                            _uiState.update { it.copy(activeLyricIndex = idx) }
                        }
                    }
                }
                // 40ms (~25fps) only on active Lyric Stage; 500ms on Home/Search for dock bar
                delay(if (inStage && state.isPlaying) 40L else 500L)
            }
        }
    }

    private fun findActiveLyricIndex(lines: List<LyricLine>, currentMs: Long): Int {
        if (lines.isEmpty()) return -1
        var idx = -1
        for (i in lines.indices) {
            if (currentMs >= lines[i].startMs - 80L) {
                idx = i
            } else {
                break
            }
        }
        return idx
    }

    fun showToast(msg: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toast = msg) }
        toastJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { if (it.toast == msg) it.copy(toast = null) else it }
        }
    }

    fun loadAuthAndHome() {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingHome = true) }
            try {
                val statusDeferred = async { api.getLoginStatus() }
                val featuredDeferred = async { api.getPersonalizedNewSongs(18) }
                val topDeferred = async { api.getTopSongs(NewSongRegion.ALL) }

                val (loggedIn, profile) = statusDeferred.await()
                val featured = featuredDeferred.await()
                val top = topDeferred.await()

                val daily = if (loggedIn && profile != null) api.getDailyRecommend() else emptyList()

                _uiState.update {
                    it.copy(
                        user = if (loggedIn) profile else null,
                        featuredSongs = featured,
                        topSongs = top,
                        dailySongs = daily,
                        activeRegion = NewSongRegion.ALL,
                        loadingHome = false
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(loadingHome = false) }
                showToast("加载歌单失败，请检查电视网络连接")
            }
        }
    }

    fun selectTab(tab: TvNavTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == TvNavTab.DAILY && _uiState.value.user != null && _uiState.value.dailySongs.isEmpty()) {
            viewModelScope.launch {
                val daily = api.getDailyRecommend()
                _uiState.update { it.copy(dailySongs = daily) }
            }
        }
    }

    fun selectRegion(region: NewSongRegion) {
        if (region == _uiState.value.activeRegion && _uiState.value.topSongs.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(activeRegion = region, loadingRegion = true) }
            val list = api.getTopSongs(region)
            _uiState.update { it.copy(topSongs = list, loadingRegion = false) }
        }
    }

    fun startPersonalFm() {
        viewModelScope.launch {
            showToast("正在开启私人漫游…")
            val fm = api.getPersonalFm()
            if (fm.isNotEmpty()) {
                playSong(fm.first(), fm, openStage = true)
            } else {
                val fallback = _uiState.value.featuredSongs.ifEmpty { _uiState.value.topSongs }
                if (fallback.isNotEmpty()) {
                    playSong(fallback.random(), fallback, openStage = true)
                } else {
                    showToast("暂时无法获取私人漫游")
                }
            }
        }
    }

    fun openSearchOverlay() {
        _uiState.update { it.copy(searchOverlayOpen = true) }
    }

    fun closeSearchOverlay() {
        suggestJob?.cancel()
        _uiState.update { it.copy(searchOverlayOpen = false, loadingSuggestions = false) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        suggestJob?.cancel()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(liveSuggestions = emptyList(), loadingSuggestions = false) }
            return
        }
        suggestJob = viewModelScope.launch {
            _uiState.update { it.copy(loadingSuggestions = true) }
            delay(260L)
            try {
                val list = api.searchSongs(trimmed, limit = 8)
                if (_uiState.value.searchQuery.trim() == trimmed) {
                    _uiState.update { it.copy(liveSuggestions = list, loadingSuggestions = false) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(loadingSuggestions = false) }
            }
        }
    }

    fun clearRecentSearches() {
        _uiState.update { it.copy(recentSearches = emptyList()) }
    }

    fun removeRecentSearch(keyword: String) {
        _uiState.update { state ->
            state.copy(recentSearches = state.recentSearches.filterNot { it == keyword })
        }
    }

    fun executeSearch(keywords: String = _uiState.value.searchQuery) {
        val trimmed = keywords.trim()
        if (trimmed.isEmpty()) return
        suggestJob?.cancel()
        viewModelScope.launch {
            _uiState.update { state ->
                val updatedHistory = (listOf(trimmed) + state.recentSearches.filterNot { it == trimmed }).take(8)
                state.copy(
                    searchQuery = trimmed,
                    recentSearches = updatedHistory,
                    searchOverlayOpen = false,
                    activeTab = TvNavTab.SEARCH,
                    loadingSearch = true,
                    loadingSuggestions = false
                )
            }
            try {
                val list = api.searchSongs(trimmed)
                _uiState.update { it.copy(searchSongs = list, loadingSearch = false) }
            } catch (_: Exception) {
                _uiState.update { it.copy(loadingSearch = false) }
                showToast("搜索失败，请检查网络")
            }
        }
    }

    fun playSong(song: SongItem, queueSnapshot: List<SongItem>? = null, openStage: Boolean = false) {
        playJob?.cancel()
        playJob = viewModelScope.launch {
            _playbackTimeMs.value = 0L
            _uiState.update { state ->
                state.copy(
                    playQueue = if (!queueSnapshot.isNullOrEmpty()) queueSnapshot else state.playQueue,
                    currentSong = song,
                    durationMs = song.durationMs,
                    activeLyricIndex = -1,
                    lyrics = emptyList(),
                    loadingLyrics = true,
                    loadingAudio = true,
                    isTrial = false,
                    activeTab = if (openStage) TvNavTab.STAGE else state.activeTab
                )
            }

            // Extract ambient artwork palette in parallel
            launch {
                val pal = ArtworkPaletteExtractor.extract(getApplication(), song.coverUrlSized(320))
                if (_uiState.value.currentSong?.id == song.id) {
                    _uiState.update { it.copy(palette = pal) }
                }
            }

            try {
                val urlDeferred = async { api.getSongUrl(song.id) }
                val lyricDeferred = async { api.getLyrics(song.id) }

                val urlRes = urlDeferred.await()
                val rawLyrics = lyricDeferred.await()
                val parsed = withContext(Dispatchers.Default) { LyricParser.parse(rawLyrics) }

                if (_uiState.value.currentSong?.id != song.id) return@launch

                _uiState.update {
                    it.copy(
                        lyrics = parsed,
                        loadingLyrics = false,
                        isTrial = urlRes.isTrial
                    )
                }

                if (urlRes.url.isNullOrBlank()) {
                    _uiState.update { it.copy(loadingAudio = false) }
                    showToast("暂无可播放音源，建议扫码登录网易云账号")
                    return@launch
                }

                if (urlRes.isTrial) {
                    showToast("当前为 VIP 试听片段，登录黑胶 VIP 可解锁完整版")
                }

                playerController.playUrl(urlRes.url)
            } catch (_: Exception) {
                _uiState.update { it.copy(loadingLyrics = false, loadingAudio = false) }
                showToast("加载歌曲失败，请重试")
            }
        }
    }

    fun togglePlay() {
        val state = _uiState.value
        if (state.currentSong == null) {
            val pool = state.featuredSongs.ifEmpty { state.topSongs }
            if (pool.isNotEmpty()) playSong(pool.first(), pool)
            return
        }
        playerController.togglePlay()
    }

    fun seekTo(ms: Long) {
        playerController.seekTo(ms)
        _playbackTimeMs.value = ms
        val idx = findActiveLyricIndex(_uiState.value.lyrics, ms)
        _uiState.update { it.copy(activeLyricIndex = idx) }
    }

    fun seekRelative(deltaMs: Long) {
        val state = _uiState.value
        if (state.currentSong == null || state.durationMs <= 0L) return
        val target = (_playbackTimeMs.value + deltaMs).coerceIn(0L, state.durationMs)
        seekTo(target)
    }

    fun seekToLine(line: LyricLine) {
        seekTo(line.startMs)
        if (!_uiState.value.isPlaying) {
            playerController.play()
        }
    }

    fun prevTrack() {
        getAdjacentSong(-1)?.let { playSong(it) }
    }

    fun nextTrack() {
        getAdjacentSong(1)?.let { playSong(it) }
    }

    private fun handleTrackEnded() {
        val state = _uiState.value
        if (state.playMode == PlayMode.SINGLE && state.currentSong != null) {
            seekTo(0L)
            playerController.play()
            return
        }
        val next = getAdjacentSong(1)
        if (next != null) {
            playSong(next)
        }
    }

    private fun getAdjacentSong(direction: Int): SongItem? {
        val state = _uiState.value
        val list = state.playQueue.ifEmpty {
            state.featuredSongs.ifEmpty { state.topSongs }
        }
        if (list.isEmpty()) return null
        val current = state.currentSong ?: return list.first()

        if (state.playMode == PlayMode.SHUFFLE && list.size > 1) {
            val others = list.filter { it.id != current.id }
            return others.randomOrNull() ?: list.first()
        }

        val idx = list.indexOfFirst { it.id == current.id }
        if (idx < 0) return list.first()
        val nextIdx = (idx + direction + list.size) % list.size
        return list[nextIdx]
    }

    fun cyclePlayMode() {
        val next = _uiState.value.playMode.next()
        _uiState.update { it.copy(playMode = next) }
        showToast("已切换为：${next.label}")
    }

    fun toggleTranslation() {
        _uiState.update { it.copy(showTranslation = !it.showTranslation) }
    }

    fun setStageMode(mode: StageDisplayMode) {
        _uiState.update { it.copy(stageMode = mode) }
    }

    fun toggleStageMode() {
        val next = if (_uiState.value.stageMode == StageDisplayMode.LYRICS) {
            StageDisplayMode.COVER
        } else {
            StageDisplayMode.LYRICS
        }
        setStageMode(next)
    }

    // MARK: - QR Login

    fun openLoginDialog() {
        _uiState.update {
            it.copy(
                loginDialogOpen = true,
                qrBitmap = null,
                qrStatusText = "正在生成网易云二维码…"
            )
        }
        refreshQrCode()
    }

    fun closeLoginDialog() {
        qrPollJob?.cancel()
        _uiState.update { it.copy(loginDialogOpen = false) }
    }

    fun refreshQrCode() {
        qrPollJob?.cancel()
        qrPollJob = viewModelScope.launch {
            _uiState.update { it.copy(qrBitmap = null, qrStatusText = "正在获取二维码…") }
            try {
                val created = api.createQrLogin()
                val bmp = withContext(Dispatchers.Default) { generateQrBitmap(created.qrUrl, 420) }
                _uiState.update {
                    it.copy(
                        qrBitmap = bmp,
                        qrStatusText = "请使用手机网易云音乐 App 扫码登录"
                    )
                }

                while (isActive && _uiState.value.loginDialogOpen) {
                    delay(2000L)
                    val check = api.checkQrLogin(created.key)
                    when (check.code) {
                        800 -> {
                            _uiState.update { it.copy(qrStatusText = "二维码已过期，按确认键刷新") }
                            break
                        }
                        801 -> {
                            _uiState.update { it.copy(qrStatusText = "等待手机扫码…") }
                        }
                        802 -> {
                            _uiState.update { it.copy(qrStatusText = "已扫码，请在手机上点击确认登录") }
                        }
                        803 -> {
                            _uiState.update {
                                it.copy(
                                    user = check.profile,
                                    loginDialogOpen = false,
                                    qrStatusText = "登录成功"
                                )
                            }
                            showToast("欢迎回来，${check.profile?.nickname ?: "听友"}！")
                            loadAuthAndHome()
                            break
                        }
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(qrStatusText = "二维码生成失败，请检查网络后重试") }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            api.logout()
            _uiState.update { it.copy(user = null, dailySongs = emptyList()) }
            showToast("已退出网易云登录")
        }
    }

    // MARK: - GitHub Release Updates

    fun openUpdateDialog() {
        _uiState.update { it.copy(updateDialogOpen = true) }
        if (_uiState.value.latestRelease == null || !_uiState.value.checkingUpdate) {
            checkForUpdates(silent = false)
        }
    }

    fun closeUpdateDialog() {
        if (_uiState.value.downloadingUpdate) return
        _uiState.update { it.copy(updateDialogOpen = false, updateStatusText = null) }
    }

    fun checkForUpdates(silent: Boolean) {
        if (_uiState.value.checkingUpdate || _uiState.value.downloadingUpdate) return
        viewModelScope.launch {
            _uiState.update { it.copy(checkingUpdate = true, updateStatusText = null) }
            runCatching { updater.checkLatestRelease() }
                .onSuccess { info ->
                    _uiState.update {
                        it.copy(
                            latestRelease = info,
                            checkingUpdate = false,
                            updateStatusText = null
                        )
                    }
                    if (info.hasUpdate && silent) {
                        showToast("发现新版本 ${info.tagName}，点击右上角更新图标升级")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            checkingUpdate = false,
                            updateStatusText = if (silent) null else "检查更新失败：${err.message ?: "无法连接 GitHub"}"
                        )
                    }
                }
        }
    }

    fun downloadAndInstallUpdate() {
        val url = _uiState.value.latestRelease?.apkDownloadUrl ?: return
        if (_uiState.value.downloadingUpdate) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingUpdate = true,
                    downloadProgress = 0f,
                    updateStatusText = null
                )
            }
            runCatching {
                val apkFile = updater.downloadApk(url) { progress ->
                    _uiState.update { it.copy(downloadProgress = progress) }
                }
                _uiState.update { it.copy(downloadingUpdate = false) }
                updater.installApk(apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        downloadingUpdate = false,
                        updateStatusText = "下载更新失败：${err.message ?: "请检查网络后重试"}"
                    )
                }
            }
        }
    }

    private fun generateQrBitmap(content: String, size: Int): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val offset = y * size
            for (x in 0 until size) {
                pixels[offset + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }

    override fun onCleared() {
        super.onCleared()
        qrPollJob?.cancel()
        playerController.release()
    }
}
