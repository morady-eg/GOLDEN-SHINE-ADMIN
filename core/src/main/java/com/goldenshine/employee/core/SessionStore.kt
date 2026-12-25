package com.goldenshine.employee.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredSession(
    val refreshToken: String,
    val userId: String,
    val phone: String,
    val pwVersion: String?,
)

/**
 * Keeps the signed-in session on the phone so a staff member opens the app straight into his home.
 *
 * Two rules, both learned the hard way on a real phone (Mohammed, 11 December 2026: the app asked for
 * his password and for the manager to approve his device again on every launch):
 *
 *  1. A write must be finished before the call returns. The first version wrote from a background
 *     coroutine and swallowed any error, so a session could be "saved" only in memory and be gone by
 *     the next launch. [SharedPreferences.commit] returns when the bytes are on disk.
 *  2. The device identity lives in its own file and is NEVER cleared with the session. It is the one
 *     thing the server uses to decide whether this phone is already approved; wiping it with the
 *     session made every sign-out look like a brand-new phone and sent the request back to the
 *     operations manager.
 *
 * The refresh token is the only long-lived credential, so it is still encrypted with a key that never
 * leaves the Android Keystore. The Flutter app wrote it to a plain file; that difference stays.
 */
class SessionStore(private val context: Context) {

    private val session = context.getSharedPreferences("gs_session", Context.MODE_PRIVATE)
    private val device = context.getSharedPreferences("gs_device", Context.MODE_PRIVATE)

    private val keyRefresh = "refresh_token"
    private val keyUser = "user_id"
    private val keyPhone = "phone"
    private val keyPwVersion = "pw_version"

    private val keyDevice = "device_id"

    /** Writes and waits. Returns false only when the phone refused to store it, which is worth knowing. */
    fun save(session: StoredSession): Boolean {
        val editor = this.session.edit()
            .putString(keyRefresh, TokenCrypto.encrypt(session.refreshToken))
            .putString(keyUser, session.userId)
            .putString(keyPhone, session.phone)
        if (session.pwVersion != null) editor.putString(keyPwVersion, session.pwVersion)
        return editor.commit()
    }

    fun load(): StoredSession? {
        val sealed = session.getString(keyRefresh, null) ?: return null
        val token = TokenCrypto.decrypt(sealed) ?: return null
        val user = session.getString(keyUser, null) ?: return null
        return StoredSession(
            refreshToken = token,
            userId = user,
            phone = session.getString(keyPhone, "") ?: "",
            pwVersion = session.getString(keyPwVersion, null),
        )
    }

    fun savePwVersion(version: String) {
        session.edit().putString(keyPwVersion, version).commit()
    }

    /** Ends the session and nothing else: the device id and its approval stay on the phone. */
    fun clear() {
        session.edit().clear().commit()
    }

    /**
     * One random device id per phone install, exactly like the Flutter app's `device.id` file, kept in
     * its own file so signing out cannot make the server see a new phone.
     */
    fun deviceId(): String {
        val existing = device.getString(keyDevice, null)
        if (!existing.isNullOrBlank() && existing.length >= 16) return existing
        val alphabet = "0123456789abcdef"
        val generated = (1..32).map { alphabet.random() }.joinToString("")
        device.edit().putString(keyDevice, generated).commit()
        return generated
    }
}

private object TokenCrypto {
    private const val KEY_ALIAS = "gs_session_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(plain: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
        } catch (_: Exception) {
            // A phone without a usable keystore must still be able to sign in: fall back to a marked
            // plain value rather than locking the person out of his own app.
            "plain:$plain"
        }
    }

    fun decrypt(value: String): String? {
        if (value.startsWith("plain:")) return value.removePrefix("plain:")
        return try {
            val raw = Base64.decode(value, Base64.NO_WRAP)
            val iv = raw.copyOfRange(0, 12)
            val body = raw.copyOfRange(12, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
