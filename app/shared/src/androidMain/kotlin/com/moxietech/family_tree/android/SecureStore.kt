package com.moxietech.family_tree.android

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.moxietech.family_tree.auth.SecretValues
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * FT-020: small string values encrypted with an AES-256-GCM key that never leaves the
 * Android Keystore, stored in private SharedPreferences. Each value is bound to its name
 * (GCM associated data), so values can't be swapped between names. A value that can't be
 * decrypted (the key was lost, e.g. after a restore onto another device) reads as absent
 * and is removed. Holds the persisted session (`SecretSessionStore`) and what the web keeps
 * in sessionStorage ([AndroidBridge]); nothing here is logged.
 */
internal class SecureStore(context: Context, fileName: String = FILE_NAME) : SecretValues {
    private val prefs = context.applicationContext.getSharedPreferences(fileName, Context.MODE_PRIVATE)

    override fun get(name: String): String? {
        val stored = prefs.getString(name, null) ?: return null
        return runCatching { decrypt(name, stored) }.getOrElse {
            remove(name)
            null
        }
    }

    /** Written synchronously, so a value survives the process being stopped while the browser is open. */
    override fun put(name: String, value: String) {
        check(prefs.edit().putString(name, encrypt(name, value)).commit()) { "Couldn't write secure storage" }
    }

    override fun remove(name: String) {
        prefs.edit().remove(name).commit()
    }

    private fun encrypt(name: String, value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD(name.encodeToByteArray())
        val sealed = cipher.iv + cipher.doFinal(value.encodeToByteArray())
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    private fun decrypt(name: String, stored: String): String {
        val sealed = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, sealed, 0, IV_BYTES))
        cipher.updateAAD(name.encodeToByteArray())
        return cipher.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES).decodeToString()
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val FILE_NAME = "family_tree_secure"
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "family-tree-session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
