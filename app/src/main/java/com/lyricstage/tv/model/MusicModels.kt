package com.lyricstage.tv.model

data class UserProfile(
    val userId: Long,
    val nickname: String,
    val avatarUrl: String,
    val vipType: Int = 0
)

data class SongItem(
    val id: Long,
    val name: String,
    val artists: String,
    val album: String,
    val coverUrl: String,
    val durationMs: Long,
    val fee: Int = 0
) {
    fun coverUrlSized(size: Int = 480): String {
        if (coverUrl.isBlank()) return ""
        val clean = coverUrl.substringBefore("?")
        return "$clean?param=${size}y${size}"
    }
}

data class LyricWord(
    val startMs: Long,
    val durationMs: Long,
    val text: String
)

data class LyricLine(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val translation: String? = null,
    val words: List<LyricWord>? = null
)

data class RawLyricsResponse(
    val yrc: String = "",
    val lrc: String = "",
    val tlyric: String = "",
    val ytlrc: String = ""
)

data class SongUrlResult(
    val url: String?,
    val isTrial: Boolean,
    val trialStart: Double? = null,
    val trialEnd: Double? = null
)

data class QrLoginCreateResult(
    val key: String,
    val qrUrl: String
)

data class QrLoginCheckResult(
    val code: Int,
    val message: String,
    val profile: UserProfile? = null
)

enum class PlayMode(val label: String) {
    LIST("列表循环"),
    SINGLE("单曲循环"),
    SHUFFLE("随机播放");

    fun next(): PlayMode = when (this) {
        LIST -> SINGLE
        SINGLE -> SHUFFLE
        SHUFFLE -> LIST
    }
}

enum class NewSongRegion(val code: Int, val label: String) {
    ALL(0, "全部"),
    CHINESE(7, "华语"),
    WESTERN(96, "欧美"),
    JAPANESE(8, "日本"),
    KOREAN(16, "韩国")
}

enum class TvNavTab(val label: String) {
    HOME("发现"),
    DAILY("日推"),
    SEARCH("搜索"),
    STAGE("歌词舞台")
}

enum class StageDisplayMode(val label: String) {
    LYRICS("逐字歌词"),
    COVER("封面纯享")
}
