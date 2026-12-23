package app.yougram.core.security

import javax.crypto.KeyGenerator
import org.junit.Assert.*
import org.junit.Test

class SecretEnvelopeTest {
    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val secret = "sample-only".toByteArray()

    @Test fun encryptsWithFreshIvAndRoundTrips() {
        val first = SecretEnvelope.seal(key, "tdlib:one", secret)
        val second = SecretEnvelope.seal(key, "tdlib:one", secret)
        assertFalse(first.contentEquals(second))
        assertArrayEquals(secret, SecretEnvelope.open(key, "tdlib:one", first))
        assertArrayEquals(secret, SecretEnvelope.open(key, "tdlib:one", second))
    }

    @Test fun refusesAccountAndTokenSubstitution() {
        val blob = SecretEnvelope.seal(key, "tdlib:one", secret)
        for (purpose in listOf("tdlib:two", "telegram-logout-tokens")) {
            assertTrue(runCatching { SecretEnvelope.open(key, purpose, blob) }.isFailure)
        }
    }

    @Test fun refusesUnknownFormatTruncationOrTampering() {
        val blob = SecretEnvelope.seal(key, "test", secret)
        for (index in blob.indices) {
            val changed = blob.clone()
            changed[index] = (changed[index].toInt() xor 1).toByte()
            assertTrue(runCatching { SecretEnvelope.open(key, "test", changed) }.isFailure)
            assertTrue(runCatching { SecretEnvelope.open(key, "test", blob.copyOf(index)) }.isFailure)
        }
    }
}
