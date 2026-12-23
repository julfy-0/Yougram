package app.yougram.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** v1 | 96-bit random IV | ciphertext and 128-bit tag. Purpose binds data to its account. */
internal object SecretEnvelope {
    private const val VERSION: Byte = 1
    private const val IV_SIZE = 12
    private const val TAG_BITS = 128

    fun seal(key: SecretKey, purpose: String, data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(purpose.toByteArray())
        val iv = cipher.iv
        check(iv.size == IV_SIZE)
        return byteArrayOf(VERSION) + iv + cipher.doFinal(data)
    }

    fun open(key: SecretKey, purpose: String, blob: ByteArray): ByteArray {
        require(blob.size >= 1 + IV_SIZE + TAG_BITS / 8 && blob[0] == VERSION)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, blob, 1, IV_SIZE))
        cipher.updateAAD(purpose.toByteArray())
        return cipher.doFinal(blob, 1 + IV_SIZE, blob.size - 1 - IV_SIZE)
    }
}

internal object SessionSecrets {
    private const val STORE = "AndroidKeyStore"
    private const val ALIAS = "yougram.session.wrap.v1"

    // Key generation is serialized across account switches and token migration.
    @Synchronized
    private fun wrappingKey(create: Boolean): SecretKey {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        val existing = store.getKey(ALIAS, null)
        if (existing != null) return existing as SecretKey
        check(create && !store.containsAlias(ALIAS)) { "Session key unavailable" }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    fun seal(purpose: String, data: ByteArray) = SecretEnvelope.seal(wrappingKey(true), purpose, data)
    fun open(purpose: String, blob: ByteArray) = SecretEnvelope.open(wrappingKey(false), purpose, blob)
}
