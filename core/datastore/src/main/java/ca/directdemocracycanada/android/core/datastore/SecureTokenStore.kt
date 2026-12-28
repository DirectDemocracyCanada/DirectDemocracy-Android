package ca.directdemocracycanada.android.core.datastore

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private val Context.secureTokenDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dd_secure_tokens",
    // A damaged file would otherwise crash every launch; start empty instead (user signs in again).
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

interface SecureTokenStore {
    suspend fun getToken(): String?
    suspend fun saveToken(token: String)
    suspend fun clearTokenOnly()
    suspend fun getSessionCreatedAtEpochMillis(): Long?
    suspend fun isWithinOfflineGraceWindow(nowEpochMillis: Long = System.currentTimeMillis()): Boolean
    suspend fun clearSession()
}

/**
 * Android Keystore-backed AES-GCM encrypted token store.
 * Avoids deprecated EncryptedSharedPreferences while matching iOS Keychain semantics:
 * - JWT stored under `dd_jwt_token`
 * - Session start timestamp stored under `dd_session_created_at`
 * - 90-day offline grace period, the life of the API's token
 */
@Singleton
class AndroidKeystoreTokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : SecureTokenStore {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "dd_jwt_aes_gcm_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_SEPARATOR = ":"
        const val SESSION_GRACE_MILLIS: Long = 90L * 24L * 60L * 60L * 1000L

        private val KEY_JWT_TOKEN = stringPreferencesKey("dd_jwt_token")
        private val KEY_SESSION_CREATED_AT = longPreferencesKey("dd_session_created_at")
    }

    @Volatile
    private var cachedToken: String? = null

    override suspend fun getToken(): String? {
        cachedToken?.let { return it }
        val encrypted = context.secureTokenDataStore.data
            .map { it[KEY_JWT_TOKEN] }
            .first()
            ?: return null
        return runCatching { decrypt(encrypted) }
            .onSuccess { cachedToken = it }
            .getOrNull()
    }

    override suspend fun saveToken(token: String) {
        val previous = getToken()
        val isNewToken = previous != token
        val encrypted = encrypt(token)
        cachedToken = token
        context.secureTokenDataStore.edit { prefs ->
            prefs[KEY_JWT_TOKEN] = encrypted
            if (isNewToken || prefs[KEY_SESSION_CREATED_AT] == null) {
                prefs[KEY_SESSION_CREATED_AT] = System.currentTimeMillis()
            }
        }
    }

    override suspend fun clearTokenOnly() {
        cachedToken = null
        context.secureTokenDataStore.edit { prefs ->
            prefs.remove(KEY_JWT_TOKEN)
        }
    }

    override suspend fun getSessionCreatedAtEpochMillis(): Long? {
        return context.secureTokenDataStore.data
            .map { it[KEY_SESSION_CREATED_AT] }
            .first()
    }

    override suspend fun isWithinOfflineGraceWindow(nowEpochMillis: Long): Boolean {
        val createdAt = getSessionCreatedAtEpochMillis() ?: return false
        val age = nowEpochMillis - createdAt
        return age in 0..SESSION_GRACE_MILLIS
    }

    override suspend fun clearSession() {
        cachedToken = null
        context.secureTokenDataStore.edit { prefs ->
            prefs.remove(KEY_JWT_TOKEN)
            prefs.remove(KEY_SESSION_CREATED_AT)
        }
    }

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$iv$IV_SEPARATOR$encoded"
    }

    private fun decrypt(payload: String): String {
        val parts = payload.split(IV_SEPARATOR, limit = 2)
        require(parts.size == 2) { "Malformed encrypted payload" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }
}
