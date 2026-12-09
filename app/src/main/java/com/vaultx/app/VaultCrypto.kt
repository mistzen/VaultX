package com.vaultx.app

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class VaultEntry(
    val id: String,
    val title: String,
    val username: String,
    val password: String,
    val website: String,
    val notes: String
)

class VaultCrypto(private val context: Context) {
    private val prefs = context.getSharedPreferences("vaultx_secure_meta", Context.MODE_PRIVATE)
    private val file get() = java.io.File(context.filesDir, "vaultx.dat")
    private val random = SecureRandom()

    fun isSetup(): Boolean = file.exists()

    @Throws(Exception::class)
    fun createVault(masterPassword: CharArray) {
        require(masterPassword.size >= 12) { "Use at least 12 characters for your master password." }
        val salt = ByteArray(16).also(random::nextBytes)
        val key = deriveKey(masterPassword, salt)
        val encrypted = encrypt("[]".toByteArray(Charsets.UTF_8), key)
        val encoded = JSONObject()
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("iv", Base64.encodeToString(encrypted.first, Base64.NO_WRAP))
            .put("data", Base64.encodeToString(encrypted.second, Base64.NO_WRAP))
        file.writeText(encoded.toString())
    }

    @Throws(Exception::class)
    fun unlock(masterPassword: CharArray): MutableList<VaultEntry> {
        val stored = JSONObject(file.readText())
        val salt = Base64.decode(stored.getString("salt"), Base64.NO_WRAP)
        val key = deriveKey(masterPassword, salt)
        val iv = Base64.decode(stored.getString("iv"), Base64.NO_WRAP)
        val ciphertext = Base64.decode(stored.getString("data"), Base64.NO_WRAP)
        val plaintext = decrypt(iv, ciphertext, key)
        return parseEntries(String(plaintext, Charsets.UTF_8))
    }

    @Throws(Exception::class)
    fun save(masterPassword: CharArray, entries: List<VaultEntry>) {
        val stored = JSONObject(file.readText())
        val salt = Base64.decode(stored.getString("salt"), Base64.NO_WRAP)
        val key = deriveKey(masterPassword, salt)
        val json = JSONArray()
        entries.forEach { e ->
            json.put(JSONObject()
                .put("id", e.id).put("title", e.title)
                .put("username", e.username).put("password", e.password)
                .put("website", e.website).put("notes", e.notes))
        }
        val encrypted = encrypt(json.toString().toByteArray(Charsets.UTF_8), key)
        stored.put("iv", Base64.encodeToString(encrypted.first, Base64.NO_WRAP))
        stored.put("data", Base64.encodeToString(encrypted.second, Base64.NO_WRAP))
        file.writeText(stored.toString())
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, 310_000, 256)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun encrypt(plain: ByteArray, key: SecretKeySpec): Pair<ByteArray, ByteArray> {
        val iv = ByteArray(12).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        return iv to cipher.doFinal(plain)
    }

    private fun decrypt(iv: ByteArray, ciphertext: ByteArray, key: SecretKeySpec): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun parseEntries(raw: String): MutableList<VaultEntry> {
        val array = JSONArray(raw)
        return MutableList(array.length()) { i ->
            val o = array.getJSONObject(i)
            VaultEntry(
                o.getString("id"), o.getString("title"), o.getString("username"),
                o.getString("password"), o.optString("website"), o.optString("notes")
            )
        }
    }
}
