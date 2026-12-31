package com.handscript.app.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
internal class PendingLink(val path: String, val verifier: String, val created: Long,
    val email: String = "", val owner: String? = null,
    val exchanged: AuthSession? = null)

@Serializable
internal class StoredAuth(val session: AuthSession? = null, val pending: PendingLink? = null)

// One atomic record binds the session and the outstanding PKCE request to the same origin.
internal class SessionVault(context: Context, private val origin: String, private val alias: String) {
    private val prefs = context.getSharedPreferences(alias, Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance("AES", "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }

    fun read(): StoredAuth {
        val raw = prefs.getString("record", null) ?: return StoredAuth()
        val bytes = Base64.decode(raw, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12))
        cipher.updateAAD(origin.toByteArray())
        return Json.decodeFromString(String(cipher.doFinal(bytes, 12, bytes.size - 12), Charsets.UTF_8))
    }

    fun write(data: StoredAuth) {
        if (data.session == null && data.pending == null) {
            check(prefs.edit().remove("record").commit())
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD(origin.toByteArray())
        val bytes = cipher.iv + cipher.doFinal(Json.encodeToString(data).toByteArray())
        check(prefs.edit().putString("record", Base64.encodeToString(bytes, Base64.NO_WRAP)).commit())
    }
}
