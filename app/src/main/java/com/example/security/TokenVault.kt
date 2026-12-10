package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.rabotDataStore by preferencesDataStore(name = "rabot_vault_prefs")

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

class TokenVault(context: Context) {
    private val appContext = context.applicationContext
    private val keyAlias = "rabot_rubika_token_aes_key"
    private val themeKey = stringPreferencesKey("theme_mode")

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    suspend fun saveToken(botId: String, rawToken: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(rawToken.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
        val key = stringPreferencesKey("token_$botId")
        appContext.rabotDataStore.edit { prefs ->
            prefs[key] = encoded
        }
    }

    suspend fun getToken(botId: String): String? {
        val key = stringPreferencesKey("token_$botId")
        val encoded = appContext.rabotDataStore.data.first()[key] ?: return null
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= 12) return null
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteToken(botId: String) {
        val key = stringPreferencesKey("token_$botId")
        appContext.rabotDataStore.edit { prefs ->
            prefs.remove(key)
        }
    }

    fun observeThemeMode(): Flow<ThemeMode> = appContext.rabotDataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: ThemeMode.DARK.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.rabotDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    companion object {
        fun maskToken(token: String): String {
            val trimmed = token.trim()
            if (trimmed.length <= 10) return "****"
            return "${trimmed.take(5)}...${trimmed.takeLast(4)}"
        }
    }
}
