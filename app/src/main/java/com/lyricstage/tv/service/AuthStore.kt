package com.lyricstage.tv.service

import android.content.Context

data class StoredAuth(
    var cookie: String = "",
    var guestCookie: String = "",
    var deviceId: String = ""
)

class AuthStore(context: Context) {
    private val prefs = context.getSharedPreferences("lyricstage_tv_auth", Context.MODE_PRIVATE)

    fun load(): StoredAuth {
        var deviceId = prefs.getString("device_id", "") ?: ""
        if (deviceId.isBlank()) {
            deviceId = NeteaseCrypto.randomHexDeviceId(32)
            prefs.edit().putString("device_id", deviceId).apply()
        }
        return StoredAuth(
            cookie = prefs.getString("cookie", "") ?: "",
            guestCookie = prefs.getString("guest_cookie", "") ?: "",
            deviceId = deviceId
        )
    }

    fun save(auth: StoredAuth) {
        prefs.edit()
            .putString("cookie", auth.cookie)
            .putString("guest_cookie", auth.guestCookie)
            .putString("device_id", auth.deviceId)
            .apply()
    }
}
