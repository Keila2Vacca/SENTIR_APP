package co.edu.ufpso.sentir.data.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import co.edu.ufpso.sentir.data.model.StoredSession
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

private val Context.secureSessionDataStore by preferencesDataStore(name = "sentir_secure_session")

/**
 * Guarda la sesión (token incluido) cifrada con una clave AES-GCM del Android Keystore.
 * El archivo DataStore solo contiene bytes cifrados; nunca texto plano ni SharedPreferences.
 */
class SecureSessionStore(context: Context) {
    private val dataStore = context.applicationContext.secureSessionDataStore
    private val json = Json { ignoreUnknownKeys = true }
    private val sessionKey = stringPreferencesKey("sesion_cifrada")

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    init {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            generator.generateKey()
        }
    }

    suspend fun read(): StoredSession? {
        val encoded = dataStore.data.first()[sessionKey] ?: return null
        return try {
            json.decodeFromString<StoredSession>(decrypt(encoded))
        } catch (_: Exception) {
            // Si el ciphertext quedó inválido, descartamos la sesión sin exponer nada.
            clear()
            null
        }
    }

    suspend fun write(session: StoredSession) {
        val encoded = encrypt(json.encodeToString(session))
        dataStore.edit { preferences -> preferences[sessionKey] = encoded }
    }

    suspend fun clear() {
        dataStore.edit { preferences -> preferences.remove(sessionKey) }
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyStore.getKey(KEY_ALIAS, null))
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + ciphertext, Base64.DEFAULT)
    }

    private fun decrypt(encoded: String): String {
        val decoded = Base64.decode(encoded, Base64.DEFAULT)
        val iv = decoded.copyOfRange(0, IV_LENGTH)
        val ciphertext = decoded.copyOfRange(IV_LENGTH, decoded.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            keyStore.getKey(KEY_ALIAS, null),
            GCMParameterSpec(TAG_LENGTH_BITS, iv),
        )
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "sentir_sesion_aes_gcm"
        const val IV_LENGTH = 12
        const val TAG_LENGTH_BITS = 128
        const val TRANSFORMATION =
            "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_GCM}/${KeyProperties.ENCRYPTION_PADDING_NONE}"
    }
}
