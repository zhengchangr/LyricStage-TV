package com.lyricstage.tv.service

import android.content.Context
import com.lyricstage.tv.model.NewSongRegion
import com.lyricstage.tv.model.QrLoginCheckResult
import com.lyricstage.tv.model.QrLoginCreateResult
import com.lyricstage.tv.model.RawLyricsResponse
import com.lyricstage.tv.model.SongItem
import com.lyricstage.tv.model.SongUrlResult
import com.lyricstage.tv.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Pure Android/Kotlin NetEase Cloud Music client using direct `eapi` encryption over OkHttp.
 * Completely standalone — no desktop or cloud backend required.
 */
class NeteaseApiClient(context: Context) {
    private val store = AuthStore(context.applicationContext)
    private val authLock = Mutex()
    private var auth: StoredAuth = store.load()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    // MARK: - Auth

    suspend fun getLoginStatus(): Pair<Boolean, UserProfile?> = withContext(Dispatchers.IO) {
        val cookie = authLock.withLock { auth.cookie }
        if (cookie.isBlank()) return@withContext false to null
        try {
            val (json, _) = eapiRequest("/api/w/nuser/account/get", emptyMap(), cookie)
            val profileObj = json.optJSONObject("profile")
                ?: json.optJSONObject("data")?.optJSONObject("profile")
            val profile = parseProfile(profileObj)
            if (profile != null) true to profile else false to null
        } catch (_: Exception) {
            false to null
        }
    }

    suspend fun createQrLogin(): QrLoginCreateResult = withContext(Dispatchers.IO) {
        val (json, _) = eapiRequest(
            uri = "/api/login/qrcode/unikey",
            params = mapOf("type" to 3),
            cookie = ""
        )
        val unikey = json.optString("unikey", "")
        if (unikey.isBlank()) error("无法获取网易云二维码 Key")
        QrLoginCreateResult(
            key = unikey,
            qrUrl = "https://music.163.com/login?codekey=$unikey"
        )
    }

    suspend fun checkQrLogin(key: String): QrLoginCheckResult = withContext(Dispatchers.IO) {
        val (json, setCookies) = eapiRequest(
            uri = "/api/login/qrcode/client/login",
            params = mapOf("key" to key, "type" to 3),
            cookie = ""
        )
        val code = json.optInt("code", 800)
        val message = json.optString("message", "")

        if (code == 803 && setCookies.isNotEmpty()) {
            authLock.withLock {
                auth.cookie = mergeCookies("", setCookies)
                store.save(auth)
            }
            val (_, profile) = getLoginStatus()
            return@withContext QrLoginCheckResult(code = code, message = "登录成功", profile = profile)
        }
        QrLoginCheckResult(code = code, message = message, profile = null)
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        authLock.withLock {
            auth.cookie = ""
            store.save(auth)
        }
    }

    // MARK: - Catalog

    suspend fun getPersonalizedNewSongs(limit: Int = 18): List<SongItem> = withContext(Dispatchers.IO) {
        val cookie = activeCookie()
        try {
            val (json, _) = eapiRequest(
                uri = "/api/personalized/newsong",
                params = mapOf("type" to "recommend", "limit" to limit, "areaId" to 0),
                cookie = cookie
            )
            mapSongArray(json.optJSONArray("result"))
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getTopSongs(region: NewSongRegion = NewSongRegion.ALL): List<SongItem> = withContext(Dispatchers.IO) {
        val cookie = activeCookie()
        try {
            val (json, _) = eapiRequest(
                uri = "/api/v1/discovery/new/songs",
                params = mapOf("areaId" to region.code, "total" to true),
                cookie = cookie
            )
            mapSongArray(json.optJSONArray("data")).take(36)
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getDailyRecommend(): List<SongItem> = withContext(Dispatchers.IO) {
        val cookie = authLock.withLock { auth.cookie }
        if (cookie.isBlank()) return@withContext emptyList()
        try {
            val (json, _) = eapiRequest(
                uri = "/api/v3/discovery/recommend/songs",
                params = emptyMap(),
                cookie = cookie
            )
            val data = json.optJSONObject("data")
            mapSongArray(data?.optJSONArray("dailySongs"))
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getPersonalFm(): List<SongItem> = withContext(Dispatchers.IO) {
        val cookie = activeCookie()
        if (cookie.isBlank()) return@withContext emptyList()
        try {
            val (json, _) = eapiRequest(
                uri = "/api/v1/radio/get",
                params = emptyMap(),
                cookie = cookie
            )
            mapSongArray(json.optJSONArray("data"))
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun searchSongs(keywords: String, limit: Int = 30): List<SongItem> = withContext(Dispatchers.IO) {
        val cookie = activeCookie()
        val (json, _) = eapiRequest(
            uri = "/api/cloudsearch/pc",
            params = mapOf(
                "s" to keywords,
                "type" to 1,
                "limit" to limit,
                "offset" to 0,
                "total" to true
            ),
            cookie = cookie
        )
        val result = json.optJSONObject("result")
        mapSongArray(result?.optJSONArray("songs"))
    }

    // MARK: - Playback & Lyrics

    suspend fun getSongUrl(id: Long): SongUrlResult = withContext(Dispatchers.IO) {
        val cookie = activeCookie()

        runCatching {
            val (json, _) = eapiRequest(
                uri = "/api/song/enhance/player/url/v1",
                params = mapOf(
                    "ids" to "[$id]",
                    "level" to "exhigh",
                    "encodeType" to "flac"
                ),
                cookie = cookie
            )
            val first = json.optJSONArray("data")?.optJSONObject(0)
            val rawUrl = first?.optString("url", "").orEmpty()
            if (rawUrl.isNotBlank()) {
                val trial = first?.optJSONObject("freeTrialInfo")
                val trialEnd = trial?.optDouble("end", 0.0) ?: 0.0
                val trialStart = trial?.optDouble("start", 0.0) ?: 0.0
                return@withContext SongUrlResult(
                    url = rawUrl.replace("http://", "https://"),
                    isTrial = trialEnd > 0.0,
                    trialStart = if (trial != null) trialStart else null,
                    trialEnd = if (trial != null) trialEnd else null
                )
            }
        }

        runCatching {
            val (json, _) = eapiRequest(
                uri = "/api/song/enhance/player/url",
                params = mapOf("ids" to "[$id]", "br" to 999000),
                cookie = cookie
            )
            val first = json.optJSONArray("data")?.optJSONObject(0)
            val rawUrl = first?.optString("url", "").orEmpty()
            if (rawUrl.isNotBlank()) {
                val trial = first?.optJSONObject("freeTrialInfo")
                val trialEnd = trial?.optDouble("end", 0.0) ?: 0.0
                val trialStart = trial?.optDouble("start", 0.0) ?: 0.0
                return@withContext SongUrlResult(
                    url = rawUrl.replace("http://", "https://"),
                    isTrial = trialEnd > 0.0,
                    trialStart = if (trial != null) trialStart else null,
                    trialEnd = if (trial != null) trialEnd else null
                )
            }
        }

        SongUrlResult(url = null, isTrial = false)
    }

    suspend fun getLyrics(id: Long): RawLyricsResponse = withContext(Dispatchers.IO) {
        val cookie = activeCookie()

        runCatching {
            val (json, _) = eapiRequest(
                uri = "/api/song/lyric/v1",
                params = mapOf(
                    "id" to id,
                    "cp" to false,
                    "tv" to 0,
                    "lv" to 0,
                    "rv" to 0,
                    "kv" to 0,
                    "yv" to 0,
                    "ytv" to 0,
                    "yrv" to 0
                ),
                cookie = cookie
            )
            return@withContext RawLyricsResponse(
                yrc = json.optJSONObject("yrc")?.optString("lyric", "").orEmpty(),
                lrc = json.optJSONObject("lrc")?.optString("lyric", "").orEmpty(),
                tlyric = json.optJSONObject("tlyric")?.optString("lyric", "").orEmpty(),
                ytlrc = json.optJSONObject("ytlrc")?.optString("lyric", "").orEmpty()
            )
        }

        runCatching {
            val (json, _) = eapiRequest(
                uri = "/api/song/lyric",
                params = mapOf(
                    "id" to id,
                    "tv" to -1,
                    "lv" to -1,
                    "rv" to -1,
                    "kv" to -1,
                    "_nmclfl" to 1
                ),
                cookie = cookie
            )
            return@withContext RawLyricsResponse(
                lrc = json.optJSONObject("lrc")?.optString("lyric", "").orEmpty(),
                tlyric = json.optJSONObject("tlyric")?.optString("lyric", "").orEmpty()
            )
        }

        RawLyricsResponse()
    }

    // MARK: - Internal eapi Transport

    private suspend fun activeCookie(): String {
        val existing = authLock.withLock {
            when {
                auth.cookie.isNotBlank() -> auth.cookie
                auth.guestCookie.isNotBlank() -> auth.guestCookie
                else -> ""
            }
        }
        if (existing.isNotBlank()) return existing

        val deviceId = authLock.withLock { auth.deviceId }
        val username = NeteaseCrypto.encodeAnonymousUsername(deviceId)
        runCatching {
            val (_, setCookies) = eapiRequest(
                uri = "/api/register/anonimous",
                params = mapOf("username" to username),
                cookie = ""
            )
            if (setCookies.isNotEmpty()) {
                authLock.withLock {
                    auth.guestCookie = mergeCookies("", setCookies)
                    store.save(auth)
                }
            }
        }
        return authLock.withLock { auth.guestCookie }
    }

    private fun eapiRequest(
        uri: String,
        params: Map<String, Any>,
        cookie: String
    ): Pair<JSONObject, List<String>> {
        val cookieDict = parseCookieDict(cookie)
        val nowMs = System.currentTimeMillis()
        val nowSec = (nowMs / 1000L).toString()
        val requestId = "${nowMs}_${"%04d".format(Random.nextInt(0, 1000))}"

        val headerObj = JSONObject()
        val headerMap = linkedMapOf(
            "osver" to "15.0",
            "deviceId" to auth.deviceId,
            "os" to "osx",
            "appver" to "3.1.17.204416",
            "versioncode" to "140",
            "mobilename" to "",
            "buildver" to nowSec,
            "resolution" to "1920x1080",
            "__csrf" to (cookieDict["__csrf"] ?: ""),
            "channel" to "netease",
            "requestId" to requestId
        )
        cookieDict["MUSIC_U"]?.let { headerMap["MUSIC_U"] = it }
        cookieDict["MUSIC_A"]?.let { headerMap["MUSIC_A"] = it }
        cookieDict["NMTID"]?.let { headerMap["NMTID"] = it }
        headerMap.forEach { (k, v) -> headerObj.put(k, v) }

        val payloadObj = JSONObject()
        params.forEach { (k, v) -> payloadObj.put(k, v) }
        payloadObj.put("header", headerObj)

        val encryptedParams = NeteaseCrypto.eapiEncrypt(uri, payloadObj.toString())
            ?: error("eapi 加密失败")

        val pathSuffix = if (uri.startsWith("/api/")) uri.removePrefix("/api/") else uri
        val url = "https://interface.music.163.com/eapi/$pathSuffix"
        val cookieHeader = headerMap.entries.joinToString("; ") { "${it.key}=${it.value}" }

        val body = "params=$encryptedParams".toRequestBody("application/x-www-form-urlencoded".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .header("Referer", "https://music.163.com")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
            )
            .header("Cookie", cookieHeader)
            .build()

        client.newCall(request).execute().use { response ->
            val setCookies = response.headers("Set-Cookie")
            val rawBytes = response.body?.bytes() ?: ByteArray(0)
            if (rawBytes.isEmpty()) return JSONObject() to setCookies

            val firstByte = rawBytes[0].toInt().toChar()
            val decodedBytes = if (firstByte == '{' || firstByte == '[') {
                rawBytes
            } else {
                NeteaseCrypto.aesEcbDecrypt(rawBytes) ?: rawBytes
            }

            val text = String(decodedBytes, Charsets.UTF_8).trim()
            val json = if (text.startsWith("{")) JSONObject(text) else JSONObject()
            return json to setCookies
        }
    }

    // MARK: - Helpers

    private fun parseProfile(obj: JSONObject?): UserProfile? {
        if (obj == null) return null
        val userId = obj.optLong("userId", 0L)
        val nickname = obj.optString("nickname", "")
        if (userId <= 0L || nickname.isBlank()) return null
        val rawAvatar = obj.optString("avatarUrl", "")
        return UserProfile(
            userId = userId,
            nickname = nickname,
            avatarUrl = rawAvatar.replace("http://", "https://"),
            vipType = obj.optInt("vipType", 0)
        )
    }

    private fun mapSongArray(array: JSONArray?): List<SongItem> {
        if (array == null) return emptyList()
        val list = ArrayList<SongItem>(array.length())
        for (i in 0 until array.length()) {
            val raw = array.optJSONObject(i) ?: continue
            mapSong(raw)?.let { list.add(it) }
        }
        return list
    }

    private fun mapSong(raw: JSONObject): SongItem? {
        val songObj = raw.optJSONObject("song") ?: raw
        val id = songObj.optLong("id", raw.optLong("id", 0L))
        if (id <= 0L) return null

        val name = songObj.optString("name", raw.optString("name", "Untitled"))
        val arArray = songObj.optJSONArray("ar") ?: songObj.optJSONArray("artists")
        val artists = buildString {
            if (arArray != null) {
                for (i in 0 until arArray.length()) {
                    val artistName = arArray.optJSONObject(i)?.optString("name", "").orEmpty()
                    if (artistName.isNotBlank()) {
                        if (isNotEmpty()) append(" / ")
                        append(artistName)
                    }
                }
            }
        }.ifBlank { "Unknown Artist" }

        val albumObj = songObj.optJSONObject("al") ?: songObj.optJSONObject("album")
        val album = albumObj?.optString("name", "").orEmpty()
        val rawPic = raw.optString("picUrl", "").ifBlank {
            albumObj?.optString("picUrl", "").orEmpty()
        }
        val coverUrl = rawPic.replace("http://", "https://")
        val durationMs = songObj.optLong("dt", songObj.optLong("duration", 0L))
        val fee = songObj.optInt("fee", 0)

        return SongItem(
            id = id,
            name = name,
            artists = artists,
            album = album,
            coverUrl = coverUrl,
            durationMs = durationMs,
            fee = fee
        )
    }

    private fun parseCookieDict(cookie: String): MutableMap<String, String> {
        val result = linkedMapOf<String, String>()
        val ignored = setOf("path", "expires", "max-age", "domain", "samesite")
        cookie.split(";").forEach { part ->
            val trimmed = part.trim()
            val idx = trimmed.indexOf('=')
            if (idx > 0) {
                val key = trimmed.substring(0, idx).trim()
                val value = trimmed.substring(idx + 1).trim()
                if (key.isNotBlank() && key.lowercase() !in ignored) {
                    result[key] = value
                }
            }
        }
        return result
    }

    private fun mergeCookies(existing: String, incoming: List<String>): String {
        val dict = parseCookieDict(existing)
        val keepKeys = setOf("MUSIC_U", "MUSIC_A", "__csrf", "NMTID", "MUSIC_R_T")
        for (header in incoming) {
            header.split(";").forEach { seg ->
                val trimmed = seg.trim()
                val idx = trimmed.indexOf('=')
                if (idx > 0) {
                    val key = trimmed.substring(0, idx).trim()
                    val value = trimmed.substring(idx + 1).trim()
                    if (key in keepKeys) {
                        dict[key] = value
                    }
                }
            }
        }
        return dict.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }
}
