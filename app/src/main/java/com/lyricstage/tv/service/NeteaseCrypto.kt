package com.lyricstage.tv.service

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Pure Kotlin implementation of NetEase Cloud Music `eapi` (AES-128-ECB + MD5)
 * and anonymous device ID encoding — zero external server required.
 */
object NeteaseCrypto {
    private val eapiKey = "e82ckenh8dichen8".toByteArray(Charsets.UTF_8)
    private val xorKey = "3go8&$8*3*3h0k(2)2".toByteArray(Charsets.UTF_8)
    private val hexChars = "0123456789ABCDEF".toCharArray()
    private val random = SecureRandom()

    fun md5Bytes(data: ByteArray): ByteArray {
        return MessageDigest.getInstance("MD5").digest(data)
    }

    fun md5Hex(input: String): String {
        val digest = md5Bytes(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun aesEcbEncryptHex(plaintext: String): String? {
        return try {
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(eapiKey, "AES"))
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            encrypted.joinToString("") { "%02X".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun aesEcbDecrypt(data: ByteArray): ByteArray? {
        return try {
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(eapiKey, "AES"))
            cipher.doFinal(data)
        } catch (_: Exception) {
            null
        }
    }

    fun eapiEncrypt(uri: String, payloadJson: String): String? {
        val message = "nobody${uri}use${payloadJson}md5forencrypt"
        val digest = md5Hex(message)
        val combined = "$uri-36cd479b6b5-$payloadJson-36cd479b6b5-$digest"
        return aesEcbEncryptHex(combined)
    }

    fun encodeAnonymousUsername(deviceId: String): String {
        val idBytes = deviceId.toByteArray(Charsets.UTF_8)
        val xored = ByteArray(idBytes.size)
        for (i in idBytes.indices) {
            xored[i] = (idBytes[i].toInt() xor xorKey[i % xorKey.size].toInt()).toByte()
        }
        val encoded = Base64.encodeToString(md5Bytes(xored), Base64.NO_WRAP)
        return Base64.encodeToString("$deviceId $encoded".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun randomHexDeviceId(length: Int = 32): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(hexChars[random.nextInt(hexChars.size)])
        }
        return sb.toString()
    }
}
