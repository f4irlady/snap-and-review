package com.zhengxu.snapreview.data.prefs

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * API-key storage.
 *
 * Primary implementation follows the course: "For sensitive data, use EncryptedSharedPreferences"
 * (EE5415 L06). That library is deprecated upstream, so a hand-rolled Keystore AES/GCM
 * implementation is kept behind the same interface as a fallback.
 */
interface SecretStore {
    fun getApiKey(): String
    fun setApiKey(value: String)
    fun clear()
}

class SecretStoreImpl(context: Context) : SecretStore {

    private val prefs: SharedPreferences = createPrefs(context)

    override fun getApiKey(): String = runCatching { prefs.getString(KEY, "") ?: "" }.getOrDefault("")

    override fun setApiKey(value: String) {
        prefs.edit().putString(KEY, value.trim()).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private fun createPrefs(context: Context): SharedPreferences =
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            ) as SharedPreferences
        }.getOrElse {
            Log.w(TAG, "EncryptedSharedPreferences unavailable, falling back to Keystore AES/GCM", it)
            KeystorePrefs(context)
        }

    private companion object {
        const val TAG = "SecretStore"
        const val FILE_NAME = "snapreview_secrets"
        const val KEY = "llm_api_key"
    }
}

/**
 * Minimal AES/GCM wrapper backed by the Android Keystore.
 * The IV is stored in clear text next to the ciphertext: that is standard and safe.
 */
private class KeystorePrefs(context: Context) : SharedPreferences {

    private val plain = context.getSharedPreferences("snapreview_secrets_fallback", Context.MODE_PRIVATE)
    private val delegate = plain

    override fun getAll(): MutableMap<String, *> = delegate.all
    override fun getString(key: String?, defValue: String?): String? {
        val packed = delegate.getString(key, null) ?: return defValue
        return runCatching { decrypt(packed) }.getOrElse { defValue }
    }

    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        defValues

    override fun getInt(key: String?, defValue: Int): Int = delegate.getInt(key, defValue)
    override fun getLong(key: String?, defValue: Long): Long = delegate.getLong(key, defValue)
    override fun getFloat(key: String?, defValue: Float): Float = delegate.getFloat(key, defValue)
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = delegate.getBoolean(key, defValue)

    override fun contains(key: String?): Boolean = delegate.contains(key)
    override fun edit(): SharedPreferences.Editor = EncryptedEditor(delegate.edit())
    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?
    ) = delegate.registerOnSharedPreferenceChangeListener(listener)

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?
    ) = delegate.unregisterOnSharedPreferenceChangeListener(listener)

    private inner class EncryptedEditor(private val editor: SharedPreferences.Editor) :
        SharedPreferences.Editor {
        override fun putString(key: String?, value: String?): SharedPreferences.Editor {
            if (value == null) editor.remove(key) else editor.putString(key, encrypt(value))
            return this
        }

        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
            editor.putStringSet(key, values)
            return this
        }

        override fun putInt(key: String?, value: Int) = apply { editor.putInt(key, value) }
        override fun putLong(key: String?, value: Long) = apply { editor.putLong(key, value) }
        override fun putFloat(key: String?, value: Float) = apply { editor.putFloat(key, value) }
        override fun putBoolean(key: String?, value: Boolean) = apply { editor.putBoolean(key, value) }
        override fun remove(key: String?) = apply { editor.remove(key) }
        override fun clear() = apply { editor.clear() }
        override fun commit(): Boolean = editor.commit()
        override fun apply() = editor.apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val body = Base64.encodeToString(cipher.doFinal(value.toByteArray()), Base64.NO_WRAP)
        return "$iv:$body"
    }

    private fun decrypt(packed: String): String {
        val parts = packed.split(":")
        if (parts.size != 2) return packed
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP))
        )
        return String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)))
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "snapreview_secret_alias"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
